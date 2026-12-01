const { pool, query } = require('../db');

const INTERVALO_MS = 10_000;
const NIVEL_MINIMO = 30;
const NIVEL_MAXIMO = 90;
const PASO_ESTANQUE = 5;

const AMPLITUDES_SENSOR = {
  HUMEDAD_SUELO: 1.2,
  TEMPERATURA: 0.4,
  HUMEDAD_RELATIVA: 1.5,
  RADIACION_SOLAR: 30,
  CAUDAL: 0.5,
};

function siguienteNivelEstanque(actual, direccion) {
  if (actual <= NIVEL_MINIMO) {
    return { valor: NIVEL_MINIMO + PASO_ESTANQUE, direccion: 1 };
  }
  if (actual >= NIVEL_MAXIMO) {
    return { valor: NIVEL_MAXIMO - PASO_ESTANQUE, direccion: -1 };
  }

  const valor = Math.min(
    NIVEL_MAXIMO,
    Math.max(NIVEL_MINIMO, actual + direccion * PASO_ESTANQUE),
  );
  return {
    valor,
    direccion: valor === NIVEL_MAXIMO ? -1 : valor === NIVEL_MINIMO ? 1 : direccion,
  };
}

function valorSensorSimulado(sensor, tiempoMs) {
  const base = Number(sensor.valor);
  const limites = [sensor.umbral_min, sensor.umbral_max]
    .map((limite) => (limite === null ? null : Number(limite)))
    .filter((limite) => limite !== null && Number.isFinite(limite));
  const distanciaLimite = limites.length > 0
    ? Math.min(...limites.map((limite) => Math.abs(base - limite)))
    : Number.POSITIVE_INFINITY;
  const amplitud = Math.min(
    AMPLITUDES_SENSOR[sensor.tipo] || 0.5,
    distanciaLimite * 0.2,
  );
  const fase = Number(sensor.id) * 1.618;
  const variacion = Math.sin((tiempoMs / 90_000) + fase) * amplitud;
  return Math.max(0, Number((base + variacion).toFixed(2)));
}

async function iniciarSimulacionDemo() {
  const normalizados = await query(
    `UPDATE actuadores
     SET estado = 'APAGADO'
     WHERE estado IN ('FALLA', 'MANTENCION', 'SIN_RESPUESTA')`,
  );
  if (normalizados.rowCount > 0) {
    console.info(`Se habilitaron ${normalizados.rowCount} actuadores para la demo.`);
  }

  const valoresBase = new Map();
  const inicio = Date.now();
  let direccionEstanque = 1;
  let ejecutando = false;

  async function actualizarDemo() {
    if (ejecutando) return;
    ejecutando = true;
    let client;
    try {
      client = await pool.connect();
      await client.query('BEGIN');
      const predioResult = await client.query(
        'SELECT estanque_pct FROM predio WHERE id = $1 FOR UPDATE',
        [1],
      );
      if (predioResult.rowCount === 0) {
        throw new Error('No existe el predio necesario para simular el estanque.');
      }

      const actual = Number(predioResult.rows[0].estanque_pct);
      const siguiente = siguienteNivelEstanque(actual, direccionEstanque);
      await client.query(
        'UPDATE predio SET estanque_pct = $1 WHERE id = $2',
        [siguiente.valor, 1],
      );

      const sensoresResult = await client.query(
        `SELECT id, tipo, valor, umbral_min, umbral_max
         FROM sensores
         WHERE estado_operativo = 'OK' AND valor IS NOT NULL`,
      );
      const sensoresActivos = sensoresResult.rows;
      const idsActivos = new Set(sensoresActivos.map((sensor) => sensor.id));
      for (const id of valoresBase.keys()) {
        if (!idsActivos.has(id)) valoresBase.delete(id);
      }

      const tiempoMs = Date.now() - inicio;
      for (const sensor of sensoresActivos) {
        if (!valoresBase.has(sensor.id)) {
          valoresBase.set(sensor.id, Number(sensor.valor));
        }
        const sensorBase = { ...sensor, valor: valoresBase.get(sensor.id) };
        const valor = valorSensorSimulado(sensorBase, tiempoMs);
        const sensorActualizado = await client.query(
          `UPDATE sensores
           SET valor = $1, actualizado_en = NOW()
           WHERE id = $2 AND estado_operativo = 'OK'`,
          [valor, sensor.id],
        );
        if (sensorActualizado.rowCount === 0) continue;
        await client.query(
          'INSERT INTO lecturas (sensor_id, valor, fecha) VALUES ($1, $2, NOW())',
          [sensor.id, valor],
        );
      }

      await client.query('COMMIT');
      direccionEstanque = siguiente.direccion;
    } catch (error) {
      if (client) await client.query('ROLLBACK');
      throw error;
    } finally {
      client?.release();
      ejecutando = false;
    }
  }

  const timer = setInterval(() => {
    actualizarDemo().catch((error) => {
      console.error(`Falló la actualización de datos de demo: ${error.message}`);
    });
  }, INTERVALO_MS);
  timer.unref();

  return () => clearInterval(timer);
}

module.exports = {
  INTERVALO_MS,
  NIVEL_MINIMO,
  NIVEL_MAXIMO,
  siguienteNivelEstanque,
  valorSensorSimulado,
  iniciarSimulacionDemo,
};
