const jwt = require('jsonwebtoken');

const ROLES = ['TECNICO', 'SUPERVISOR', 'GERENTE'];

function verificarToken(req, res, next) {
  const authorization = req.get('Authorization');
  if (!authorization) {
    return res.status(401).json({ error: 'Sesión no iniciada' });
  }

  const coincidencia = authorization.match(/^Bearer\s+(.+)$/i);
  if (!coincidencia) {
    return res.status(401).json({ error: 'Sesión expirada' });
  }

  try {
    const contenido = jwt.verify(coincidencia[1].trim(), process.env.JWT_SECRET);
    if (
      !contenido
      || typeof contenido !== 'object'
      || !Number.isInteger(contenido.id)
      || !ROLES.includes(contenido.rol)
      || typeof contenido.nombre !== 'string'
    ) {
      return res.status(401).json({ error: 'Sesión expirada' });
    }

    req.usuario = {
      id: contenido.id,
      rol: contenido.rol,
      nombre: contenido.nombre,
    };
    return next();
  } catch (error) {
    if (error instanceof jwt.JsonWebTokenError) {
      return res.status(401).json({ error: 'Sesión expirada' });
    }
    return next(error);
  }
}

function requerirRol(...roles) {
  return (req, res, next) => {
    if (!req.usuario || !roles.includes(req.usuario.rol)) {
      return res.status(403).json({ error: 'No tienes permiso para esta acción' });
    }
    return next();
  };
}

module.exports = { verificarToken, requerirRol };
