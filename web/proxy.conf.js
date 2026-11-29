// Dev proxy: API_TARGET overrides the backend address (default http://localhost:8080).
const target = process.env.API_TARGET || 'http://localhost:8080';
module.exports = {
  '/api': { target, secure: false },
  '/dev-files': { target, secure: false },
  '/ws': { target, secure: false, ws: true },
};
