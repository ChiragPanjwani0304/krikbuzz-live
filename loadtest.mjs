const host = 'krikbuzz-live-bc0q.onrender.com'
const [match] = await (await fetch(`https://${host}/api/matches`)).json()
const seen = new Map()
let open = 0, allOpenAt = Infinity, orderErrors = 0

for (let i = 0; i < 50; i++) {
  const ws = new WebSocket(`wss://${host}/ws?matchId=demo&since=${match.lastSeq}`)
  let previous = match.lastSeq
  ws.onopen = () => { if (++open === 50) allOpenAt = Date.now() }
  ws.onmessage = event => {
    const { seq } = JSON.parse(event.data)
    if (seq !== previous + 1) orderErrors++
    previous = seq
    const now = Date.now()
    const entry = seen.get(seq) ?? { first: now, last: now, count: 0 }
    entry.last = now
    entry.count++
    seen.set(seq, entry)
  }
}

setTimeout(() => {
  const balls = [...seen.values()].filter(b => b.first > allOpenAt).slice(0, -1)
  console.log('connected:', open)
  console.log('balls checked:', balls.length)
  console.log('reached all 50:', balls.filter(b => b.count === 50).length)
  console.log('worst gap (ms):', Math.max(...balls.map(b => b.last - b.first)))
  console.log('order errors:', orderErrors)
  process.exit()
}, 30000)