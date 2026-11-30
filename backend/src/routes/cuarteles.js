const express = require('express');
const { verificarToken } = require('../auth');
const { obtenerCuarteles } = require('../services/monitoreo');

const router = express.Router();

router.get('/', verificarToken, async (req, res, next) => {
  try {
    const cuarteles = await obtenerCuarteles(req.usuario.rol);
    return res.status(200).json(cuarteles);
  } catch (error) {
    return next(error);
  }
});

module.exports = router;
