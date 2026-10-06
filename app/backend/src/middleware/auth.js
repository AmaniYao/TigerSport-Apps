const jwt = require('jsonwebtoken');

const JWT_SECRET = process.env.JWT_SECRET || 'tiger_sport_padel_super_secure_jwt_secret_2026';

function generateToken(payload, expiresIn = '30d') {
  return jwt.sign(payload, JWT_SECRET, { expiresIn });
}

function verifyToken(token) {
  try {
    return jwt.verify(token, JWT_SECRET);
  } catch (err) {
    return null;
  }
}

function authenticateToken(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1];

  if (!token) {
    return res.status(401).json({ success: false, error: 'Access token required.' });
  }

  const decoded = verifyToken(token);
  if (!decoded) {
    return res.status(403).json({ success: false, error: 'Invalid or expired token.' });
  }

  req.user = decoded;
  next();
}

function requireStaff(req, res, next) {
  authenticateToken(req, res, () => {
    if (req.user && (req.user.role === 'STAFF' || req.user.role === 'OWNER')) {
      return next();
    }
    return res.status(403).json({ success: false, error: 'Staff access required.' });
  });
}

function optionalAuth(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1];
  if (token) {
    const decoded = verifyToken(token);
    if (decoded) {
      req.user = decoded;
    }
  }
  next();
}

module.exports = {
  JWT_SECRET,
  generateToken,
  verifyToken,
  authenticateToken,
  requireStaff,
  optionalAuth
};
