# Course assistant

[Version française](README.md)

A teacher uploads a course as a PDF. Students ask questions and get an answer that cites the page, or create a short quiz.

The AI models run on your own computer with Ollama: no account, no cost, and courses are not sent to an outside service.

## How it works

```
PDF ──> pages ──> short passages ──> vectors in PostgreSQL (pgvector)

Question ──> 5 closest passages ──> language model ──> answer + pages
```

This is called RAG (retrieval-augmented generation). The model is asked to answer only from the passages found in the course, and its replies are checked:

- **Nothing relevant in the course?** The model is not called, and the student is told the course has no answer.
- **The model cites a page it was not given?** That page is removed. With no valid page left, the answer is not shown.
- **A quiz question is badly formed?** It is dropped: it must have four different choices, a possible answer and a real page.

These checks do not prove that an answer is correct, which is why the passages are shown next to it.

**Built with:** Java 21, Spring Boot 4, Spring AI, Spring Security, PostgreSQL with pgvector, Flyway, Ollama, React, TypeScript, JUnit 5, Testcontainers.

## Run it

You need Java 21, Node.js 22, Docker and [Ollama](https://ollama.com). The first start downloads two models, about 3 GB in total.

```bash
docker compose up -d
export TEACHER_PASSWORD=choose-a-password
./mvnw spring-boot:run
```

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Set `CHAT_MODEL` to use another Ollama model.

## API

| Request | What it does |
|---|---|
| `GET /api/courses` | List the courses |
| `POST /api/courses/{id}/questions` | Ask a question |
| `POST /api/courses/{id}/quiz?count=5` | Create a quiz |
| `POST /api/courses`, `DELETE /api/courses/{id}` | Add or delete a course (teacher only) |

## Tests

```bash
./mvnw test
```

The tests call the application over HTTP with a real PostgreSQL. The AI models are replaced by fixed replies, including wrong ones, so they check the application and not the quality of the models.

## Limits

- Scanned PDFs are refused, because they contain images instead of text.
- The similarity limit (`app.minimum-similarity`) has not been tuned on real courses.
- There is one teacher account and no limit on the number of questions, so do not put it on the internet as it is.
