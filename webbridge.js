// ws-bridge.js  (run with: node ws-bridge.js, or require() it from app.js)
import { WebSocketServer } from 'ws';
import net from 'net';

const WS_PORT = 8190;
const TCP_HOST = '127.0.0.1', TCP_PORT = 8180;

new WebSocketServer({ port: WS_PORT }).on('connection', ws => {
  const sock = net.connect(TCP_PORT, TCP_HOST);
  sock.setEncoding('utf8');                       // keeps multi-byte chars intact across chunks
  sock.on('data', d => ws.readyState === ws.OPEN && ws.send(d));   // text frame
  sock.on('close', () => ws.close());
  sock.on('error', () => ws.close());
  ws.on('message', m => sock.write(m.toString())); // WsBridge already sends the trailing \n
  ws.on('close', () => sock.destroy());
});
console.log(`ws://localhost:${WS_PORT} -> tcp://${TCP_HOST}:${TCP_PORT}`);
