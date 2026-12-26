import { useEffect, useState } from 'react'

function savedBalls() {
  try { return JSON.parse(localStorage.getItem('balls')) ?? [] } catch { return [] }
}
export default function useLiveMatch() {
  const [balls, setBalls] = useState(savedBalls)

  useEffect(() => {
    try { localStorage.setItem('balls', JSON.stringify(balls)) } catch { /* storage full */ }
  }, [balls])
  const [chats, setChats] = useState([])
  const [status, setStatus] = useState('loading')

  useEffect(() => {
    let socket, timer
    let lastSeq = 0
    let stopped = false

    async function start() {
      try {
        const response = await fetch('/api/matches')
        if (!response.ok) throw new Error()
        const [match] = await response.json()
        if (stopped) return
        setBalls([])
        lastSeq = Math.max(0, match.lastSeq - 80)
        connect()
      } catch {
        if (stopped) return
        setStatus('error')
        timer = setTimeout(start, 3000)
      }
    }

    function connect() {
      const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
      socket = new WebSocket(`${protocol}://${location.host}/ws?matchId=demo&since=${lastSeq}`)
      socket.onopen = () => setStatus('live')
      socket.onmessage = event => {
        const data = JSON.parse(event.data)
        if (data.type === 'chat') {
          setChats(previous => [...previous.slice(-49), data])
          return
        }
        if (data.type !== 'ball' || data.seq <= lastSeq) return
        lastSeq = data.seq
        setBalls(previous => [...previous.slice(-99), data])
      }
      socket.onclose = () => {
        if (stopped) return
        setStatus('reconnecting')
        timer = setTimeout(connect, 2000)
      }
    }

    start()
    return () => {
      stopped = true
      clearTimeout(timer)
      socket?.close()
    }
  }, [])

  return { balls, chats, status }
}