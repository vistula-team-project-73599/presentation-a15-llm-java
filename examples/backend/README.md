# AI Quiz Generator – backend and web interface

A Spring Boot 3.5 + Spring AI 1.0 application. A user enters a topic, a difficulty and a number of questions, and a large language model generates a multiple-choice quiz. The backend validates the answer, saves it in a SQL database, and lets the user take, edit and delete quizzes. The web interface (`src/main/resources/static`) is served by the same application.

## Prerequisites

| Tool | Version |
|---|---|
| JDK | 21 or newer |
| Maven | No install needed: use the included wrapper `./mvnw` |
| AI API key | Free [Groq](https://console.groq.com/keys) key, **or** a free [Google AI Studio](https://aistudio.google.com/apikey) (Gemini) key, **or** none at all (fake provider) |
| Docker | Optional, only to build the deployment image |

## Configuration (environment variables)

All settings are in `src/main/resources/application.properties` and can be overridden with environment variables. `.env.example` lists them all.

| Variable | Default | Meaning |
|---|---|---|
| `AI_PROVIDER` | `openai` | `openai` calls a real model through the OpenAI-compatible API; `fake` uses the built-in test generator |
| `AI_API_KEY` | – | The provider's API key. **Never commit it.** |
| `AI_BASE_URL` | `https://api.groq.com/openai` | The provider's base URL |
| `AI_COMPLETIONS_PATH` | `/v1/chat/completions` | Set to `/chat/completions` for Gemini |
| `AI_MODEL` | `openai/gpt-oss-120b` | The model name |
| `AI_TEMPERATURE` | `0.7` | 0 gives predictable answers; higher values give more creative ones |
| `DATABASE_URL` | H2 file `./data/quizdb` | Production: `jdbc:postgresql://HOST:5432/postgres` |
| `DB_USER` / `DB_PASSWORD` | `sa` / empty | Database credentials |

Model names change over time. If you get `model not found`, pick a current model from your provider's model list.

## Build, run and test

```bash
# macOS / Linux
export AI_API_KEY=gsk_...            # your Groq key
./mvnw spring-boot:run

# Windows PowerShell
$env:AI_API_KEY="gsk_..."
.\mvnw.cmd spring-boot:run

# Without any key (fake provider)
AI_PROVIDER=fake ./mvnw spring-boot:run          # PowerShell: $env:AI_PROVIDER="fake"
```

In IntelliJ IDEA, open *Run → Edit Configurations → Environment variables* and add `AI_API_KEY=...`.

Then open **http://localhost:8080/**.

```bash
./mvnw test        # 17 automated tests: unit, API and AI-failure tests. They use the fake provider and need no key.
./mvnw package     # builds target/ai-quiz-generator-1.0.0.jar
```

Expected output from `./mvnw test`: `Tests run: 17, Failures: 0, Errors: 0`.

## Architecture

```
Browser (index.html, quiz.html, fetch API)
   │  JSON over HTTP
   ▼
QuizController / QuestionController / InfoController   ← REST layer, @Valid request validation
   │
   ▼
QuizService  ──────────────► QuizGenerator (interface)          ← service boundary for "the AI"
   │                            ├─ SpringAiQuizGenerator  → Spring AI ChatClient → LLM provider (Groq / Gemini / OpenAI)
   │                            └─ FakeQuizGenerator      → fixed quiz for tests and demos without a key
   │          QuizOutputValidator  ← checks the model's answer before anything is saved
   ▼
QuizRepository / QuestionRepository (Spring Data JPA)
   │
   ▼
H2 (local) or PostgreSQL (production), schema created by Flyway: quiz 1 ──< * question
ApiExceptionHandler: turns errors into JSON responses (400 / 404 / 502)
```

### The generation flow

1. `POST /api/quizzes/generate` arrives, and `@Valid` checks the topic, the difficulty and the number of questions (1–10).
2. `QuizService` calls `QuizGenerator.generate(...)`.
3. `SpringAiQuizGenerator` builds the prompt. The system message holds the rules; the user template is filled with the topic, the difficulty, the count and the JSON-schema format instructions from `BeanOutputConverter`. It then sends the prompt through `ChatClient`.
4. The raw text is parsed into the `GeneratedQuiz` record.
5. `QuizOutputValidator` checks the quiz: the number of questions, 4 different non-empty options per question, and a correct answer of A, B, C or D.
6. If the answer is invalid, the service tries once more. If it's still invalid, the API returns **502** with the list of problems and the raw answer.
7. If the answer is valid, the quiz and its questions are saved in one `save` call (cascade), and the API returns **201** with a `Location` header.

## Database

The schema is in `src/main/resources/db/migration/V1__create_quiz_tables.sql` (Flyway).

```
quiz                                   question
────────────────────────────           ──────────────────────────────────────
id (PK, identity)                      id (PK, identity)
title, topic                           quiz_id (FK → quiz.id, ON DELETE CASCADE)
difficulty  CHECK EASY|MEDIUM|HARD     sort_order, question_text
model, raw_response, created_at        option_a … option_d
                                       correct_option CHECK A|B|C|D, explanation
```

The statistics query (`QuizRepository.statisticsByDifficulty`, available at `GET /api/stats`):

```sql
select q.difficulty, count(distinct q.id) as quizzes, count(qu.id) as questions
from quiz q
left join question qu on qu.quiz_id = q.id
group by q.difficulty
order by q.difficulty;
```

## REST API

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/api/quizzes?difficulty=EASY&topic=java` | – | 200 list | 400 for an unknown difficulty |
| GET | `/api/quizzes/{id}` | – | 200 | 404 |
| POST | `/api/quizzes/generate` | `{"topic","difficulty","questionCount"}` | 201 | 400, 502 |
| POST | `/api/quizzes` | `{"title","topic","difficulty"}` | 201 | 400 |
| PUT | `/api/quizzes/{id}` | `{"title","topic","difficulty"}` | 200 | 400, 404 |
| DELETE | `/api/quizzes/{id}` | – | 204 | 404 |
| POST | `/api/quizzes/{id}/questions` | the question (see below) | 201 | 400, 404 |
| PUT | `/api/questions/{id}` | the question | 200 | 400, 404 |
| DELETE | `/api/questions/{id}` | – | 204 | 404 |
| GET | `/api/stats` | – | 200 | – |
| GET | `/api/info` | – | 200 (the active provider and model) | – |

The question body is `{"text","optionA","optionB","optionC","optionD","correctOption":"A-D","explanation"}`.

All of these requests are in [`api-requests.http`](api-requests.http), ready to run in IntelliJ. Examples:

```bash
curl -i -X POST http://localhost:8080/api/quizzes/generate \
  -H "Content-Type: application/json" \
  -d '{"topic":"Java collections","difficulty":"MEDIUM","questionCount":3}'
```

```json
HTTP/1.1 201
Location: /api/quizzes/1

{"id":1,"title":"Java Collections Quiz","topic":"Java collections","difficulty":"MEDIUM",
 "model":"openai/gpt-oss-120b","createdAt":"2026-12-05T10:15:30Z","rawResponse":"{...}",
 "questions":[{"id":1,"position":1,"text":"Which interface does ArrayList implement?",
   "optionA":"List","optionB":"Map","optionC":"Queue","optionD":"Deque",
   "correctOption":"A","explanation":"ArrayList is a resizable-array implementation of List."}, ...]}
```

Error examples:

```json
// 400: invalid input
{"status":400,"error":"Bad Request","message":"Validation failed",
 "fieldErrors":{"topic":"Topic is required","questionCount":"At most 10 questions"}}

// 502: wrong API key / provider down
{"status":502,"error":"Bad Gateway",
 "message":"The AI provider could not be reached or rejected the request: 401 - Invalid API Key"}

// 502: the model kept returning an invalid quiz
{"status":502,"error":"Bad Gateway","message":"The model returned an invalid quiz 2 times. Please try again.",
 "problems":["Expected 5 questions but got 4"],"rawResponse":"{...}"}
```

## Tests

| Class | Type | What it checks |
|---|---|---|
| `QuizOutputValidatorTest` | Unit (no Spring) | Every validation rule for model output |
| `QuizApiTest` | Full stack + H2 + fake provider | Generate (201 + Location), read, filter, edit a question, delete (204, then 404), 400 field errors, manual creation, SQL statistics |
| `AiFailureTest` | Full stack + Mockito mock generator | Provider down → 502; invalid output retried once, then 502; a failed first attempt followed by a successful second attempt → 201 |

The tests never call a real model. Real model output changes between runs, so automated checks against it wouldn't be repeatable. The live demo uses the real model.

## Deployment

See [`../../doc/deployment.md`](../../doc/deployment.md). It uses the Docker image (`Dockerfile`), hosted on Render's free tier, with Supabase PostgreSQL as the database.
