# A15 – Building LLM-Powered Applications in Java

**Course:** Team Project – IT · **Track:** advanced (120-minute presentation with a working application)

## Authors and contributions

| Student ID | GitHub | Contribution |
|---|---|---|
| **73599** – Damilare Oyefara | vistula-team-project-73599 | Part 2 of the presentation: architecture, database and Flyway schema, REST API, error handling, automated tests, live demo, Docker and deployment. Code review of the AI integration. |
| **74169** – Sylvain Mwanangu | vistula-team-project-74169 | Part 1 of the presentation: LLM theory, chat APIs and providers, prompt engineering, structured output, Spring AI configuration and `SpringAiQuizGenerator`. Code review of the backend. |

We designed the demo application together. The Git history and pull requests show each person's commits.

## Links

- GitHub repository: https://github.com/vistula-team-project-73599/presentation-a15-llm-java
- YouTube recording: https://youtu.be/MjkzIf-nkw4
- PowerPoint: [presentation (Google Slides)](https://docs.google.com/presentation/d/1wfuE0kT01zxizSdFOgJIKRL0Rnb5Rd6H/edit?usp=sharing) · [download presentation.pptx](presentation.pptx)
- Hosted demo: https://presentation-a15-llm-java.onrender.com/
  - Database note: the recording shows the hosted demo on Supabase PostgreSQL. On 27 December 2026 its database moved to Neon PostgreSQL (free plan, same schema via Flyway, existing quizzes copied over), because Supabase's free plan allows only two active projects. No code changed; only `DATABASE_URL`, `DB_USER` and `DB_PASSWORD` on Render.

## Learning objectives

After watching, you should be able to:

1. Explain what a large language model is, and why its output is probabilistic: tokens, context window, temperature.
2. Call a model through a chat-completions API (messages, roles, options) and choose a provider.
3. Write system prompts and prompt templates, and reduce the risk of prompt injection.
4. Get structured JSON output, map it to Java records and validate it before saving.
5. Handle provider failures and invalid output with limited retries and clear HTTP errors.
6. Integrate a model into Spring Boot with Spring AI (`ChatClient`, properties, environment variables).
7. Test an AI application deterministically (fake provider, Mockito), then deploy it with Docker.

## Contents and timestamps

| Time | Section | Speaker |
|---|---|---|
| [00:00](https://youtu.be/MjkzIf-nkw4?t=0) | Introduction, objectives, what we built | both |
| [03:52](https://youtu.be/MjkzIf-nkw4?t=232) | Part 1: how LLMs work (tokens, context, temperature, chat APIs, providers) | 74169 |
| [12:01](https://youtu.be/MjkzIf-nkw4?t=721) | Live: calling the model and changing the temperature | 74169 |
| [19:29](https://youtu.be/MjkzIf-nkw4?t=1169) | Live: Groq model list | 74169 |
| [21:52](https://youtu.be/MjkzIf-nkw4?t=1312) | Prompt engineering: system prompts, templates | 74169 |
| [24:56](https://youtu.be/MjkzIf-nkw4?t=1496) | Live: JSON without a schema | 74169 |
| [28:28](https://youtu.be/MjkzIf-nkw4?t=1708) | Live: prompt injection | 74169 |
| [31:22](https://youtu.be/MjkzIf-nkw4?t=1882) | Structured output: records, `BeanOutputConverter`, validation, retries | 74169 |
| [36:44](https://youtu.be/MjkzIf-nkw4?t=2204) | Live: schema, converter, validator and failure modes | 74169 |
| [42:27](https://youtu.be/MjkzIf-nkw4?t=2547) | Spring AI: dependency, configuration, `ChatClient`, secrets | 74169 |
| [47:40](https://youtu.be/MjkzIf-nkw4?t=2860) | Live: Spring AI configuration, fake vs real provider | 74169 |
| [54:42](https://youtu.be/MjkzIf-nkw4?t=3282) | Part 2: the application (requirements, architecture, request flow) | 73599 |
| [1:02:48](https://youtu.be/MjkzIf-nkw4?t=3768) | Live: Supabase database | 73599 |
| [1:05:19](https://youtu.be/MjkzIf-nkw4?t=3919) | REST API, service, generator and error handling | 73599 |
| [1:12:31](https://youtu.be/MjkzIf-nkw4?t=4351) | Code walkthrough | 73599 |
| [1:17:16](https://youtu.be/MjkzIf-nkw4?t=4636) | Testing: unit, API and failure tests | 73599 |
| [1:21:05](https://youtu.be/MjkzIf-nkw4?t=4865) | Live: running and breaking the tests | 73599 |
| [1:28:11](https://youtu.be/MjkzIf-nkw4?t=5291) | Live demo on the deployed app | 73599 |
| [1:49:58](https://youtu.be/MjkzIf-nkw4?t=6598) | Deployment: Docker, Render, Supabase, configuration | 73599 |
| [1:52:45](https://youtu.be/MjkzIf-nkw4?t=6765) | Live: Render deployment | 73599 |
| [1:56:29](https://youtu.be/MjkzIf-nkw4?t=6989) | Limitations, key takeaways, references | both |
| [1:58:34](https://youtu.be/MjkzIf-nkw4?t=7114) | Repository tour | 73599 |
| [2:01:53](https://youtu.be/MjkzIf-nkw4?t=7313) | Thank you | both |

Click a time to open the video at that point.

## Application overview

**AI Quiz Generator.** A user enters a topic, a difficulty and a number of questions. The backend asks a large language model, GPT-OSS 120B on Groq, for a multiple-choice quiz in JSON and parses it into Java records. It then validates the answer, retries once if the answer is invalid, and stores the quiz in PostgreSQL. Users can take quizzes and get a score, edit or add questions, delete, filter, and view SQL statistics.

```
Browser ─► REST controllers ─► QuizService ─► QuizGenerator (interface) ─► Spring AI ChatClient ─► LLM provider
                                   │               └─ FakeQuizGenerator (tests, no key)
                                   ├─► QuizOutputValidator (never trust model output)
                                   └─► Spring Data JPA ─► PostgreSQL / H2   (quiz 1 ──< * question, Flyway)
```

**Design decisions**
- The model sits behind the `QuizGenerator` interface, a service boundary. The provider is chosen by configuration, and tests use a fake.
- The model's output is parsed into records (`GeneratedQuiz`), then validated against business rules before any database write. If it's invalid, the app retries once and then returns **502** with the problems and the raw answer.
- The API key exists only in environment variables, and the browser never talks to the provider.
- The SQL schema is written by hand in a Flyway migration, with CHECK constraints, a foreign key with `ON DELETE CASCADE`, and an index.
- No database transaction is held open during the slow model call.

**Limitations:** the model can still be factually wrong, so a human reviews the questions. There's no authentication. Free tiers bring cold starts and rate limits. See the "Limitations" slide.

## Prerequisites and setup

You need JDK 21+ (Maven is included via `./mvnw`) and a free Groq API key. With no key, run in fake mode.

```bash
cd examples/backend
export AI_API_KEY=gsk_...          # Windows PowerShell: $env:AI_API_KEY="gsk_..."
./mvnw spring-boot:run             # Windows: .\mvnw.cmd spring-boot:run
# open http://localhost:8080
```

The full configuration table, the Gemini alternative and the build/test commands are in [examples/backend/README.md](examples/backend/README.md).

## API and database

- **REST API:** 11 endpoints with request and response examples and error cases. They're in [examples/backend/README.md](examples/backend/README.md#rest-api), and you can run them from [examples/backend/api-requests.http](examples/backend/api-requests.http).
- **Schema:** [V1__create_quiz_tables.sql](examples/backend/src/main/resources/db/migration/V1__create_quiz_tables.sql)
- **Statistics query (JOIN + GROUP BY):** `QuizRepository.statisticsByDifficulty`, available at `GET /api/stats`
- **Raw model calls used in Part 1:** [doc/raw-model-call.http](doc/raw-model-call.http)

## Verification and deployment

```bash
cd examples/backend
./mvnw test      # 17 tests: 6 unit (validator), 8 API (fake provider + H2), 3 failure (Mockito)
```

- Deployment guide (Render + Supabase + Groq, all free): [doc/deployment.md](doc/deployment.md)
- Recording plan with live segments: [doc/recording-plan.md](doc/recording-plan.md)
- Screenshots of the running application: [doc/screenshots/](doc/screenshots/)

## References

- Spring AI reference: https://docs.spring.io/spring-ai/reference/
- Spring AI ChatClient: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Spring AI structured output: https://docs.spring.io/spring-ai/reference/api/structured-output-converter.html
- LangChain4j: https://docs.langchain4j.dev/
- Groq API docs and models: https://console.groq.com/docs
- Gemini OpenAI compatibility: https://ai.google.dev/gemini-api/docs/openai
- OWASP Top 10 for LLM Applications: https://genai.owasp.org/
- Spring Boot: https://docs.spring.io/spring-boot/ · Flyway: https://documentation.red-gate.com/flyway
- Render Docker deploys: https://render.com/docs/docker · Supabase connections: https://supabase.com/docs/guides/database/connecting-to-postgres