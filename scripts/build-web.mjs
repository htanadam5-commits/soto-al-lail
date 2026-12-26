import { mkdir, readFile, writeFile } from 'node:fs/promises';

await mkdir('www', { recursive: true });

const source = await readFile('index.html');
const html = source.toString('utf8');
const requiredMarkers = ['Zanryuto', 'زانريوتو', 'firebaseConfig', 'signInAnonymously'];

if (requiredMarkers.some((marker) => !html.includes(marker))) {
  throw new Error('index.html must contain the Zanryuto update and Firebase online support.');
}

await writeFile('www/index.html', source);
