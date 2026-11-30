CREATE TABLE IF NOT EXISTS usuarios (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    telefono VARCHAR(16) NOT NULL
        CHECK (telefono ~ '^\+?[0-9]{8,15}$'),
    rol VARCHAR(20) NOT NULL
        CHECK (rol IN ('TECNICO', 'SUPERVISOR', 'GERENTE')),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS predio (
    id INTEGER PRIMARY KEY DEFAULT 1
        CHECK (id = 1),
    nombre VARCHAR(160) NOT NULL,
    estanque_pct NUMERIC(5, 2) NOT NULL
        CHECK (estanque_pct BETWEEN 0 AND 100),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cuarteles (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    estacion VARCHAR(120) NOT NULL,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sensores (
    id SERIAL PRIMARY KEY,
    cuartel_id INTEGER NOT NULL REFERENCES cuarteles(id) ON DELETE CASCADE,
    tipo VARCHAR(30) NOT NULL CHECK (
        tipo IN (
            'HUMEDAD_SUELO',
            'TEMPERATURA',
            'HUMEDAD_RELATIVA',
            'RADIACION_SOLAR',
            'CAUDAL'
        )
    ),
    nombre VARCHAR(120) NOT NULL,
    unidad VARCHAR(24) NOT NULL,
    umbral_min NUMERIC(10, 2),
    umbral_max NUMERIC(10, 2),
    valor NUMERIC(10, 2),
    estado_operativo VARCHAR(20) NOT NULL DEFAULT 'OK'
        CHECK (estado_operativo IN ('OK', 'MANTENCION', 'ERROR')),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (
        umbral_min IS NULL
        OR umbral_max IS NULL
        OR umbral_min <= umbral_max
    )
);

ALTER TABLE sensores
    ADD COLUMN IF NOT EXISTS actualizado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE TABLE IF NOT EXISTS lecturas (
    id BIGSERIAL PRIMARY KEY,
    sensor_id INTEGER NOT NULL REFERENCES sensores(id) ON DELETE CASCADE,
    valor NUMERIC(10, 2),
    fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_lecturas_sensor_fecha
    ON lecturas (sensor_id, fecha DESC);

CREATE TABLE IF NOT EXISTS actuadores (
    id SERIAL PRIMARY KEY,
    cuartel_id INTEGER NOT NULL REFERENCES cuarteles(id) ON DELETE CASCADE,
    nombre VARCHAR(120) NOT NULL,
    tipo VARCHAR(30) NOT NULL
        CHECK (tipo IN ('ELECTROVALVULA', 'BOMBA', 'TORRE_ANTIHELO')),
    estado VARCHAR(20) NOT NULL
        CHECK (estado IN ('ENCENDIDO', 'APAGADO', 'FALLA', 'MANTENCION', 'SIN_RESPUESTA')),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS alertas (
    id SERIAL PRIMARY KEY,
    sensor_id INTEGER REFERENCES sensores(id) ON DELETE SET NULL,
    cuartel_id INTEGER REFERENCES cuarteles(id) ON DELETE SET NULL,
    titulo VARCHAR(160) NOT NULL,
    tipo VARCHAR(30) NOT NULL
        CHECK (tipo IN ('HELADA', 'FUGA', 'NIVEL_AGUA', 'HUMEDAD')),
    severidad VARCHAR(20) NOT NULL
        CHECK (severidad IN ('CRITICA', 'ADVERTENCIA', 'INFORMATIVA')),
    estado_gestion VARCHAR(20) NOT NULL DEFAULT 'NUEVA'
        CHECK (estado_gestion IN ('NUEVA', 'REVISADA', 'RESUELTA')),
    ubicacion VARCHAR(180) NOT NULL,
    descripcion TEXT NOT NULL,
    aviso_tecnico TEXT NOT NULL,
    instruccion_tecnico TEXT NOT NULL,
    valor_medido NUMERIC(10, 2),
    umbral NUMERIC(10, 2),
    unidad VARCHAR(24) NOT NULL DEFAULT '',
    accion_titulo VARCHAR(160),
    accion_detalle_supervisor TEXT,
    accion_detalle_tecnico TEXT,
    detectada_en TIMESTAMPTZ NOT NULL,
    notificada_en TIMESTAMPTZ NOT NULL,
    revisada_por VARCHAR(120),
    revisada_en TIMESTAMPTZ,
    resuelta_en TIMESTAMPTZ,
    creada_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
