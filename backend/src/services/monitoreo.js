const { query } = require('../db');
const {
  aNumero,
  formatearResumenSensor,
  formatearUmbral,
  formatearValor,
} = require('./formato');

const PRIORIDAD_ESTADO = {
  NORMAL: 0,
  SIN_DATOS: -1,
  PRECAUCION: 1,
  CRITICO: 2,
};

function porcentajeDeDesviacion(valor, limite) {
  return Math.abs(valor - limite) / (Math.abs(limite) || 1);
}

function calcularEstadoSensor(sensor) {
  const valor = aNumero(sensor.valor);
  if (sensor.estado_operativo === 'ERROR') {
    return 'CRITICO';
  }
  if (valor === null || sensor.estado_operativo !== 'OK') {
    return 'SIN_DATOS';
  }

  const minimo = aNumero(sensor.umbral_min);
  const maximo = aNumero(sensor.umbral_max);

  if (minimo !== null && valor < minimo) {
    return porcentajeDeDesviacion(valor, minimo) > 0.05 ? 'CRITICO' : 'PRECAUCION';
  }
  if (maximo !== null && valor > maximo) {
    return porcentajeDeDesviacion(valor, maximo) > 0.05 ? 'CRITICO' : 'PRECAUCION';
  }

  const cercaDelMinimo = minimo !== null
    && valor >= minimo
    && porcentajeDeDesviacion(valor, minimo) < 0.10;
  const cercaDelMaximo = maximo !== null
    && valor <= maximo
    && porcentajeDeDesviacion(valor, maximo) < 0.10;

  return cercaDelMinimo || cercaDelMaximo ? 'PRECAUCION' : 'NORMAL';
}

function estaFueraDeUmbral(sensor) {
  const valor = aNumero(sensor.valor);
  if (valor === null) return false;

  const minimo = aNumero(sensor.umbral_min);
  const maximo = aNumero(sensor.umbral_max);
  return (minimo !== null && valor < minimo) || (maximo !== null && valor > maximo);
}

function estadoMasGrave(estados) {
  return estados.reduce((peor, estado) => (
    PRIORIDAD_ESTADO[estado] > PRIORIDAD_ESTADO[peor] ? estado : peor
  ), 'SIN_DATOS');
}

function calcularEstadoCuartel(sensores) {
  const estadosConDatos = sensores
    .map(calcularEstadoSensor)
    .filter((estado) => estado !== 'SIN_DATOS');
  return estadosConDatos.length === 0 ? 'SIN_DATOS' : estadoMasGrave(estadosConDatos);
}

function calcularTendencia(lecturas) {
  const valores = lecturas
    .map((lectura) => aNumero(
      lectura !== null && typeof lectura === 'object' ? lectura.valor : lectura,
    ))
    .filter((valor) => valor !== null);
  if (valores.length < 2) {
    return 'ESTABLE';
  }

  const primero = valores[0];
  const ultimo = valores[valores.length - 1];
  const diferencia = primero === 0
    ? (ultimo === 0 ? 0 : Math.sign(ultimo))
    : (ultimo - primero) / Math.abs(primero);

  if (diferencia > 0.03) return 'SUBE';
  if (diferencia < -0.03) return 'BAJA';
  return 'ESTABLE';
}

function respuestaSensor(sensor, lecturas) {
  return {
    id: sensor.id,
    tipo: sensor.tipo,
    nombre: sensor.nombre,
    valor: formatearValor(sensor.valor),
    unidad: sensor.unidad,
    estado: calcularEstadoSensor(sensor),
    estadoOperativo: sensor.estado_operativo,
    umbral: formatearUmbral(sensor.umbral_min, sensor.umbral_max, sensor.unidad),
    tendencia: calcularTendencia(lecturas),
    historial: lecturas
      .map((lectura) => aNumero(lectura.valor))
      .filter((valor) => valor !== null),
  };
}

async function obtenerLecturasRecientes(sensorIds) {
  const lecturasPorSensor = new Map(sensorIds.map((id) => [id, []]));
  if (sensorIds.length === 0) return lecturasPorSensor;

  const result = await query(
    `SELECT sensor_id, valor, fecha, id
     FROM (
       SELECT sensor_id, valor, fecha, id,
              ROW_NUMBER() OVER (
                PARTITION BY sensor_id
                ORDER BY fecha DESC, id DESC
              ) AS posicion
       FROM lecturas
       WHERE sensor_id = ANY($1::int[])
     ) ultimas
     WHERE posicion <= 6
     ORDER BY sensor_id, fecha ASC, id ASC`,
    [sensorIds],
  );
  for (const lectura of result.rows) {
    lecturasPorSensor.get(lectura.sensor_id).push(lectura);
  }
  return lecturasPorSensor;
}

function resumenSupervisor(sensores, estado, rol) {
  if (rol !== 'SUPERVISOR' || estado === 'NORMAL' || sensores.length === 0) {
    return null;
  }

  const sensoresConDatos = sensores
    .filter((sensor) => calcularEstadoSensor(sensor) !== 'SIN_DATOS');
  const candidatos = sensoresConDatos.length > 0 ? sensoresConDatos : sensores;
  const sensorPrioritario = candidatos.reduce((peor, actual) => (
    PRIORIDAD_ESTADO[calcularEstadoSensor(actual)]
      > PRIORIDAD_ESTADO[calcularEstadoSensor(peor)]
      ? actual
      : peor
  ));
  return formatearResumenSensor(sensorPrioritario);
}

async function obtenerSensorPorId(id) {
  const result = await query(
    `SELECT id, tipo, nombre, unidad, umbral_min, umbral_max, valor, estado_operativo
     FROM sensores
     WHERE id = $1`,
    [id],
  );
  const sensor = result.rows[0];
  if (!sensor) return null;

  const lecturasPorSensor = await obtenerLecturasRecientes([sensor.id]);
  return respuestaSensor(sensor, lecturasPorSensor.get(sensor.id));
}

async function obtenerCuarteles(rol) {
  const cuartelesResult = await query(
    'SELECT id, nombre, estacion FROM cuarteles ORDER BY id',
  );
  const cuarteles = cuartelesResult.rows;
  if (cuarteles.length === 0) {
    return [];
  }

  const cuartelIds = cuarteles.map((cuartel) => cuartel.id);
  const sensoresResult = await query(
    `SELECT id, cuartel_id, tipo, nombre, unidad, umbral_min, umbral_max, valor, estado_operativo
     FROM sensores
     WHERE cuartel_id = ANY($1::int[])
     ORDER BY id`,
    [cuartelIds],
  );
  const actuadoresResult = await query(
    `SELECT id, cuartel_id, nombre, tipo, estado
     FROM actuadores
     WHERE cuartel_id = ANY($1::int[])
     ORDER BY id`,
    [cuartelIds],
  );

  const sensores = sensoresResult.rows;
  const sensorIds = sensores.map((sensor) => sensor.id);
  const lecturasPorSensor = await obtenerLecturasRecientes(sensorIds);

  const sensoresPorCuartel = new Map(cuartelIds.map((id) => [id, []]));
  for (const sensor of sensores) {
    sensoresPorCuartel.get(sensor.cuartel_id).push({
      ...sensor,
      respuesta: respuestaSensor(sensor, lecturasPorSensor.get(sensor.id) || []),
    });
  }

  const actuadoresPorCuartel = new Map(cuartelIds.map((id) => [id, []]));
  for (const actuador of actuadoresResult.rows) {
    actuadoresPorCuartel.get(actuador.cuartel_id).push({
      id: actuador.id,
      nombre: actuador.nombre,
      tipo: actuador.tipo,
      estado: actuador.estado,
    });
  }

  return cuarteles.map((cuartel) => {
    const sensoresCuartel = sensoresPorCuartel.get(cuartel.id);
    const estado = calcularEstadoCuartel(sensoresCuartel);
    return {
      id: cuartel.id,
      nombre: cuartel.nombre,
      estacion: cuartel.estacion,
      estado,
      resumenSupervisor: resumenSupervisor(sensoresCuartel, estado, rol),
      sensores: sensoresCuartel.map((sensor) => sensor.respuesta),
      actuadores: actuadoresPorCuartel.get(cuartel.id),
    };
  });
}

function estadoDeSistemaSensores(sensores) {
  const estados = sensores.map(calcularEstadoSensor);
  return estados.length === 0 ? 'SIN_DATOS' : estadoMasGrave(estados);
}

function calcularEstadoAntiheladas(estados) {
  if (estados.length === 0 || estados.every((estado) => estado === 'SIN_RESPUESTA')) {
    return 'SIN_DATOS';
  }
  if (estados.includes('FALLA')) {
    return 'CRITICO';
  }
  return estados.every((estado) => estado === 'ENCENDIDO') ? 'NORMAL' : 'PRECAUCION';
}

function calcularEstadoRiego(estadosActuadores) {
  if (estadosActuadores.length === 0) {
    return 'SIN_DATOS';
  }
  if (estadosActuadores.includes('FALLA')) {
    return 'CRITICO';
  }
  if (estadosActuadores.includes('MANTENCION') || estadosActuadores.includes('SIN_RESPUESTA')) {
    return 'PRECAUCION';
  }
  return 'NORMAL';
}

async function obtenerSistemas() {
  const [cuarteles, riegoResult, antiheladasResult, predioResult, temperaturasResult] =
    await Promise.all([
      obtenerCuarteles('TECNICO'),
      query(
        `SELECT
           COUNT(DISTINCT cuartel_id)
             FILTER (WHERE tipo = 'ELECTROVALVULA' AND estado = 'ENCENDIDO') AS activos,
           ARRAY_AGG(estado) AS estados
         FROM actuadores
         WHERE tipo IN ('ELECTROVALVULA', 'BOMBA')`,
      ),
      query(
        `SELECT estado
         FROM actuadores
         WHERE tipo = 'TORRE_ANTIHELO'
         ORDER BY id`,
      ),
      query('SELECT estanque_pct FROM predio WHERE id = $1', [1]),
      query(
        `SELECT valor, umbral_min, umbral_max, estado_operativo
         FROM sensores
         WHERE tipo = $1
         ORDER BY id`,
        ['TEMPERATURA'],
      ),
    ]);

  const totalCuarteles = cuarteles.length;
  const cuartelesConRiego = Number(riegoResult.rows[0]?.activos || 0);
  const estadoRiego = calcularEstadoRiego(riegoResult.rows[0]?.estados || []);

  const estadosAntiheladas = antiheladasResult.rows.map(({ estado }) => estado);
  const torresActivas = estadosAntiheladas.filter((estado) => estado === 'ENCENDIDO').length;
  const estadoAntiheladas = calcularEstadoAntiheladas(estadosAntiheladas);

  const estanquePct = aNumero(predioResult.rows[0]?.estanque_pct);
  const temperaturas = temperaturasResult.rows;
  const temperaturasValidas = temperaturas
    .filter((sensor) => sensor.estado_operativo === 'OK')
    .map((sensor) => aNumero(sensor.valor))
    .filter((valor) => valor !== null);
  const promedioTemperatura = temperaturasValidas.length > 0
    ? temperaturasValidas.reduce((suma, valor) => suma + valor, 0) / temperaturasValidas.length
    : null;

  return [
    {
      tipo: 'RIEGO',
      nombre: 'Riego',
      valor: `${cuartelesConRiego}/${totalCuarteles}`,
      unidad: 'cuarteles',
      estado: estadoRiego,
    },
    {
      tipo: 'ANTIHELADAS',
      nombre: 'Anti-heladas',
      valor: `${torresActivas}/${estadosAntiheladas.length}`,
      unidad: 'torres activas',
      estado: estadoAntiheladas,
    },
    {
      tipo: 'ESTANQUE',
      nombre: 'Estanque',
      valor: formatearValor(estanquePct),
      unidad: '%',
      estado: calcularEstadoSensor({
        valor: estanquePct,
        estado_operativo: 'OK',
        umbral_min: 30,
        umbral_max: null,
      }),
      porcentaje: estanquePct === null ? null : estanquePct / 100,
    },
    {
      tipo: 'CLIMA',
      nombre: 'Temperatura promedio',
      valor: formatearValor(promedioTemperatura),
      unidad: '°C',
      estado: estadoDeSistemaSensores(temperaturas),
    },
  ];
}

module.exports = {
  calcularEstadoSensor,
  calcularEstadoCuartel,
  calcularEstadoAntiheladas,
  calcularEstadoRiego,
  calcularTendencia,
  estaFueraDeUmbral,
  obtenerSensorPorId,
  obtenerCuarteles,
  obtenerSistemas,
};
