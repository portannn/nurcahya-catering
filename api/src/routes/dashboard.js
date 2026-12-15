// routes/dashboard.js
// Route dashboard (endpoint 24), dipasang di app.js pada prefix /api/dashboard. Khusus admin.
const express = require('express');
const dashboardController = require('../controllers/dashboardController');
const { verifyToken, requireRole } = require('../middleware/auth');

const router = express.Router();

router.get('/', verifyToken, requireRole('admin'), dashboardController.getSummary); // 24

module.exports = router;
