const express = require('express');
const { query } = require('../db');
const { verificarToken, requerirRol } = require('../auth');
const { obtenerCuarteles } = require('../services/monitoreo');
const { aNumero } = require('../services/formato');

const router = express.Router();

function numero(row, columna) {
  return Number(row?.[columna] || 0);
}

router.get('/', verificarToken, requerirRol('GERENTE'), async (req, res, next) => {
  try {
    const [cuarteles, sensoresResult, actuadoresResult, alertasResult, predioResult, promediosResult] =
      await Promise.all([
        obtenerCuarteles('TECNICO'),
        query(
          `SELECT COUNT(*) AS total,
                  COUNT(*) FILTER (WHERE estado_operativo = 'OK') AS ok,
                  COUNT(*) FILTER (WHERE estado_operativo = 'MANTENCION') AS mantencion,
                  COUNT(*) FILTER (WHERE estado_operativo = 'ERROR') AS error
           FROM sensores`,
        ),
        query(
          `SELECT COUNT(*) AS total,
                  COUNT(*) FILTER (WHERE estado = 'ENCENDIDO') AS encendidos,
                  COUNT(*) FILTER (WHERE estado = 'APAGADO') AS apagados,
                  COUNT(*) FILTER (WHERE estado NOT IN ('ENCENDIDO', 'APAGADO')) AS otros
           FROM actuadores`,
        ),
        query(
          `SELECT COUNT(*) AS total
           FROM alertas
           WHERE estado_gestion <> 'RESUELTA'`,
        ),
        query('SELECT estanque_pct FROM predio WHERE id = $1', [1]),
        query(
          `SELECT
             ROUND((AVG(valor) FILTER (
               WHERE tipo = 'HUMEDAD_SUELO' AND estado_operativo = 'OK'
             ))::numeric, 1) AS humedad_suelo,
             ROUND((AVG(valor) FILTER (
               WHERE tipo = 'TEMPERATURA' AND estado_operativo = 'OK'
             ))::numeric, 1) AS temperatura
           FROM sensores`,
        ),
      ]);

    if (!predioResult.rows[0]) {
      throw new Error('No se encontró el predio principal');
    }

    const conteoCuarteles = {
      total: cuarteles.length,
      normal: cuarteles.filter((cuartel) => cuartel.estado === 'NORMAL').length,
      precaucion: cuarteles.filter((cuartel) => cuartel.estado === 'PRECAUCION').length,
      critico: cuarteles.filter((cuartel) => cuartel.estado === 'CRITICO').length,
    };
    const sensores = sensoresResult.rows[0];
    const actuadores = actuadoresResult.rows[0];

    return res.status(200).json({
      cuarteles: conteoCuarteles,
      sensores: {
        total: numero(sensores, 'total'),
        ok: numero(sensores, 'ok'),
        mantencion: numero(sensores, 'mantencion'),
        error: numero(sensores, 'error'),
      },
      actuadores: {
        total: numero(actuadores, 'total'),
        encendidos: numero(actuadores, 'encendidos'),
        apagados: numero(actuadores, 'apagados'),
        otros: numero(actuadores, 'otros'),
      },
      alertasActivas: numero(alertasResult.rows[0], 'total'),
      estanquePct: aNumero(predioResult.rows[0]?.estanque_pct),
      promedios: {
        humedadSuelo: aNumero(promediosResult.rows[0]?.humedad_suelo),
        temperatura: aNumero(promediosResult.rows[0]?.temperatura),
      },
    });
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
