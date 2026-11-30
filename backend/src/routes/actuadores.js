const express = require('express');
const { pool } = require('../db');
const { verificarToken, requerirRol } = require('../auth');

const router = express.Router();
const ESTADOS_ACCIONABLES = new Set(['ENCENDIDO', 'APAGADO']);
const ERROR_ESTADO_NO_ACCIONABLE =
  'Este actuador no se puede accionar (está en falla, mantención o sin respuesta)';

function idValido(valor) {
  return /^[1-9]\d*$/.test(valor) && Number.isSafeInteger(Number(valor));
}

router.patch('/:id/estado', verificarToken, requerirRol('SUPERVISOR'), async (req, res, next) => {
  if (!idValido(req.params.id)) {
    return res.status(400).json({ error: 'El identificador del actuador no es válido' });
  }
  const estado = req.body?.estado;
  if (typeof estado !== 'string' || !ESTADOS_ACCIONABLES.has(estado)) {
    return res.status(400).json({ error: 'El estado del actuador no es válido' });
  }

  const id = Number(req.params.id);
  let client;
  let transaccionAbierta = false;
  try {
    client = await pool.connect();
    await client.query('BEGIN');
    transaccionAbierta = true;

    const result = await client.query(
      'SELECT id, nombre, tipo, estado FROM actuadores WHERE id = $1 FOR UPDATE',
      [id],
    );
    const actuador = result.rows[0];
    if (!actuador) {
      await client.query('ROLLBACK');
      transaccionAbierta = false;
      return res.status(404).json({ error: 'Actuador no encontrado' });
    }
    if (!ESTADOS_ACCIONABLES.has(actuador.estado)) {
      await client.query('ROLLBACK');
      transaccionAbierta = false;
      return res.status(409).json({ error: ERROR_ESTADO_NO_ACCIONABLE });
    }

    const actualizado = await client.query(
      `UPDATE actuadores
       SET estado = $1
       WHERE id = $2
       RETURNING id, nombre, tipo, estado`,
      [estado, id],
    );
    await client.query('COMMIT');
    transaccionAbierta = false;
    return res.status(200).json(actualizado.rows[0]);
  } catch (error) {
    if (transaccionAbierta) {
      try {
        await client.query('ROLLBACK');
      } catch (rollbackError) {
        error.rollbackError = rollbackError;
      }
    }
    return next(error);
  } finally {
    client?.release();
  }
});

module.exports = router;
