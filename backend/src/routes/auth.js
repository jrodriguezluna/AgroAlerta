const bcrypt = require('bcryptjs');
const express = require('express');
const jwt = require('jsonwebtoken');
const { query } = require('../db');

const router = express.Router();
const ROLES = new Set(['TECNICO', 'SUPERVISOR', 'GERENTE']);
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_PATTERN = /^\+?\d{8,15}$/;

function crearToken(usuario) {
  return jwt.sign(
    { id: usuario.id, rol: usuario.rol, nombre: usuario.nombre },
    process.env.JWT_SECRET,
    { expiresIn: '8h' },
  );
}

function usuarioPublico(row) {
  return {
    id: row.id,
    nombre: row.nombre,
    email: row.email,
    rol: row.rol,
    telefono: row.telefono,
  };
}

router.post('/registro', async (req, res, next) => {
  const body = req.body;
  if (!body || typeof body !== 'object' || Array.isArray(body)) {
    return res.status(400).json({ error: 'Datos de registro inválidos' });
  }

  const nombre = typeof body.nombre === 'string' ? body.nombre.trim() : '';
  const emailIngresado = typeof body.email === 'string' ? body.email : '';
  const email = emailIngresado.trim().toLowerCase();
  const password = typeof body.password === 'string' ? body.password : '';
  const telefono = typeof body.telefono === 'string' ? body.telefono : '';
  const rol = typeof body.rol === 'string' ? body.rol : '';

  if (
    !nombre
    || nombre.length > 120
    || !EMAIL_PATTERN.test(email)
    || /\s/.test(emailIngresado)
    || email.length > 255
    || password.length < 6
    || !PHONE_PATTERN.test(telefono)
    || !ROLES.has(rol)
  ) {
    return res.status(400).json({ error: 'Los datos de registro no son válidos' });
  }

  try {
    const passwordHash = await bcrypt.hash(password, 10);
    const result = await query(
      `INSERT INTO usuarios (nombre, email, password_hash, telefono, rol)
       VALUES ($1, $2, $3, $4, $5)
       ON CONFLICT (email) DO NOTHING
       RETURNING id, nombre, email, rol, telefono`,
      [nombre, email, passwordHash, telefono, rol],
    );

    if (result.rowCount === 0) {
      return res.status(409).json({ error: 'Ese correo ya está registrado' });
    }

    const usuario = usuarioPublico(result.rows[0]);
    const token = crearToken(usuario);
    return res.status(201).json({ token, usuario });
  } catch (error) {
    if (error.code === '23505' && error.constraint === 'idx_usuarios_telefono_normalizado') {
      return res.status(409).json({ error: 'Ese teléfono ya está registrado' });
    }
    return next(error);
  }
});

router.post('/login', async (req, res, next) => {
  const body = req.body;
  const email = typeof body?.email === 'string' ? body.email.trim().toLowerCase() : '';
  const password = typeof body?.password === 'string' ? body.password : '';

  if (!email || !password || /\s/.test(email) || !EMAIL_PATTERN.test(email)) {
    return res.status(401).json({ error: 'Correo o contraseña incorrectos' });
  }

  try {
    const result = await query(
      `SELECT id, nombre, email, password_hash, rol, telefono
       FROM usuarios
       WHERE email = $1
       LIMIT 1`,
      [email],
    );
    const row = result.rows[0];
    if (!row || !(await bcrypt.compare(password, row.password_hash))) {
      return res.status(401).json({ error: 'Correo o contraseña incorrectos' });
    }

    const usuario = usuarioPublico(row);
    const token = crearToken(usuario);
    return res.status(200).json({ token, usuario });
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
