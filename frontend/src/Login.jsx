import { useState } from 'react'
import { api } from './api'

const messages = { 400: 'Check your details (password needs 6+ characters).', 401: 'Wrong email or password.', 409: 'Email already registered.' }

export default function Login({ onLogin }) {
  const [signup, setSignup] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    const body = Object.fromEntries(new FormData(event.target))
    setBusy(true)
    setError('')
    try {
      onLogin(await api(`/api/auth/${signup ? 'signup' : 'login'}`, { body }))
    } catch (e) {
      setError(messages[e.status] ?? 'Something went wrong. Try again.')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit}>
      <h2>{signup ? 'Sign up' : 'Log in'}</h2>
      {signup && <label>Name <input name="name" required /></label>}
      <label>Email <input name="email" type="email" required /></label>
      <label>Password <input name="password" type="password" minLength="6" required /></label>
      {error && <p role="alert">{error}</p>}
      <button disabled={busy}>{busy ? 'Please wait…' : signup ? 'Sign up' : 'Log in'}</button>
      <button type="button" onClick={() => setSignup(!signup)}>
        {signup ? 'I have an account' : 'Create an account'}
      </button>
    </form>
  )
}