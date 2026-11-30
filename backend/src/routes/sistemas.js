const express = require('express');
const { verificarToken } = require('../auth');
const { obtenerSistemas } = require('../services/monitoreo');

const router = express.Router();

router.get('/', verificarToken, async (req, res, next) => {
  try {
    const sistemas = await obtenerSistemas();
    return res.status(200).json(sistemas);
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
