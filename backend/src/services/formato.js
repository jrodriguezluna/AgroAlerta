const FORMATO_NUMERO = new Intl.NumberFormat('es-CL', {
  maximumFractionDigits: 1,
  useGrouping: false,
});

function aNumero(valor) {
  if (valor === null || valor === undefined || valor === '') {
    return null;
  }
  const numero = Number(valor);
  return Number.isFinite(numero) ? numero : null;
}

function formatearValor(valor) {
  const numero = aNumero(valor);
  return numero === null ? '—' : FORMATO_NUMERO.format(numero);
}

function formatearUmbral(umbralMin, umbralMax, unidad) {
  const minimo = aNumero(umbralMin);
  const maximo = aNumero(umbralMax);
  const sufijo = unidad ? ` ${unidad}` : '';

  if (minimo !== null && maximo !== null) {
    return `${formatearValor(minimo)}–${formatearValor(maximo)}${sufijo}`;
  }
  if (minimo !== null) {
    return `mín. ${formatearValor(minimo)}${sufijo}`;
  }
  if (maximo !== null) {
    return `máx. ${formatearValor(maximo)}${sufijo}`;
  }
  return '—';
}

function formatearResumenSensor(sensor) {
  const etiquetas = {
    HUMEDAD_SUELO: 'Humedad',
    TEMPERATURA: 'Temperatura',
    HUMEDAD_RELATIVA: 'Humedad relativa',
    RADIACION_SOLAR: 'Radiación solar',
    CAUDAL: 'Caudal',
  };
  const etiqueta = etiquetas[sensor.tipo] || sensor.nombre;
  const umbral = formatearUmbral(sensor.umbral_min, sensor.umbral_max, sensor.unidad);
  return `${etiqueta} ${formatearValor(sensor.valor)}${sensor.unidad ? ` ${sensor.unidad}` : ''} · ${umbral}`;
}

module.exports = { aNumero, formatearValor, formatearUmbral, formatearResumenSensor };
