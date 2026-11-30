const express = require('express');
const { query } = require('../db');
const { verificarToken } = require('../auth');
const { formatearValor } = require('../services/formato');

const router = express.Router();
const ZONA = 'America/Santiago';
const formatoFecha = new Intl.DateTimeFormat('en-CA', {
  timeZone: ZONA,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
});
const formatoHora = new Intl.DateTimeFormat('es-CL', {
  timeZone: ZONA,
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

function partes(fecha) {
  return Object.fromEntries(
    formatoFecha.formatToParts(fecha)
      .filter(({ type }) => type !== 'literal')
      .map(({ type, value }) => [type, Number(value)]),
  );
}

function diaDeAlerta(fecha, ahora = new Date()) {
  const pFecha = partes(fecha);
  const pAhora = partes(ahora);
  const diaFecha = Date.UTC(pFecha.year, pFecha.month - 1, pFecha.day);
  const diaActual = Date.UTC(pAhora.year, pAhora.month - 1, pAhora.day);
  const diasAtras = Math.round((diaActual - diaFecha) / 86_400_000);

  if (diasAtras === 0) return 'Hoy';
  if (diasAtras === 1) return 'Ayer';
  return `${String(pFecha.day).padStart(2, '0')}-${String(pFecha.month).padStart(2, '0')}`;
}

function horaDeAlerta(fecha) {
  return formatoHora.format(fecha);
}

function fechaOpcional(fecha) {
  return fecha ? horaDeAlerta(fecha) : null;
}

router.get('/', verificarToken, async (req, res, next) => {
  try {
    const result = await query(
      `SELECT id, titulo, tipo, severidad, estado_gestion, cuartel_id, ubicacion,
              descripcion, aviso_tecnico, instruccion_tecnico, valor_medido, umbral, unidad,
              accion_titulo, accion_detalle_supervisor, accion_detalle_tecnico,
              detectada_en, notificada_en, revisada_por, revisada_en, resuelta_en
       FROM alertas
       ORDER BY creada_en DESC, id DESC`,
    );

    const alertas = result.rows.map((row) => ({
      id: row.id,
      titulo: row.titulo,
      tipo: row.tipo,
      severidad: row.severidad,
      estado: row.estado_gestion,
      cuartelId: row.cuartel_id,
      ubicacion: row.ubicacion,
      dia: diaDeAlerta(row.detectada_en),
      hora: horaDeAlerta(row.detectada_en),
      descripcion: row.descripcion,
      avisoTecnico: row.aviso_tecnico,
      instruccionTecnico: row.instruccion_tecnico,
      valorMedido: row.valor_medido === null ? null : formatearValor(row.valor_medido),
      umbral: row.umbral === null ? null : formatearValor(row.umbral),
      unidad: row.unidad,
      accion: row.accion_titulo === null
        ? null
        : {
            titulo: row.accion_titulo,
            detalleSupervisor: row.accion_detalle_supervisor,
            detalleTecnico: row.accion_detalle_tecnico,
          },
      detectadaA: horaDeAlerta(row.detectada_en),
      notificadaA: horaDeAlerta(row.notificada_en),
      revisadaPor: row.revisada_por,
      revisadaA: fechaOpcional(row.revisada_en),
      resueltaA: fechaOpcional(row.resuelta_en),
    }));

    return res.status(200).json(alertas);
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
