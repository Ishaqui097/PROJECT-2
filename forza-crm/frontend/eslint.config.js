const { defineConfig, globalIgnores } = require('eslint/config');
const nextVitals = require('eslint-config-next/core-web-vitals');
module.exports = defineConfig([...nextVitals, globalIgnores(['.next/**','.next-playwright/**','out/**','build/**','next-env.d.ts'])]);
