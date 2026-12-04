# Deployment: Render (free) + Supabase PostgreSQL + Groq

This setup costs nothing and needs no credit card for Groq or Supabase. Render's free tier may ask you to verify with a card. If it does, Railway or Koyeb work the same way with the same Dockerfile.

```
Browser ──HTTPS──► Render web service (Docker: Spring Boot JAR, serves the API and the web pages)
                        ├──JDBC (session pooler, SSL)──► Supabase PostgreSQL (tables created by Flyway)
                        └──HTTPS (API key)──────────────► Groq OpenAI-compatible API (openai/gpt-oss-120b)
```

## 1. Get an AI key (Groq)

1. Go to https://console.groq.com, sign in, then open **API Keys → Create API Key**.
2. Copy the key (`gsk_...`). Store it only in environment variables, never in Git.
3. Check https://console.groq.com/docs/models and confirm the default model `openai/gpt-oss-120b` is still listed. If it isn't, use a current one in `AI_MODEL`.

The alternative is Google Gemini: get a key at https://aistudio.google.com/apikey, then set
`AI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai`, `AI_COMPLETIONS_PATH=/chat/completions` and `AI_MODEL=gemini-2.5-flash` (or another current Gemini model).

## 2. Create the database (Supabase)

1. Go to https://supabase.com and create a **New project**. Choose a region in Europe and write down the database password.
2. Click **Connect** (at the top of the project page), choose **Session pooler** and copy the parameters:
   - host: `aws-0-eu-central-1.pooler.supabase.com` (yours may differ)
   - port: `5432`, database: `postgres`
   - user: `postgres.<your-project-ref>`
3. Build the JDBC URL: `jdbc:postgresql://<host>:5432/postgres?sslmode=require`

Use the session pooler rather than the "direct connection", because the direct one is IPv6-only and Render doesn't support IPv6. You don't need to create any tables: Flyway runs `V1__create_quiz_tables.sql` automatically the first time the app starts.

## 3. Deploy on Render

1. Push the repository to GitHub.
2. Go to https://render.com and choose **New → Web Service → Build and deploy from a Git repository**, then select your repository.
3. Settings:
   - **Root Directory:** `examples/backend`
   - **Runtime / Language:** Docker (Render detects the `Dockerfile`)
   - **Instance type:** Free
4. **Environment variables:**

   | Key | Value |
   |---|---|
   | `AI_PROVIDER` | `openai` |
   | `AI_API_KEY` | your `gsk_...` key |
   | `AI_MODEL` | `openai/gpt-oss-120b` |
   | `DATABASE_URL` | `jdbc:postgresql://<host>:5432/postgres?sslmode=require` |
   | `DB_USER` | `postgres.<your-project-ref>` |
   | `DB_PASSWORD` | your Supabase database password |

5. Click **Create Web Service**. The first build takes about 5–8 minutes; it downloads Maven dependencies and runs the 17 tests. When the log shows `Started QuizGeneratorApplication`, open `https://<your-service>.onrender.com/`.
6. Check that it works:
   - `https://<your-service>.onrender.com/api/info` shows `"provider":"openai"` and your model
   - generate a quiz, then reload the page; the quiz is still there because it's stored in PostgreSQL
   - in Supabase, the **Table Editor** shows the rows in `quiz` and `question`

## 4. Things to know

- **Cold starts:** a free Render service goes to sleep after 15 minutes without traffic, and the first request then takes about 30–60 seconds. Open the site a minute before you record or present.
- **Rate limits:** free AI tiers limit requests per minute. If you get a 502 with "429", wait a minute.
- **Redeploying:** every push to `main` rebuilds and redeploys automatically.
- **Secrets:** the API key and the DB password live only in Render's environment variables. `.env` is in `.gitignore`.

## 5. Build and run the Docker image locally (optional)

```bash
cd examples/backend
docker build -t ai-quiz-generator .
docker run -p 8080:8080 -e AI_API_KEY=gsk_... ai-quiz-generator
```
