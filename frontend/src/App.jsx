import { useState } from 'react'
import useLiveMatch from './useLiveMatch'
import Login from './Login'
import Predict from './Predict'
import Chat from './Chat'
import Ask from './Ask'

const total = list => list.reduce((sum, b) => sum + b.runs + b.extraRuns, 0)

function label(b) {
  if (b.wicket) return 'W'
  if (b.extraType === 'wide') return 'Wd'
  if (b.extraType === 'noball') return 'Nb'
  return b.runs
}

function savedSession() {
  try { return JSON.parse(localStorage.getItem('session')) } catch { return null }
}

export default function App() {
  const { balls, chats, status } = useLiveMatch()
  const [tab, setTab] = useState('Feed')
  const [session, setSession] = useState(savedSession)
  const current = balls.at(-1)
  const match = current ? balls.filter(b => b.cycle === current.cycle) : []
  const innings = match.filter(b => b.innings === current?.innings)
  const runs = total(innings)
  const wickets = innings.filter(b => b.wicket).length
  const legal = innings.filter(b => !b.extraType).length

  function save(value) {
    setSession(value)
    try { localStorage.setItem('session', JSON.stringify(value)) } catch { /* private mode */ }
  }

  return (
    <main>
      <header className="score">
        <h1>Krikbuzz Live</h1>
        <p role="status" className="status">
          {status === 'live' && '● Live'}
          {status === 'loading' && 'Loading match…'}
          {status === 'reconnecting' && 'Reconnecting…'}
          {status === 'error' && 'Offline. Showing the last saved score.'}
        </p>
        {current && (
          <div>
            <p className="runs">{runs}/{wickets}</p>
            <p>
              Innings {current.innings} · {Math.floor(legal / 6)}.{legal % 6} overs ·
              Run rate {legal ? (runs * 6 / legal).toFixed(2) : '0.00'}
            </p>
            {current.innings === 2 && <p>Target {total(match.filter(b => b.innings === 1)) + 1}</p>}
          </div>
        )}
      </header>

      <nav>
        {['Feed', 'Predict', 'Chat', 'Ask'].map(t => (
          <button key={t} aria-pressed={tab === t} onClick={() => setTab(t)}>{t}</button>
        ))}
        {session && <button onClick={() => save(null)}>Log out</button>}
      </nav>

      {tab === 'Feed' && (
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
      )}

      {tab === 'Predict' && (session
        ? <Predict session={session} current={current} onExpire={() => save(null)} />
        : <Login onLogin={save} />)}
              {tab === 'Chat' && <Chat session={session} live={chats} status={status}
                onLogin={save} onExpire={() => save(null)} />}

              {tab === 'Ask' && (session
                ? <Ask session={session} onExpire={() => save(null)} />
                : <Login onLogin={save} />)}
    </main>
  )
}