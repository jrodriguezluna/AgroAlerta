const test = require('node:test');
const assert = require('node:assert/strict');
const jwt = require('jsonwebtoken');
const { verificarToken, requerirRol } = require('../src/auth');

const SECRET = 'clave-de-prueba';

function respuestaFalsa() {
  return {
    statusCode: null,
    body: null,
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(body) {
      this.body = body;
      return this;
    },
  };
}

test('verificarToken distingue sesión ausente de token inválido o expirado', () => {
  process.env.JWT_SECRET = SECRET;
  const sinHeader = respuestaFalsa();
  verificarToken({ get: () => undefined }, sinHeader, assert.fail);
  assert.equal(sinHeader.statusCode, 401);
  assert.deepEqual(sinHeader.body, { error: 'Sesión no iniciada' });

  const expirado = jwt.sign(
    { id: 1, rol: 'TECNICO', nombre: 'Técnico' },
    SECRET,
    { expiresIn: -1 },
  );
  const conTokenExpirado = respuestaFalsa();
  verificarToken({ get: () => `Bearer ${expirado}` }, conTokenExpirado, assert.fail);
  assert.equal(conTokenExpirado.statusCode, 401);
  assert.deepEqual(conTokenExpirado.body, { error: 'Sesión expirada' });
});

test('verificarToken adjunta las claims necesarias del token válido', () => {
  process.env.JWT_SECRET = SECRET;
  const token = jwt.sign(
    { id: 7, rol: 'SUPERVISOR', nombre: 'Supervisor' },
    SECRET,
    { expiresIn: '8h' },
  );
  const req = { get: () => `Bearer ${token}` };
  let llamadaSiguiente = false;

  verificarToken(req, respuestaFalsa(), () => {
    llamadaSiguiente = true;
  });

  assert.equal(llamadaSiguiente, true);
  assert.deepEqual(req.usuario, { id: 7, rol: 'SUPERVISOR', nombre: 'Supervisor' });
});

test('requerirRol rechaza un rol no autorizado con el mensaje contractual', () => {
  const res = respuestaFalsa();
  requerirRol('SUPERVISOR')({ usuario: { rol: 'TECNICO' } }, res, assert.fail);

  assert.equal(res.statusCode, 403);
  assert.deepEqual(res.body, { error: 'No tienes permiso para esta acción' });
});
