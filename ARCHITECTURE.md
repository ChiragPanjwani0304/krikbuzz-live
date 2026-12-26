# Architecture

```mermaid
flowchart LR
    Web[React PWA] -->|REST with JWT| API[Spring Boot API]
    Web <-->|WebSocket| Hub[BallHub]
    Sim[Simulator, one ball per 2.5 s] --> DB[(PostgreSQL)]
    Sim --> Hub
    Sim --> Com[Commentary worker]
    API --> DB
    API --> LLM[Groq]
    Com --> LLM
```

## Data model
- `users`: email (unique), BCrypt password hash, role
- `matches`: id, title, status
- `balls`: key (match_id, seq), cycle, innings, over, ball, players, runs, extras, wicket, commentary
- `predictions`: unique (match, user, cycle, innings, over), bucket, points
- `chat_messages`: match, user, message, time

`seq` keeps increasing while the demo loops. `cycle` separates one loop from the next.

## Reconnect
The client sends its last `seq`. The hub sends newer balls from a 600-ball memory buffer, or from the database if the gap is older. Replay and registration happen under one lock, and each client tracks the last `seq` sent, so there are no gaps or duplicates.

## No invented stats
The AI only classifies a question into a fixed set of types. SQL computes every number and Java builds the sentence. Anything else is refused. AI commentary containing digits is rejected.(Used free model of AI API, so keeping that in mind)

## Trade-offs
- One instance: simple, but the rate limit, buffer and prediction lock live in memory.
- Each WebSocket client has its own send queue, so a slow phone does not delay others.
- Moderation allows a message if the AI is down and the word list does not match.
- The login token is kept in localStorage, which is simple but exposed to script injection.

## At 100,000 fans
The single small server breaks first: open connections, memory and CPU for sending each ball. A reconnect storm would also load the database. The fix is several WebSocket servers behind a load balancer, one simulator publishing balls through Redis pub/sub, recent balls cached in Redis, shared rate limits, and a larger database with read replicas.

## Testing so far
50 clients on the live link received every ball in order, at most 79 ms apart in one run.