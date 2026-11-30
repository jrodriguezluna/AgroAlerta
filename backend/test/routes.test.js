const test = require('node:test');
const assert = require('node:assert/strict');
const { app } = require('../src/server');

let server;
let baseUrl;

test.before(async () => {
  server = app.listen(0);
  await new Promise((resolve) => server.once('listening', resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});

test.after(async () => {
  if (server) {
    await new Promise((resolve, reject) => {
      server.close((error) => (error ? reject(error) : resolve()));
    });
  }
});

test('login inválido responde siempre con el error contractual 401', async () => {
  const response = await fetch(`${baseUrl}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'correo-invalido', password: 'clave' }),
  });

  assert.equal(response.status, 401);
  assert.deepEqual(await response.json(), { error: 'Correo o contraseña incorrectos' });
});

test('registro valida el correo antes de consultar la base', async () => {
  const response = await fetch(`${baseUrl}/api/auth/registro`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      nombre: 'Usuario',
      email: 'correo inválido',
      password: 'clave123',
      telefono: '+56911111111',
      rol: 'TECNICO',
    }),
  });

  assert.equal(response.status, 400);
  assert.deepEqual(await response.json(), { error: 'Los datos de registro no son válidos' });
});

test('las rutas de monitoreo rechazan solicitudes sin token', async () => {
  for (const ruta of ['/api/cuarteles', '/api/sistemas']) {
    const response = await fetch(`${baseUrl}${ruta}`);
    assert.equal(response.status, 401);
    assert.deepEqual(await response.json(), { error: 'Sesión no iniciada' });
  }
});
