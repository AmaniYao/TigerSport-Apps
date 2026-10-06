const express = require('express');
const cors = require('cors');
const path = require('path');
const { openApiSpec, renderSwaggerHtml } = require('./swagger');
const publicRoutes = require('./routes/public');
const adminRoutes = require('./routes/admin');
const { startExpirationWorker } = require('./services/expiration');

const app = express();
const PORT = process.env.APP_PORT || 3000;

// Enable CORS for all client and admin apps
app.use(cors({
  origin: '*',
  methods: ['GET', 'POST', 'PUT', 'DELETE', 'OPTIONS'],
  allowedHeaders: ['Content-Type', 'Authorization', 'X-Requested-With']
}));

app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true, limit: '10mb' }));

// Static file serving for uploaded payment proofs
const UPLOADS_DIR = path.join(__dirname, '..', 'uploads');
app.use('/uploads', express.static(UPLOADS_DIR));

// OpenAPI 3.0 JSON specification
app.get('/api/openapi.json', (req, res) => {
  res.setHeader('Content-Type', 'application/json');
  res.json(openApiSpec);
});

// Interactive Swagger UI documentation
const swaggerHandler = (req, res) => {
  res.setHeader('Content-Type', 'text/html');
  res.send(renderSwaggerHtml('/api/openapi.json'));
};

app.get('/', swaggerHandler);
app.get('/docs', swaggerHandler);
app.get('/api/docs', swaggerHandler);

// Health check endpoint
app.get('/health', (req, res) => {
  res.json({
    status: 'healthy',
    system: 'Tiger Sports Padel Booking Backend',
    timestamp: new Date().toISOString(),
    uptimeSeconds: Math.floor(process.uptime()),
    features: ['24/7 Hours', '17:00 Split Pricing', 'Memberships', 'Packages', 'Anti-Double-Booking', 'Auto-Expiration']
  });
});

app.get('/api/health', (req, res) => {
  res.json({
    status: 'healthy',
    system: 'Tiger Sports Padel Booking Backend',
    timestamp: new Date().toISOString()
  });
});

// API Routes
app.use('/api', publicRoutes);
app.use('/api/admin', adminRoutes);

// Error Handling Middleware
app.use((err, req, res, next) => {
  console.error('[API Error]', err);
  res.status(err.status || 500).json({
    success: false,
    error: err.message || 'Internal server error'
  });
});

// Start Server and Expiration Worker
const server = app.listen(PORT, '0.0.0.0', () => {
  console.log(`================================================================`);
  console.log(`🎾 TIGER SPORTS PADEL BACKEND SERVER`);
  console.log(`🚀 Running on http://0.0.0.0:${PORT}`);
  console.log(`📖 API Documentation available at:`);
  console.log(`   - http://localhost:${PORT}/docs`);
  console.log(`   - http://localhost:${PORT}/api/docs`);
  console.log(`   - http://localhost:${PORT}/api/openapi.json`);
  console.log(`================================================================`);

  // Start background auto-expiration worker (runs every 60s)
  startExpirationWorker(60000);
});

module.exports = { app, server };
