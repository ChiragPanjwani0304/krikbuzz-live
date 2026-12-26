import { useEffect, useState } from 'react'
import { api } from './api'

export default function Predict({ session, current, onExpire }) {
  const [message, setMessage] = useState('')
  const [leaders, setLeaders] = useState(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    const load = () => api('/api/matches/demo/leaderboard')
      .then(data => { setLeaders(data); setFailed(false) })
      .catch(() => setFailed(true))
    load()
    const timer = setInterval(load, 5000)
    return () => clearInterval(timer)
  }, [])

  let innings = current?.innings ?? 1
  let over = (current?.over ?? 0) + 1
  if (over > 5) { over = 1; innings = 3 - innings }

  async function predict(bucket) {
    try {
      await api('/api/matches/demo/predictions', { token: session.token, body: { innings, over, bucket } })
      setMessage(`Saved: ${bucket} runs for innings ${innings}, over ${over}`)
    } catch (e) {
      if (e.status === 401) onExpire()
      else setMessage(e.status === 409 ? 'Already predicted, or the over has started.' : 'Could not save. Try again.')
    }
  }

  return (
    <section>
      <h2>Runs in innings {innings}, over {over}?</h2>
      <div className="row">
        {['0-5', '6-10', '11+'].map(b => <button key={b} onClick={() => predict(b)}>{b}</button>)}
      </div>
      <p role="status">{message}</p>
      <h2>Leaderboard</h2>
      {failed && <p role="alert">Could not load the leaderboard.</p>}
      {!leaders && !failed && <p>Loading…</p>}
      {leaders?.length === 0 && <p>No points yet. Make the first prediction!</p>}
      <ol>{leaders?.map(l => <li key={l.userId}>{l.name}: {l.points}</li>)}</ol>
    </section>
  )
}