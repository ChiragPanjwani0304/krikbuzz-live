import { useEffect, useState } from 'react'
import { api } from './api'
import Login from './Login'

const errors = { 422: 'Message blocked by moderation.', 429: 'Slow down: 5 messages per 10 seconds.' }

export default function Chat({ session, live, status, onLogin, onExpire }) {
  const [history, setHistory] = useState(null)
  const [text, setText] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    api('/api/matches/demo/chat').then(setHistory).catch(() => setError('Could not load the chat.'))
  }, [status])

  const all = [...new Map([...(history ?? []), ...live].map(m => [m.id, m])).values()]
    .sort((a, b) => a.id - b.id)

  async function send(event) {
    event.preventDefault()
    setError('')
    try {
      await api('/api/matches/demo/chat', { token: session.token, body: { text } })
      setText('')
    } catch (e) {
      if (e.status === 401) onExpire()
      else setError(errors[e.status] ?? 'Could not send. Try again.')
    }
  }

  return (
    <>
      <section aria-label="Fan chat">
        {!history && !error && <p>Loading…</p>}
        {history && all.length === 0 && <p>No messages yet. Say hello!</p>}
        <ul aria-live="polite">
          {all.slice(-30).map(m => <li key={m.id}><strong>{m.name}:</strong> {m.text}</li>)}
        </ul>
        {error && <p role="alert">{error}</p>}
      </section>
      {session ? (
        <form onSubmit={send}>
          <label>Message <input value={text} onChange={e => setText(e.target.value)} maxLength="300" required /></label>
          <button>Send</button>
        </form>
      ) : <Login onLogin={onLogin} />}
    </>
  )
}