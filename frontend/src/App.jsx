import useLiveMatch from './useLiveMatch'

const total = list => list.reduce((sum, b) => sum + b.runs + b.extraRuns, 0)

function label(b) {
  if (b.wicket) return 'W'
  if (b.extraType === 'wide') return 'Wd'
  if (b.extraType === 'noball') return 'Nb'
  return b.runs
}

export default function App() {
  const { balls, status } = useLiveMatch()
  const current = balls.at(-1)
  const match = current ? balls.filter(b => b.cycle === current.cycle) : []
  const innings = match.filter(b => b.innings === current?.innings)
  const runs = total(innings)
  const wickets = innings.filter(b => b.wicket).length
  const legal = innings.filter(b => !b.extraType).length

  return (
    <main>
      <header className="score">
        <h1>Krikbuzz Live</h1>
        <p role="status" className="status">
          {status === 'live' && '● Live'}
          {status === 'loading' && 'Loading match…'}
          {status === 'reconnecting' && 'Reconnecting…'}
          {status === 'error' && 'Cannot reach the server. Retrying…'}
        </p>
        {current && (
          <div aria-live="polite">
            <p className="runs">{runs}/{wickets}</p>
            <p>
              Innings {current.innings} · {Math.floor(legal / 6)}.{legal % 6} overs ·
              Run rate {legal ? (runs * 6 / legal).toFixed(2) : '0.00'}
            </p>
            {current.innings === 2 && <p>Target {total(match.filter(b => b.innings === 1)) + 1}</p>}
          </div>
        )}
      </header>

      <section aria-label="Ball by ball">
        {!current && status === 'live' && <p>Waiting for the first ball…</p>}
        <ul>
          {balls.slice(-30).reverse().map(b => (
            <li key={b.seq}>
              <span className={b.wicket ? 'badge out' : 'badge'}>{label(b)}</span>
              <div>
                <strong>{b.over - 1}.{b.ball}</strong> {b.batter}
                <p>{b.commentary}</p>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </main>
  )
}