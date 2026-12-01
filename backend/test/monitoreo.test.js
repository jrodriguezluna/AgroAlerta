const test = require('node:test');
const assert = require('node:assert/strict');
const {
  calcularEstadoAntiheladas,
  calcularEstadoCuartel,
  calcularEstadoRiego,
  calcularEstadoSensor,
  calcularTendencia,
} = require('../src/services/monitoreo');
const { formatearUmbral, formatearValor } = require('../src/services/formato');

function sensor(overrides = {}) {
  return {
    valor: 50,
    estado_operativo: 'OK',
    umbral_min: 35,
    umbral_max: null,
    ...overrides,
  };
}

test('sensor sin valor u operativo da SIN_DATOS', () => {
  assert.equal(calcularEstadoSensor(sensor({ valor: null })), 'SIN_DATOS');
  assert.equal(calcularEstadoSensor(sensor({ estado_operativo: 'MANTENCION' })), 'SIN_DATOS');
  assert.equal(calcularEstadoSensor(sensor({ estado_operativo: 'ERROR' })), 'CRITICO');
  assert.equal(calcularEstadoSensor(sensor({ valor: null, estado_operativo: 'ERROR' })), 'CRITICO');
});

test('clasifica salidas del umbral según el 5 por ciento', () => {
  assert.equal(calcularEstadoSensor(sensor({ valor: 33.25 })), 'PRECAUCION');
  assert.equal(calcularEstadoSensor(sensor({ valor: 33.24 })), 'CRITICO');
  assert.equal(
    calcularEstadoSensor(sensor({ valor: 945, umbral_min: null, umbral_max: 900 })),
    'PRECAUCION',
  );
  assert.equal(
    calcularEstadoSensor(sensor({ valor: 945.1, umbral_min: null, umbral_max: 900 })),
    'CRITICO',
  );
});

test('marca precaución cerca de un límite y normal en el rango', () => {
  assert.equal(calcularEstadoSensor(sensor({ valor: 38 })), 'PRECAUCION');
  assert.equal(calcularEstadoSensor(sensor({ valor: 39 })), 'NORMAL');
});

test('cuartel usa el peor estado con datos o SIN_DATOS si no hay ninguno', () => {
  assert.equal(
    calcularEstadoCuartel([
      sensor({ valor: null }),
      sensor({ valor: 36 }),
      sensor({ valor: 31 }),
    ]),
    'CRITICO',
  );
  assert.equal(calcularEstadoCuartel([sensor({ valor: null })]), 'SIN_DATOS');
  assert.equal(
    calcularEstadoCuartel([sensor({ estado_operativo: 'ERROR' }), sensor({ valor: 50 })]),
    'CRITICO',
  );
});

test('antiheladas distingue funcionamiento completo, parcial, falla y falta de datos', () => {
  assert.equal(calcularEstadoAntiheladas(['ENCENDIDO', 'ENCENDIDO']), 'NORMAL');
  assert.equal(calcularEstadoAntiheladas(['ENCENDIDO', 'APAGADO']), 'PRECAUCION');
  assert.equal(calcularEstadoAntiheladas(['ENCENDIDO', 'FALLA']), 'CRITICO');
  assert.equal(calcularEstadoAntiheladas(['SIN_RESPUESTA']), 'SIN_DATOS');
});

test('riego refleja la salud de sus actuadores y no la de los sensores de cuartel', () => {
  assert.equal(calcularEstadoRiego(['ENCENDIDO', 'APAGADO']), 'NORMAL');
  assert.equal(calcularEstadoRiego(['ENCENDIDO', 'MANTENCION']), 'PRECAUCION');
  assert.equal(calcularEstadoRiego(['APAGADO', 'FALLA']), 'CRITICO');
  assert.equal(calcularEstadoRiego([]), 'SIN_DATOS');
});

test('tendencia compara la primera y última lectura disponibles', () => {
  assert.equal(calcularTendencia([100, 100, 100, 100, 100, 103]), 'ESTABLE');
  assert.equal(calcularTendencia([100, 100, 100, 100, 100, 104]), 'SUBE');
  assert.equal(calcularTendencia([100, 100, 100, 100, 100, 96]), 'BAJA');
  assert.equal(calcularTendencia([null, 100, null]), 'ESTABLE');
});

test('formatea valor decimal y los tres estilos de umbral', () => {
  assert.equal(formatearValor(8.1), '8,1');
  assert.equal(formatearValor(null), '—');
  assert.equal(formatearUmbral(35, null, '%'), 'mín. 35 %');
  assert.equal(formatearUmbral(null, 900, 'W/m²'), 'máx. 900 W/m²');
  assert.equal(formatearUmbral(40, 80, '%'), '40–80 %');
});
