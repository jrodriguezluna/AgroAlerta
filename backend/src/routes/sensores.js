const express = require('express');
const { pool, query } = require('../db');
const { verificarToken, requerirRol } = require('../auth');
const {
  estaFueraDeUmbral,
  obtenerSensorPorId,
} = require('../services/monitoreo');
const { aNumero, formatearUmbral, formatearValor } = require('../services/formato');

const router = express.Router();
const ESTADOS_OPERATIVOS = new Set(['OK', 'MANTENCION', 'ERROR']);

function idValido(valor) {
  return /^[1-9]\d*$/.test(valor) && Number.isSafeInteger(Number(valor));
}

function plantillaAlerta(sensor, valor) {
  const cuartel = `${sensor.cuartel_nombre} · ${sensor.estacion}`;
  const valorTexto = `${formatearValor(valor)}${sensor.unidad ? ` ${sensor.unidad}` : ''}`;
  const umbralTexto = formatearUmbral(sensor.umbral_min, sensor.umbral_max, sensor.unidad);

  if (sensor.tipo === 'TEMPERATURA') {
    return {
      titulo: 'Riesgo de helada',
      tipo: 'HELADA',
      severidad: 'CRITICA',
      descripcion: 'Temperatura fuera de rango seguro.',
      avisoTecnico: 'Temperatura fuera de rango',
      instruccionTecnico: 'Informe a su supervisor y revise el sistema anti-heladas.',
      accionTitulo: 'Verificar sistema anti-heladas',
      accionSupervisor: `Inspeccionar activación y temperatura del ${sensor.cuartel_nombre}.`,
      accionTecnico: `Revise el sistema anti-heladas del ${sensor.cuartel_nombre}.`,
      ubicacion: cuartel,
      valorTexto,
      umbralTexto,
    };
  }

  if (sensor.tipo === 'CAUDAL') {
    return {
      titulo: 'Caudal fuera de rango',
      tipo: 'FUGA',
      severidad: 'ADVERTENCIA',
      descripcion: 'El caudal está fuera del rango seguro.',
      avisoTecnico: 'Caudal fuera de rango',
      instruccionTecnico: `Revise el sistema de riego del ${sensor.cuartel_nombre}.`,
      accionTitulo: 'Revisar el sistema de riego',
      accionSupervisor: `Verificar válvulas y caudal en el ${sensor.cuartel_nombre}.`,
      accionTecnico: `Revise las válvulas y el caudal del ${sensor.cuartel_nombre}.`,
      ubicacion: cuartel,
      valorTexto,
      umbralTexto,
    };
  }

  if (sensor.tipo === 'HUMEDAD_SUELO' || sensor.tipo === 'HUMEDAD_RELATIVA') {
    const humedadSuelo = sensor.tipo === 'HUMEDAD_SUELO';
    const nombre = humedadSuelo ? 'Humedad de suelo' : 'Humedad relativa';
    const humedadBaja = humedadSuelo
      && sensor.umbral_min !== null
      && valor < Number(sensor.umbral_min);
    const nombreCuartel = sensor.cuartel_nombre;
    return {
      titulo: humedadBaja ? 'Humedad de suelo baja' : `${nombre} fuera de rango`,
      tipo: 'HUMEDAD',
      severidad: 'ADVERTENCIA',
      descripcion: humedadBaja
        ? 'La humedad del suelo está bajo el mínimo.'
        : `${nombre} fuera del rango seguro.`,
      avisoTecnico: 'Humedad fuera de rango',
      instruccionTecnico: humedadBaja
        ? `Revise el riego del ${nombreCuartel}.`
        : `Revise la humedad y el riego del ${nombreCuartel}.`,
      accionTitulo: humedadBaja
        ? `Revisar el riego del ${nombreCuartel}`
        : 'Revisar la humedad',
      accionSupervisor: humedadBaja
        ? `Verificar la humedad del suelo en el ${nombreCuartel}.`
        : `Verificar la lectura de humedad del ${nombreCuartel}.`,
      accionTecnico: humedadBaja
        ? `Revise el riego del ${nombreCuartel}.`
        : `Revise la humedad del ${nombreCuartel}.`,
      ubicacion: cuartel,
      valorTexto,
      umbralTexto,
    };
  }

  return null;
}

function umbralExcedido(sensor, valor) {
  const minimo = aNumero(sensor.umbral_min);
  if (minimo !== null && valor < minimo) return minimo;
  const maximo = aNumero(sensor.umbral_max);
  if (maximo !== null && valor > maximo) return maximo;
  return null;
}

router.patch('/:id/estado', verificarToken, requerirRol('TECNICO'), async (req, res, next) => {
  if (!idValido(req.params.id)) {
    return res.status(400).json({ error: 'El identificador del sensor no es válido' });
  }

  const estadoOperativo = req.body?.estadoOperativo;
  if (typeof estadoOperativo !== 'string' || !ESTADOS_OPERATIVOS.has(estadoOperativo)) {
    return res.status(400).json({ error: 'El estado operativo no es válido' });
  }

  const id = Number(req.params.id);
  try {
    const result = await query(
      `UPDATE sensores
       SET estado_operativo = $1, actualizado_en = NOW()
       WHERE id = $2
       RETURNING id`,
      [estadoOperativo, id],
    );
    if (result.rowCount === 0) {
      return res.status(404).json({ error: 'Sensor no encontrado' });
    }

    const sensor = await obtenerSensorPorId(id);
    if (!sensor) {
      return res.status(404).json({ error: 'Sensor no encontrado' });
    }
    return res.status(200).json(sensor);
  } catch (error) {
    return next(error);
  }
});

router.post('/:id/lecturas', async (req, res, next) => {
  const apiKey = process.env.API_KEY_DISPOSITIVOS;
  if (!apiKey || req.get('x-api-key') !== apiKey) {
    return res.status(401).json({ error: 'Clave de dispositivo inválida' });
  }
  if (!idValido(req.params.id)) {
    return res.status(400).json({ error: 'El identificador del sensor no es válido' });
  }

  const valor = req.body?.valor;
  if (typeof valor !== 'number' || !Number.isFinite(valor)) {
    return res.status(400).json({ error: 'El valor de la lectura no es válido' });
  }

  const id = Number(req.params.id);
  let client;
  let transaccionAbierta = false;
  try {
    client = await pool.connect();
    await client.query('BEGIN');
    transaccionAbierta = true;

    const sensorResult = await client.query(
      `SELECT s.id, s.cuartel_id, s.tipo, s.nombre, s.unidad,
              s.umbral_min, s.umbral_max, s.estado_operativo,
              c.nombre AS cuartel_nombre, c.estacion
       FROM sensores s
       JOIN cuarteles c ON c.id = s.cuartel_id
       WHERE s.id = $1
       FOR UPDATE OF s`,
      [id],
    );
    const sensor = sensorResult.rows[0];
    if (!sensor) {
      await client.query('ROLLBACK');
      transaccionAbierta = false;
      return res.status(404).json({ error: 'Sensor no encontrado' });
    }
    if (sensor.estado_operativo !== 'OK') {
      await client.query('ROLLBACK');
      transaccionAbierta = false;
      return res.status(409).json({ error: 'El sensor no está operativo' });
    }

    await client.query(
      'INSERT INTO lecturas (sensor_id, valor, fecha) VALUES ($1, $2, NOW())',
      [id, valor],
    );
    await client.query(
      'UPDATE sensores SET valor = $1, actualizado_en = NOW() WHERE id = $2',
      [valor, id],
    );

    const sensorActualizado = { ...sensor, valor };
    const fueraDeUmbral = estaFueraDeUmbral(sensorActualizado);
    if (fueraDeUmbral) {
      const plantilla = plantillaAlerta(sensor, valor);
      if (plantilla) {
        const alertasActivas = await client.query(
          `SELECT id
           FROM alertas
           WHERE sensor_id = $1 AND estado_gestion <> 'RESUELTA'
           FOR UPDATE`,
          [id],
        );
        if (alertasActivas.rowCount === 0) {
          await client.query(
            `INSERT INTO alertas (
               sensor_id, cuartel_id, titulo, tipo, severidad, estado_gestion, ubicacion,
               descripcion, aviso_tecnico, instruccion_tecnico, valor_medido, umbral, unidad,
               accion_titulo, accion_detalle_supervisor, accion_detalle_tecnico,
               detectada_en, notificada_en, creada_en
             ) VALUES (
               $1, $2, $3, $4, $5, 'NUEVA', $6, $7, $8, $9, $10, $11, $12,
               $13, $14, $15, NOW(), NOW(), NOW()
             )`,
            [
              id,
              sensor.cuartel_id,
              plantilla.titulo,
              plantilla.tipo,
              plantilla.severidad,
              plantilla.ubicacion,
              plantilla.descripcion,
              plantilla.avisoTecnico,
              plantilla.instruccionTecnico,
              valor,
              umbralExcedido(sensor, valor),
              sensor.unidad,
              plantilla.accionTitulo,
              plantilla.accionSupervisor,
              plantilla.accionTecnico,
            ],
          );
        }
      }
    } else {
      await client.query(
        `UPDATE alertas
         SET estado_gestion = 'RESUELTA', resuelta_en = NOW()
         WHERE sensor_id = $1 AND estado_gestion <> 'RESUELTA'`,
        [id],
      );
    }

    await client.query('COMMIT');
    transaccionAbierta = false;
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

  try {
    const sensor = await obtenerSensorPorId(id);
    if (!sensor) {
      return res.status(404).json({ error: 'Sensor no encontrado' });
    }
    return res.status(201).json(sensor);
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
