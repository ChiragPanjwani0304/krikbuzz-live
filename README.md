# Krikbuzz Live

A real-time cricket match centre with AI commentary and grounded Q&A.

Live: https://krikbuzz-live-bc0q.onrender.com

## Test logins
| Role | Email | Password |
|---|---|---|
| Fan | fan@test.com | fan12345 |
| Admin | admin@krikbuzz.com | YOUR-DEMO-ADMIN-PASSWORD |

## Stack
Java 21, Spring Boot, PostgreSQL (Aiven), native WebSockets, React (Vite), Groq, Docker on Render.

## Setup
1. Install Java 21, Node 22 or newer, and have a PostgreSQL database.
2. Set the variables listed in `.env.example` in your terminal.
3. Run `cd frontend`, `npm install`, `npm run build`.
4. Copy `frontend/dist` into `src/main/resources/static`, or use the Dockerfile.
5. Run `./mvnw spring-boot:run` from the root and open http://localhost:8080

Tables are created on startup from `schema.sql`.

## Tests
- Unit test: `./mvnw test -Dtest=PredictionServiceTest`
- Load test (50 WebSocket clients on the live link): `node loadtest.mjs`

## Feature status
| Feature | Status |
|---|---|
| Auth and server-side roles | Done |
| Live feed, scoreboard, replay | Done |
| WebSocket fan-out and reconnect | Done |
| Predictions and leaderboard | Done |
| Chat, rate limit, moderation | Done |
| AI commentary and Ask the match | Done, with limits below |
| Offline scorecard (PWA) | Done |
| Redis scaling, innings summary, push, voice | Not built |

## Known limits
- Every ball has a commentary line at once. It is a template until an AI line for that event is cached, which is used when the event repeats.
- Free AI quota is small. If the AI is unavailable, commentary uses templates, chat uses a word list and Ask understands only a few phrasings.
- Old balls are deleted to fit the free database, keeping at least the latest 5,000.
- A prediction for an over that is never bowled stays unscored.

## AI usage log
| Tool | Used for                                                                                                        |
|---|-----------------------------------------------------------------------------------------------------------------|
| Claude (chat) | Planning architecture, Code Logic & code for frontend + logic for backend , debugging deployment, drafting docs |
| Groq `openai/gpt-oss-20b` | In the app: commentary, question classification, moderation                                                     |

I set up the services, planned endpoints and architected the flow, ran, reviewed planned architecture against code and deployed the code, and tested each feature on the live link.