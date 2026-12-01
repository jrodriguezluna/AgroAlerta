const test = require('node:test');
const assert = require('node:assert/strict');
const {
  NIVEL_MAXIMO,
  NIVEL_MINIMO,
  siguienteNivelEstanque,
  valorSensorSimulado,
} = require('../src/services/simulacionDemo');

test('el nivel del estanque rebota entre los límites en pasos de cinco', () => {
  assert.deepEqual(siguienteNivelEstanque(85, 1), { valor: NIVEL_MAXIMO, direccion: -1 });
  assert.deepEqual(siguienteNivelEstanque(NIVEL_MAXIMO, -1), { valor: 85, direccion: -1 });
  assert.deepEqual(siguienteNivelEstanque(35, -1), { valor: NIVEL_MINIMO, direccion: 1 });
  assert.deepEqual(siguienteNivelEstanque(NIVEL_MINIMO, 1), { valor: 35, direccion: 1 });
});

test('las lecturas simuladas varían sin cruzar un umbral cercano', () => {
  const sensor = {
    id: 1,
    tipo: 'HUMEDAD_SUELO',
    valor: '36',
    umbral_min: '35',
    umbral_max: null,
  };
  const primera = valorSensorSimulado(sensor, 0);
  const siguiente = valorSensorSimulado(sensor, 30_000);

  assert.notEqual(primera, siguiente);
  assert.ok(primera >= 35 && siguiente >= 35);
});
