const fs = require('node:fs');
const { render } = require('./work/connect.cjs');
process.chdir(__dirname);
fs.mkdirSync('outputs', { recursive: true });
fs.writeFileSync('outputs/Trident.html', render(null));
require('./work/verify.cjs');

require('./work/editions.cjs');

require('./work/icon.cjs');
