// Test mit zwei Bots auf einem echten Paper-Server. Konsole läuft über die Datei "cmd".
const mineflayer = require('mineflayer')
const fs = require('fs')
const sleep = ms => new Promise(r => setTimeout(r, ms))
const console_ = c => fs.appendFileSync(process.env.CMD, c + '\n')
let failed = 0
const check = (ok, what) => { console.log((ok ? 'OK   ' : 'FAIL ') + what); if (!ok) failed++ }

function join (username) {
  return new Promise((resolve, reject) => {
    const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25565, username, version: '1.21.11' })
    bot.log = []; bot.skins = {}; bot.chat_ = []
    bot._client.on('player_chat', p => bot.chat_.push(JSON.stringify(p, (k, v) => (k === 'signature' || k === 'previousMessages' || typeof v === 'bigint') ? undefined : v)))
    bot.on('messagestr', m => bot.log.push(m))
    bot._client.on('player_info', packet => {
      for (const e of packet.data) if (e.player) bot.skins[e.player.name] = (e.player.properties || []).some(p => p.name === 'textures')
    })
    bot.once('spawn', () => resolve(bot))
    bot.once('error', reject)
    bot.on('kicked', r => console.log('kicked', username, JSON.stringify(r)))
  })
}
const names = bot => Object.keys(bot.players)

async function main () {
  const viewer = await join('Zuschauer')
  let team = await join('Tester')
  console_('op Tester'); await sleep(2000)

  viewer.chat('/nick'); await sleep(2000)
  check(viewer.log.some(m => m.includes('nur das Team')), 'ohne OP kein /nick')

  team.chat('/nick'); await sleep(6000)
  let nick = names(viewer).find(n => n !== 'Zuschauer')
  console.log('Spieler aus Sicht des Zuschauers:', names(viewer))
  check(nick && nick !== 'Tester', '/nick gibt neuen Namen: ' + nick)
  check(viewer.skins[nick] === true, '/nick gibt einen Skin')
  check(!!viewer.teamMap[nick], 'Name über dem Kopf hat ein Rang-Team')

  team.chat('hallo zusammen'); await sleep(2000)
  const line = viewer.chat_.find(m => m.includes('hallo zusammen')) || ''
  console.log('PAKET', line)
  check(line.includes(nick) && !line.includes('Tester'), 'Chat zeigt Nick')

  let title = ''
  team.once('windowOpen', w => { title = JSON.stringify(w.title) })
  team.chat('/nick menu'); await sleep(2000)
  check(title.includes('Freeze Nick'), 'Menü geht auf')
  for (const slot of [21, 30, 49]) {
    try { await team.clickWindow(slot, 0, 0) } catch (e) { console.log('Klick', slot, e.message) }
    await sleep(1500)
  }
  await sleep(2000)
  const second = names(viewer).find(n => n !== 'Zuschauer')
  check(second && second !== nick && second !== 'Tester', 'Menü: Zufalls-Name + Aktivieren: ' + second)
  check(team.log.some(m => m.includes('FREEZE+ ' + second)), 'Menü: Rang Freeze+ ausgewählt')

  team.quit(); await sleep(6000)
  team = await join('Tester'); await sleep(4000)
  check(names(viewer).includes(second) && !names(viewer).includes('Tester'), 'Nick bleibt nach dem Neu-Joinen')

  team.chat('/unnick'); await sleep(4000)
  console.log('Nach /unnick:', names(viewer))
  check(names(viewer).includes('Tester') && !names(viewer).includes(second), '/unnick stellt den Namen wieder her')
  team.chat('wieder da'); await sleep(2000)
  check((viewer.log.find(m => m.includes('wieder da')) || '').includes('Tester'), 'Chat zeigt wieder echten Namen')

  viewer.quit(); team.quit(); console_('stop')
  await sleep(1000); process.exit(failed ? 1 : 0)
}
setTimeout(() => { console.log('FAIL Zeitüberschreitung'); console_('stop'); process.exit(1) }, 150000)
main().catch(e => { console.log('FAIL', e); console_('stop'); process.exit(1) })
