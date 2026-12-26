import { useState } from 'react'
import { api } from './api'

export default function Ask({ session, onExpire }) {
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setAnswer('')
    try {
      const data = await api('/api/matches/demo/ask', { token: session.token, body: { question } })
      setAnswer(data.answer)
    } catch (e) {
      if (e.status === 401) onExpire()
      else setAnswer('Could not get an answer. Try again.')
    }
    setBusy(false)
  }

  return (
    <form onSubmit={submit}>
      <label>Ask the match
        <input value={question} onChange={e => setQuestion(e.target.value)} maxLength="200"
          placeholder="Who is the top scorer?" required />
      </label>
      <button disabled={busy}>{busy ? 'Thinking…' : 'Ask'}</button>
      <p role="status">{answer}</p>
    </form>
  )
}