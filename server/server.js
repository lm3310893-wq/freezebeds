// Freeze-Tweaks-Server: merkt sich 30 Sekunden lang, wer auf welchem Minecraft-Server die Mod nutzt.
// Start: node server.js   (Node 18+, keine Pakete nötig)
const http = require('http');
const PORT = process.env.PORT || 8787;
const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const rooms = new Map(); // room -> Map(uuid -> {cosmetics, seen})
let entries = 0;

setInterval(() => {
  const limit = Date.now() - 30000;
  entries = 0;
  for (const [room, users] of rooms) {
    for (const [id, u] of users) if (u.seen < limit) users.delete(id);
    if (!users.size) rooms.delete(room);
    entries += users.size;
  }
}, 5000).unref();

const server = http.createServer((req, res) => {
  if (req.method !== 'POST' || req.url !== '/sync') { res.writeHead(404).end(); return; }
  let body = '';
  req.on('data', d => { body += d; if (body.length > 2048) req.destroy(); });
  req.on('end', () => {
    try {
      const { room, uuid, cosmetics } = JSON.parse(body);
      if (!/^[0-9a-f]{64}$/.test(room) || !UUID.test(uuid) || !Array.isArray(cosmetics)) throw new Error();
      if (entries >= 10000) { res.writeHead(503).end(); return; }
      if (!rooms.has(room)) rooms.set(room, new Map());
      const users = rooms.get(room);
      if (!users.has(uuid)) entries++;
      users.set(uuid, {
        cosmetics: cosmetics.filter(c => typeof c === 'string' && c.length <= 32).slice(0, 16),
        seen: Date.now(),
      });
      const out = {};
      for (const [id, u] of users) if (id !== uuid) out[id] = u.cosmetics;
      res.writeHead(200, { 'Content-Type': 'application/json' }).end(JSON.stringify(out));
    } catch {
      res.writeHead(400).end();
    }
  });
});
server.listen(PORT, () => console.log('Freeze-Tweaks-Server läuft auf Port ' + PORT));
