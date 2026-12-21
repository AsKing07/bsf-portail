// Sert le client témoin sur http://localhost:4201 (même page pour / et /callback). Tests seulement.
import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';

const page = await readFile(new URL('./client-temoin/index.html', import.meta.url));
createServer((_request, response) => {
  response.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  response.end(page);
}).listen(4201, 'localhost', () => console.log('Client témoin : http://localhost:4201'));
