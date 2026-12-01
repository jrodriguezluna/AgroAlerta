const { pool } = require('./db');

async function aplicarIndiceTelefonoUnico() {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const duplicados = await client.query(
      `SELECT COUNT(*) AS cantidad
       FROM (
         SELECT regexp_replace(telefono, '^[+]', '') AS telefono_normalizado
         FROM usuarios
         GROUP BY telefono_normalizado
         HAVING COUNT(*) > 1
       ) existentes`,
    );
    if (Number(duplicados.rows[0].cantidad) > 0) {
      throw new Error(
        'Hay teléfonos duplicados en usuarios; resuélvalos antes de activar la restricción de unicidad.',
      );
    }

    await client.query(
      `CREATE UNIQUE INDEX IF NOT EXISTS idx_usuarios_telefono_normalizado
       ON usuarios ((regexp_replace(telefono, '^[+]', '')))`,
    );
    await client.query('COMMIT');
  } catch (error) {
    await client.query('ROLLBACK');
    throw error;
  } finally {
    client.release();
  }
}

module.exports = { aplicarIndiceTelefonoUnico };
