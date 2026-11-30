const bcrypt = require('bcryptjs');
const { pool } = require('./db');

const usuarios = [
  {
    nombre: 'Supervisor AgroAlerta',
    email: 'supervisor@agroalerta.cl',
    password: 'supervisor123',
    telefono: '+56911111111',
    rol: 'SUPERVISOR',
  },
  {
    nombre: 'Técnico AgroAlerta',
    email: 'tecnico@agroalerta.cl',
    password: 'tecnico123',
    telefono: '+56922222222',
    rol: 'TECNICO',
  },
  {
    nombre: 'Gerente AgroAlerta',
    email: 'gerente@agroalerta.cl',
    password: 'gerente123',
    telefono: '+56933333333',
    rol: 'GERENTE',
  },
];

const cuarteles = [
  {
    key: 'c1',
    nombre: 'Cuartel 1',
    estacion: 'Estación Norte',
    sensores: [
      { key: 'c1_humedad', tipo: 'HUMEDAD_SUELO', nombre: 'Humedad de suelo', unidad: '%', min: 35, max: null, historial: [51, 52, 53, 52, 52, 52] },
      { key: 'c1_temperatura', tipo: 'TEMPERATURA', nombre: 'Temperatura', unidad: '°C', min: 3, max: null, historial: [7.6, 7.8, 8, 8.1, 8.1, 8.1] },
      { key: 'c1_humedad_relativa', tipo: 'HUMEDAD_RELATIVA', nombre: 'Humedad relativa', unidad: '%', min: 40, max: 80, historial: [60, 61, 61, 62, 61, 61] },
      { key: 'c1_radiacion', tipo: 'RADIACION_SOLAR', nombre: 'Radiación solar', unidad: 'W/m²', min: null, max: 900, historial: [420, 480, 540, 590, 620, 640] },
      { key: 'c1_caudal', tipo: 'CAUDAL', nombre: 'Caudal', unidad: 'L/min', min: 10, max: null, historial: [16, 16, 15, 16, 16, 16] },
    ],
    actuadores: [
      { nombre: 'Electroválvula principal', tipo: 'ELECTROVALVULA', estado: 'ENCENDIDO' },
      { nombre: 'Bomba de riego', tipo: 'BOMBA', estado: 'ENCENDIDO' },
      { nombre: 'Torre anti-heladas', tipo: 'TORRE_ANTIHELO', estado: 'APAGADO' },
    ],
  },
  {
    key: 'c2',
    nombre: 'Cuartel 2',
    estacion: 'Estación Norte',
    sensores: [
      { key: 'c2_humedad', tipo: 'HUMEDAD_SUELO', nombre: 'Humedad de suelo', unidad: '%', min: 35, max: null, historial: [42, 40, 39, 38, 37, 36] },
      { key: 'c2_temperatura', tipo: 'TEMPERATURA', nombre: 'Temperatura', unidad: '°C', min: 3, max: null, historial: [7.5, 7.7, 7.8, 7.9, 7.9, 7.9] },
      { key: 'c2_humedad_relativa', tipo: 'HUMEDAD_RELATIVA', nombre: 'Humedad relativa', unidad: '%', min: 40, max: 80, historial: [63, 64, 64, 65, 64, 64] },
      { key: 'c2_radiacion', tipo: 'RADIACION_SOLAR', nombre: 'Radiación solar', unidad: 'W/m²', min: null, max: 900, historial: [], estadoOperativo: 'MANTENCION' },
      { key: 'c2_caudal', tipo: 'CAUDAL', nombre: 'Caudal', unidad: 'L/min', min: 10, max: null, historial: [15, 15, 16, 15, 15, 15] },
    ],
    actuadores: [
      { nombre: 'Electroválvula principal', tipo: 'ELECTROVALVULA', estado: 'MANTENCION' },
      { nombre: 'Bomba de riego', tipo: 'BOMBA', estado: 'APAGADO' },
    ],
  },
  {
    key: 'c3',
    nombre: 'Cuartel 3',
    estacion: 'Estación Central',
    sensores: [
      { key: 'c3_humedad', tipo: 'HUMEDAD_SUELO', nombre: 'Humedad de suelo', unidad: '%', min: 35, max: null, historial: [40, 38, 36, 34, 32, 31] },
      { key: 'c3_temperatura', tipo: 'TEMPERATURA', nombre: 'Temperatura', unidad: '°C', min: 3, max: null, historial: [7.2, 7.3, 7.4, 7.4, 7.4, 7.4] },
      { key: 'c3_humedad_relativa', tipo: 'HUMEDAD_RELATIVA', nombre: 'Humedad relativa', unidad: '%', min: 40, max: 80, historial: [60, 62, 64, 65, 67, 68] },
      { key: 'c3_radiacion', tipo: 'RADIACION_SOLAR', nombre: 'Radiación solar', unidad: 'W/m²', min: null, max: 900, historial: [], estadoOperativo: 'MANTENCION' },
      { key: 'c3_caudal', tipo: 'CAUDAL', nombre: 'Caudal', unidad: 'L/min', min: 10, max: null, historial: [18, 17, 16, 15, 14, 14] },
    ],
    actuadores: [
      { nombre: 'Electroválvula principal', tipo: 'ELECTROVALVULA', estado: 'FALLA' },
      { nombre: 'Válvula auxiliar', tipo: 'ELECTROVALVULA', estado: 'ENCENDIDO' },
      { nombre: 'Bomba de riego', tipo: 'BOMBA', estado: 'ENCENDIDO' },
      { nombre: 'Torre anti-heladas', tipo: 'TORRE_ANTIHELO', estado: 'SIN_RESPUESTA' },
    ],
  },
  {
    key: 'c4',
    nombre: 'Cuartel 4',
    estacion: 'Estación Sur',
    sensores: [
      { key: 'c4_humedad', tipo: 'HUMEDAD_SUELO', nombre: 'Humedad de suelo', unidad: '%', min: 35, max: null, historial: [44, 44, 45, 44, 44, 44] },
      { key: 'c4_temperatura', tipo: 'TEMPERATURA', nombre: 'Temperatura', unidad: '°C', min: 3, max: null, historial: [4.2, 3.8, 3.1, 2.6, 2.2, 1.8] },
      { key: 'c4_humedad_relativa', tipo: 'HUMEDAD_RELATIVA', nombre: 'Humedad relativa', unidad: '%', min: 40, max: 80, historial: [70, 73, 76, 78, 80, 82], estadoOperativo: 'ERROR' },
      { key: 'c4_radiacion', tipo: 'RADIACION_SOLAR', nombre: 'Radiación solar', unidad: 'W/m²', min: null, max: 900, historial: [260, 220, 180, 150, 130, 120] },
      { key: 'c4_caudal', tipo: 'CAUDAL', nombre: 'Caudal', unidad: 'L/min', min: 10, max: null, historial: [13, 13, 14, 13, 13, 13] },
    ],
    actuadores: [
      { nombre: 'Electroválvula principal', tipo: 'ELECTROVALVULA', estado: 'ENCENDIDO' },
      { nombre: 'Bomba de riego', tipo: 'BOMBA', estado: 'ENCENDIDO' },
      { nombre: 'Torre anti-heladas', tipo: 'TORRE_ANTIHELO', estado: 'MANTENCION' },
    ],
  },
];

function fechaEnSantiago(diasAtras, hora, minuto) {
  const zona = 'America/Santiago';
  const formatoFecha = new Intl.DateTimeFormat('en-CA', {
    timeZone: zona,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
  const partesFecha = Object.fromEntries(
    formatoFecha.formatToParts(new Date())
      .filter(({ type }) => type !== 'literal')
      .map(({ type, value }) => [type, Number(value)]),
  );
  const fechaObjetivo = new Date(Date.UTC(
    partesFecha.year,
    partesFecha.month - 1,
    partesFecha.day - diasAtras,
    12,
  ));
  const year = fechaObjetivo.getUTCFullYear();
  const month = fechaObjetivo.getUTCMonth();
  const day = fechaObjetivo.getUTCDate();
  const horaUtcAproximada = Date.UTC(year, month, day, hora, minuto);

  const offsetText = new Intl.DateTimeFormat('en-US', {
    timeZone: zona,
    timeZoneName: 'shortOffset',
  }).formatToParts(new Date(horaUtcAproximada))
    .find(({ type }) => type === 'timeZoneName')?.value;
  const offset = offsetText?.match(/^GMT([+-])(\d{1,2})(?::(\d{2}))?$/);
  if (!offset) {
    throw new Error(`No se pudo determinar el huso horario de ${zona}`);
  }

  const signo = offset[1] === '-' ? -1 : 1;
  const minutosOffset = signo * (Number(offset[2]) * 60 + Number(offset[3] || 0));
  return new Date(horaUtcAproximada - minutosOffset * 60_000);
}

const alertas = [
  {
    sensor: 'c4_temperatura',
    cuartel: 'c4',
    titulo: 'Riesgo de helada',
    tipo: 'HELADA',
    severidad: 'CRITICA',
    estado: 'NUEVA',
    ubicacion: 'Cuartel 4 · Estación Sur',
    descripcion: 'Temperatura fuera de rango seguro.',
    avisoTecnico: 'Temperatura fuera de rango',
    instruccionTecnico: 'Informe a su supervisor y revise el sistema anti-heladas.',
    valor: 1.8,
    umbral: 3,
    unidad: '°C',
    accion: {
      titulo: 'Verificar sistema anti-heladas',
      supervisor: 'Inspeccionar activación y temperatura del Cuartel 4.',
      tecnico: 'Revise el sistema anti-heladas del Cuartel 4.',
    },
    detectada: [0, 5, 40],
    notificada: [0, 5, 41],
  },
  {
    sensor: 'c3_humedad',
    cuartel: 'c3',
    titulo: 'Humedad de suelo baja',
    tipo: 'HUMEDAD',
    severidad: 'ADVERTENCIA',
    estado: 'REVISADA',
    ubicacion: 'Cuartel 3 · Estación Central',
    descripcion: 'La humedad del suelo está bajo el mínimo.',
    avisoTecnico: 'Humedad fuera de rango',
    instruccionTecnico: 'Revise la válvula C3 del Cuartel 3.',
    valor: 31,
    umbral: 35,
    unidad: '%',
    accion: {
      titulo: 'Revisar el riego del Cuartel 3',
      supervisor: 'Verificar la electroválvula C3 y la humedad del suelo.',
      tecnico: 'Revise la válvula C3 del Cuartel 3.',
    },
    detectada: [0, 5, 30],
    notificada: [0, 5, 31],
    revisadaPor: 'm.soto',
    revisada: [0, 5, 52],
  },
  {
    sensor: null,
    cuartel: null,
    titulo: 'Nivel de estanque recuperado',
    tipo: 'NIVEL_AGUA',
    severidad: 'INFORMATIVA',
    estado: 'RESUELTA',
    ubicacion: 'Estanque principal',
    descripcion: 'El nivel del estanque volvió al rango normal.',
    avisoTecnico: 'Nivel de estanque normal',
    instruccionTecnico: 'No se requiere ninguna acción.',
    valor: 72,
    umbral: 30,
    unidad: '%',
    accion: null,
    detectada: [0, 3, 50],
    notificada: [0, 3, 51],
    revisadaPor: 'm.soto',
    revisada: [0, 4, 5],
    resuelta: [0, 4, 21],
  },
  {
    sensor: 'c2_caudal',
    cuartel: 'c2',
    titulo: 'Caudal normalizado',
    tipo: 'FUGA',
    severidad: 'INFORMATIVA',
    estado: 'RESUELTA',
    ubicacion: 'Cuartel 2 · Estación Norte',
    descripcion: 'El caudal volvió al rango normal.',
    avisoTecnico: 'Caudal normal',
    instruccionTecnico: 'No se requiere ninguna acción.',
    valor: 14,
    umbral: 10,
    unidad: 'L/min',
    accion: null,
    detectada: [1, 17, 32],
    notificada: [1, 17, 33],
    revisadaPor: 'c.munoz',
    revisada: [1, 17, 50],
    resuelta: [1, 18, 10],
  },
];

async function seed() {
  if (!process.env.DATABASE_URL) {
    throw new Error('Falta configurar DATABASE_URL antes de ejecutar el seed');
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('SELECT pg_advisory_xact_lock($1)', [20261130]);
    const { rows } = await client.query(
      'SELECT EXISTS (SELECT 1 FROM usuarios) AS hay_usuarios',
    );
    if (rows[0].hay_usuarios) {
      await client.query('COMMIT');
      return false;
    }

    for (const usuario of usuarios) {
      const passwordHash = await bcrypt.hash(usuario.password, 10);
      await client.query(
        `INSERT INTO usuarios (nombre, email, password_hash, telefono, rol)
         VALUES ($1, $2, $3, $4, $5)`,
        [usuario.nombre, usuario.email, passwordHash, usuario.telefono, usuario.rol],
      );
    }

    await client.query(
      'INSERT INTO predio (nombre, estanque_pct) VALUES ($1, $2)',
      ['Predio AgroAlerta', 72],
    );

    const cuartelIds = new Map();
    for (const cuartel of cuarteles) {
      const result = await client.query(
        'INSERT INTO cuarteles (nombre, estacion) VALUES ($1, $2) RETURNING id',
        [cuartel.nombre, cuartel.estacion],
      );
      cuartelIds.set(cuartel.key, result.rows[0].id);
    }

    const sensorIds = new Map();
    const fechaBase = Date.now();
    for (const cuartel of cuarteles) {
      for (const sensor of cuartel.sensores) {
        const estadoOperativo = sensor.estadoOperativo || 'OK';
        const historial = sensor.historial;
        const valorActual = historial.length > 0 ? historial[historial.length - 1] : null;
        const result = await client.query(
          `INSERT INTO sensores
             (cuartel_id, tipo, nombre, unidad, umbral_min, umbral_max, valor, estado_operativo)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
           RETURNING id`,
          [
            cuartelIds.get(cuartel.key),
            sensor.tipo,
            sensor.nombre,
            sensor.unidad,
            sensor.min,
            sensor.max,
            valorActual,
            estadoOperativo,
          ],
        );
        const sensorId = result.rows[0].id;
        sensorIds.set(sensor.key, sensorId);

        for (let index = 0; index < 6; index += 1) {
          const value = historial.length > 0 ? historial[index] : null;
          const fecha = new Date(fechaBase - (5 - index) * 10 * 60_000);
          await client.query(
            'INSERT INTO lecturas (sensor_id, valor, fecha) VALUES ($1, $2, $3)',
            [sensorId, value, fecha],
          );
        }
      }

      for (const actuador of cuartel.actuadores) {
        await client.query(
          `INSERT INTO actuadores (cuartel_id, nombre, tipo, estado)
           VALUES ($1, $2, $3, $4)`,
          [cuartelIds.get(cuartel.key), actuador.nombre, actuador.tipo, actuador.estado],
        );
      }
    }

    for (const alerta of alertas) {
      const detectadaEn = fechaEnSantiago(...alerta.detectada);
      const notificadaEn = fechaEnSantiago(...alerta.notificada);
      const revisadaEn = alerta.revisada ? fechaEnSantiago(...alerta.revisada) : null;
      const resueltaEn = alerta.resuelta ? fechaEnSantiago(...alerta.resuelta) : null;
      const accion = alerta.accion;
      await client.query(
        `INSERT INTO alertas (
           sensor_id, cuartel_id, titulo, tipo, severidad, estado_gestion, ubicacion,
           descripcion, aviso_tecnico, instruccion_tecnico, valor_medido, umbral, unidad,
           accion_titulo, accion_detalle_supervisor, accion_detalle_tecnico,
           detectada_en, notificada_en, revisada_por, revisada_en, resuelta_en, creada_en
         ) VALUES (
           $1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16,
           $17, $18, $19, $20, $21, $17
         )`,
        [
          alerta.sensor ? sensorIds.get(alerta.sensor) : null,
          alerta.cuartel ? cuartelIds.get(alerta.cuartel) : null,
          alerta.titulo,
          alerta.tipo,
          alerta.severidad,
          alerta.estado,
          alerta.ubicacion,
          alerta.descripcion,
          alerta.avisoTecnico,
          alerta.instruccionTecnico,
          alerta.valor,
          alerta.umbral,
          alerta.unidad,
          accion?.titulo ?? null,
          accion?.supervisor ?? null,
          accion?.tecnico ?? null,
          detectadaEn,
          notificadaEn,
          alerta.revisadaPor ?? null,
          revisadaEn,
          resueltaEn,
        ],
      );
    }

    await client.query('COMMIT');
    return true;
  } catch (error) {
    await client.query('ROLLBACK');
    throw error;
  } finally {
    client.release();
  }
}

if (require.main === module) {
  seed()
    .then((inserted) => {
      if (inserted) {
        console.info('Datos iniciales de AgroAlerta insertados.');
      } else {
        console.info('Ya existen usuarios; no se modificaron los datos.');
      }
    })
    .catch((error) => {
      console.error(`No se pudo ejecutar el seed: ${error.message}`);
      process.exitCode = 1;
    })
    .finally(() => pool.end());
}

module.exports = { seed };
