// routes/schedule.js
// Route jadwal acara (endpoint 23), dipasang di app.js pada prefix /api/schedule. Khusus admin.
const express = require('express');
const { query } = require('express-validator');
const scheduleController = require('../controllers/scheduleController');
const { verifyToken, requireRole } = require('../middleware/auth');
const validate = require('../middleware/validate');

const router = express.Router();

const monthRule = query('month')
  .optional()
  .isString().withMessage('Format bulan harus YYYY-MM, mis. 2026-12')
  .bail() // ?month=a&month=b menghasilkan array, tolak di sini
  .matches(/^\d{4}-(0[1-9]|1[0-2])$/).withMessage('Format bulan harus YYYY-MM, mis. 2026-12');

router.get('/', verifyToken, requireRole('admin'), monthRule, validate, scheduleController.getSchedule); // 23

module.exports = router;
