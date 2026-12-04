# Recording plan (at least 120 minutes)

If you read the speaker notes aloud at a normal pace, they take about **65–70 minutes**. The rest of the recording comes from **live segments**: real requests, the code in IntelliJ, the database, the tests and the deployed app. These segments matter because the advanced track is graded on working demonstrations, not on slides. Each segment below says where it goes and roughly how long it takes. Together they bring the recording to about 125 minutes.

## Before you record

- [ ] The app runs locally with a real key (`AI_API_KEY` is set), and `./mvnw test` passes.
- [ ] The deployed app is awake: open it 1–2 minutes before recording, because the free tier sleeps.
- [ ] Both student IDs are on the title slide and are spoken in the first minute.
- [ ] No API key is visible anywhere: not in the terminal, IntelliJ, the Render dashboard or browser tabs.
- [ ] You have a screen recorder (OBS Studio is free) set to 1080p, with a quiet microphone. Record each part separately, then join the parts.
- [ ] The slides are in presenter view so you can read the notes.

## Setting up the raw API calls

Copy `doc/http-client.private.env.json.example` to `doc/http-client.private.env.json` and put your Groq key in it. That file is in `.gitignore`. In IntelliJ, choose the `dev` environment in the *Run with* dropdown at the top of the `.http` file.

## Part 1: 74169 (about 60 minutes)

| Time | Slides | Live segment to add |
|---|---|---|
| 0:00 | 1–5 intro (both) | – |
| 6:00 | 6–12 | – |
| ~16:00 | after slide 13 (HTTP request) | **Live, 6 min:** open `doc/raw-model-call.http` in IntelliJ (put your key in `doc/http-client.private.env.json` first, see below). Run request 1 twice and request 2 twice, then compare the answers at temperature 0 and 1.2. Point at `usage` and `finish_reason` in the response. |
| ~25:00 | 14–17 | **Live, 3 min:** show the model list in the Groq console (hide the key!). |
| ~30:00 | 18–20 | **Live, 3 min:** run request 3 (JSON without a schema) two or three times and show how the format changes each time. |
| ~36:00 | 21 prompt injection | **Live, 4 min:** run requests 4 and 5 and compare the results with and without the system rule. |
| ~41:00 | 22–27 | **Live, 4 min:** in IntelliJ, put a breakpoint after `converter.getFormat()` (or log it) and show the real JSON schema that Spring AI generates. |
| ~50:00 | 28–33 | **Live, 4 min:** start the app with `AI_PROVIDER=fake`, then with the real provider, and open `/api/info` each time. Explain that the code didn't change, only the configuration. |
| ~58:00 | 34 handover | – |

## Part 2: 73599 (about 65 minutes)

| Time | Slides | Live segment to add |
|---|---|---|
| 60:00 | 35–39 | – |
| ~66:00 | 40–42 database | **Live, 5 min:** in the Supabase Table Editor, show the `quiz` and `question` tables and the foreign key. In the SQL editor, run the JOIN/GROUP BY statistics query from the README. |
| ~73:00 | 43–49 code | **Live, 10 min:** in IntelliJ, follow one request through the code: `QuizController.generate` → `QuizService.generate` → `SpringAiQuizGenerator` → `QuizOutputValidator` → `QuizRepository`. Put breakpoints in the service, then generate a quiz and step through it. |
| ~88:00 | 50–54 testing | **Live, 5 min:** run all tests in IntelliJ (green tree). Then break one rule in `QuizOutputValidator`, for example change `!= 4` to `!= 3`, run the tests again, show the red test, and undo the change. |
| ~97:00 | 55–56 demo | **Live, 12 min:** follow the demo script on slide 56 in the deployed app. |
| ~110:00 | 57–60 deployment | **Live, 4 min:** in the Render dashboard, show the build log (the tests running), the environment variable *names* (hide the values!) and the live URL. |
| ~116:00 | 61–64 | – |
| ~120:00 | end | |

## After recording

1. Upload the recording to YouTube as **Unlisted**. Put both student IDs in the title or description, along with the repository link and these timestamps.
2. Put the YouTube link in `README.md` (both repository copies).
3. Make sure the speaker notes still match what you said. If you changed something while recording, update the notes in `presentation.pptx`.
