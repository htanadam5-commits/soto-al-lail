import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { build } from 'esbuild';

await mkdir('www', { recursive: true });

const source = await readFile('index.html', 'utf8');
const remoteScripts = [
  '<script src="https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js"></script>',
  '<script src="https://www.gstatic.com/firebasejs/10.12.2/firebase-app-compat.js"></script>',
  '<script src="https://www.gstatic.com/firebasejs/10.12.2/firebase-auth-compat.js"></script>',
  '<script src="https://www.gstatic.com/firebasejs/10.12.2/firebase-database-compat.js"></script>',
];

if (remoteScripts.some((tag) => !source.includes(tag))) {
  throw new Error('The game source is missing an expected Three.js or Firebase script.');
}

let html = source.replace(remoteScripts[0], '<script src="./vendor.js"></script>');
for (const tag of remoteScripts.slice(1)) {
  html = html.replace(tag, '');
}

await build({
  entryPoints: ['scripts/vendor.js'],
  outfile: 'www/vendor.js',
  bundle: true,
  minify: true,
  platform: 'browser',
  target: 'es2020',
  format: 'iife',
  legalComments: 'none',
});
await writeFile('www/index.html', html);
