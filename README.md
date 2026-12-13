# Monkey CodeLingo — Public Sample

This repository contains two servers that work together to generate and play "monkey"
map-walking fill-in-the-blank questions:

```
Browser / AR headset
        │
        ▼
frontendserver/  (Python + FastAPI, :3006)   ← web UI + API wrapper ("white glove")
  • serves the web / AR game pages and static assets
  • creates and stores session IDs
  • verifies the player's path locally (pathcheck.py)
  • proxies question generation to the backend
        │
        │  GET /api/generateQuestion/language/monkey
        ▼
src/  (Java + Spring Boot, :3005)            ← the real underlying implementation
  • builds the prompt and calls the AI model
  • reads learning material from local files
  • generates and caches the actual questions
```

- **`src/` is the actual, underlying implementation** — the Spring Boot backend that
  really generates the questions. It exposes **only a REST API** (no login, no security
  layer, no web UI).
- **`frontendserver/` is a reference server that provides the web interaction and wraps
  the monkey API.** It plays the role of a **"white glove"**: it sits between the browser
  and the backend, handles sessions/answer checking/UI, and forwards question requests to
  the backend. It is not part of the backend build.

## Tech stack

Backend (`src/`):
- Java 17, Spring Boot 3.5, Spring Web (REST)
- [PuppyChatter](https://github.com/) AI client (Opper / OpenAI-compatible)
- Gson / Jackson
- Learning material is read from **local files**; generated questions are cached locally.
  There is **no JPA/SQL database and no MongoDB**.

Frontend (`frontendserver/`):
- Python 3.13, FastAPI, uvicorn, httpx, Jinja2, python-dotenv
- Static/AR game pages plus a thin wrapper over the backend API

## Project layout

```
src/main/java/rocks/imsofa/ai/CodeLingo/        # the real backend
├── CodeLingoApplication.java                   # entry point, loads env config
├── ApiExceptionHandler.java                    # JSON error responses for /api/**
├── apis/QuestionAPIController.java             # the REST endpoint
├── generators/                                 # question generation & caching
│   ├── monkey/MonkeyQuestionGenerator.java
│   └── async/...
├── services/
│   ├── QuestionService.java
│   ├── QuestionVerificationService.java        # AI-based answer verification
│   └── LocalMaterialDataService.java           # reads learning material from local files
├── entities/                                   # request/response models
└── utils/ThreadPool.java

frontendserver/MonkeyCodeLingo/                 # reference web/AR frontend ("white glove")
├── main.py                                     # FastAPI app + backend proxy
├── pathcheck.py                                # local answer verification
├── static/                                     # web pages / AR assets
└── templates/game.html
```

## Prerequisites

- JDK 17+ (backend)
- Python 3.13 and [uv](https://docs.astral.sh/uv/) (frontend)
- Network access for Maven/npm-style dependencies
- An **Opper API key** to actually generate questions

## Keys / configuration you must set

### Backend (`src/`) — environment variables

| Variable | Required | Description |
| --- | --- | --- |
| `OPPER_KEY` | **Yes (for generation)** | AI API key used by PuppyChatter for both question generation and answer verification. |
| `MATERIAL_DIR` | No | Directory containing learning material. Defaults to `.learning_material`. |
| `SERVER_PORT` | No | Backend port. Defaults to `3005`. |
| `OPENROUTER_KEY` | No | Legacy/optional; read into config but not used by the current path. |
| `OPENCODE_GO_KEY` | No | Legacy/optional; read into config but not used by the current path. |
| `GOOGLE_CLIENT_ID` | No | Legacy/optional; read into config but not used. |

```bash
export OPPER_KEY="your-opper-key"
export MATERIAL_DIR=".learning_material"   # optional
# optional: export SERVER_PORT=3005
```

### Frontend (`frontendserver/`) — `.env`

| Variable | Required | Description |
| --- | --- | --- |
| `CODELINGO_SECRET` | No | Fallback `apiKey` sent to the backend when a request does not provide one. The committed default is a **fake** value (`thisisafakekey`). The backend currently **ignores** `apiKey`, so a fake value is fine. |

The backend URL is currently hardcoded in `frontendserver/MonkeyCodeLingo/main.py` as
`http://localhost:3005` — change it if the backend runs elsewhere.

> `.env` is git-ignored. **Never commit real keys.** Use environment variables.

## Build and run the backend (`src/`)

```bash
./mvnw clean package -DskipTests
java -jar target/MonkeyCodeLingoPublic-2026.10.jar
```

Or:

```bash
./mvnw spring-boot:run
```

It starts on `http://localhost:3005` by default.

> `run.sh` is provided but expects a jar named `CodeLingo-2026.1.jar`; update
> `JAR_FILE` in `run.sh` (or the version in `pom.xml`) before using it.

## Run the frontend (`frontendserver/`)

```bash
cd frontendserver/MonkeyCodeLingo
uv run uvicorn main:app --host 127.0.0.1 --port 3006
```

Or use the provided script (it also runs Caddy):

```bash
cd frontendserver/MonkeyCodeLingo
./start.sh
```

The frontend listens on `http://localhost:3006`. Note that `Caddyfile` is a local-only,
git-ignored config file; if it is missing, just run `uvicorn` directly as above.

## Backend API (`src/`)

### Generate a question

```
GET /api/generateQuestion/language/{language}
```

| Name | Type | Required | Description |
| --- | --- | --- | --- |
| `topic` | string | Yes | Topic name (URL-encode it). |
| `level` | integer | Yes | Difficulty level (e.g. `1`–`3`). |
| `apiKey` | string | No | Accepted for compatibility but **not validated** (no auth). |

```bash
curl "http://localhost:3005/api/generateQuestion/language/monkey?topic=TYPE_TOPIC_HERE&level=1"
```

Example response (`Question`):

```json
{
  "text": "猴子從 (0,0) 出發 ...",
  "formattedText": "猴子從 (0,0) 出發 ...\n\n```\n___, DOWN, LOOP_END\n```",
  "topic": "TYPE_TOPIC_HERE",
  "level": 1,
  "score": 10,
  "answers": ["LOOP_START_3"],
  "options": [["LOOP_START_2", "LOOP_START_3", "LOOP_START_4"]],
  "additional": "{\"items\":{...},\"layout\":{...},\"possible_answer\":[...]}"
}
```

Notes:
- Generation is **asynchronous and cached** in `.questions/`. On a cold cache the first
  call may return `null` while generation runs in the background; call again shortly after.
- `additional` is a JSON string with the extracted board state (`items`, `layout`,
  `possible_answer`) consumed by the AR frontend.
- Generation requires local learning material plus a valid `OPPER_KEY`.

### Errors

Exceptions from `apis` controllers are converted to JSON by `ApiExceptionHandler`:

```json
{ "error": "MissingServletRequestParameterException", "message": "Required request parameter 'topic' ..." }
```

## Frontend endpoints (the "white glove" wrapper)

The reference frontend proxies to the backend and adds sessions and answer checking:

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/` | Static web pages. |
| GET | `/game/{session_id}` | AR game page for a session. |
| GET | `/question/topic/{topic}/level/{level}` | Calls the backend, adds a `session_id`, stores the session. |
| GET | `/question/session_id/{session_id}` | Returns the stored question for a session. |
| GET | `/isSessionIdValid/session_id/{session_id}` | Whether a session exists (used by the UI). |
| GET | `/answer/{session_id}` | Returns the last answer state. |
| POST | `/answer/{session_id}` | Verifies the player's path (`{"answer":"UP,DOWN,..."}`) via `pathcheck.py`. |

## Learning material (local files)

```
{MATERIAL_DIR}/{language}/{base64url(topic)}/learning_material.md   # default for the topic
{MATERIAL_DIR}/{language}/{base64url(topic)}/{level}.md             # optional, level specific
```

- `MATERIAL_DIR` defaults to `.learning_material`.
- `{base64url(topic)}` is the URL-safe Base64 encoding of the topic name
  (e.g. `循序邏輯` → `5b6q5bqP6YKP6Lyv`).
- If `{level}.md` exists it is used for that level; otherwise `learning_material.md` is used.

> `.learning_material/` is git-ignored, so a fresh clone does **not** include material.
> Add your own files (or adjust `.gitignore`) if you want the sample to work out of the box.

## Caches

- `.questions/`: generated-question cache (one folder per `language_topic_level`).
- `.puppychatter/`: AI client cache.

Both are git-ignored and regenerated at runtime.

## Security / publishing notes

- The backend has **no authentication or authorization**; the `apiKey` parameter is ignored.
- Do **not** commit real credentials. `OPPER_KEY` and any other keys must come from the
  environment.
- Local-only files are git-ignored: `.env`, `Caddyfile`, `static.zip`, `testUsers.csv`,
  `hsqldb.jar`-era leftovers (`mydb.*`), `.puppychatter/`, `.venv/`, `__pycache__/`,
  `.idea/`, `logs/`, `.learning_material/`, `.questions/`, and build output (`target/`).
- `.env` in `frontendserver/` ships with a fake value only.
- Publish with `git` (respecting `.gitignore`); avoid uploading a full folder as a zip,
  which would bypass the ignore rules.
