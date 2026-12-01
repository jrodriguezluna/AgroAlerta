const fs = require('node:fs/promises');
const path = require('node:path');
const cors = require('cors');
const express = require('express');
const { pool, query } = require('./db');
const actuadoresRoutes = require('./routes/actuadores');
const alertasRoutes = require('./routes/alertas');
const authRoutes = require('./routes/auth');
const cuartelesRoutes = require('./routes/cuarteles');
const resumenRoutes = require('./routes/resumen');
const sensoresRoutes = require('./routes/sensores');
const sistemasRoutes = require('./routes/sistemas');
const { seed } = require('./seed');
const { aplicarIndiceTelefonoUnico } = require('./migrations');
const { iniciarSimulacionDemo } = require('./services/simulacionDemo');

const app = express();

app.use(cors());
app.use(express.json());

app.use('/api/auth', authRoutes);
app.use('/api/actuadores', actuadoresRoutes);
app.use('/api/alertas', alertasRoutes);
app.use('/api/cuarteles', cuartelesRoutes);
app.use('/api/resumen', resumenRoutes);
app.use('/api/sensores', sensoresRoutes);
app.use('/api/sistemas', sistemasRoutes);

app.use('/api', (req, res) => {
  res.status(404).json({ error: 'Ruta no encontrada' });
});

app.use((req, res) => {
  res.status(404).json({ error: 'Ruta no encontrada' });
});

app.use((error, req, res, next) => {
  if (res.headersSent) {
    return next(error);
  }

  const status = Number.isInteger(error.status) ? error.status : 500;
  const mensaje = status >= 500
    ? 'Error interno del servidor'
    : status === 413
      ? 'La solicitud es demasiado grande'
      : 'Solicitud inválida';
  if (status >= 500) {
    console.error(`Error HTTP ${status}: ${error.message}`);
  }
  res.status(status).json({ error: mensaje });
});

async function iniciarServidor() {
  if (!process.env.DATABASE_URL) {
    throw new Error('Falta configurar DATABASE_URL en backend/.env');
  }
  if (!process.env.JWT_SECRET) {
    throw new Error('Falta configurar JWT_SECRET en backend/.env');
  }

  const schema = await fs.readFile(path.join(__dirname, 'schema.sql'), 'utf8');
  await query(schema);
  await aplicarIndiceTelefonoUnico();
  const inserted = await seed();
  if (inserted) {
    console.info('Esquema aplicado y datos iniciales cargados.');
  } else {
    console.info('Esquema aplicado; ya había usuarios y se omitió el seed.');
  }

  const port = Number(process.env.PORT || 3000);
  if (!Number.isInteger(port) || port < 1 || port > 65535) {
    throw new Error('PORT debe ser un puerto válido entre 1 y 65535');
  }

  const detenerSimulacion = process.env.DEMO_MODE === 'true'
    ? await iniciarSimulacionDemo()
    : null;
  const server = app.listen(port, () => {
    console.info(`Backend AgroAlerta escuchando en el puerto ${port}.`);
  });

  const cerrar = () => {
    server.close(async () => {
      detenerSimulacion?.();
      await pool.end();
    });
  };
  process.once('SIGINT', cerrar);
  process.once('SIGTERM', cerrar);
  return server;
}

if (require.main === module) {
  iniciarServidor().catch(async (error) => {
    console.error(`No se pudo iniciar el backend: ${error.message}`);
    await pool.end();
    process.exitCode = 1;
  });
}

module.exports = { app, iniciarServidor };
