# AI Doc Generator Platform

AI Doc Generator Platform is a small application that generates developer documentation from source code. A Spring Boot backend exposes the public API, an Angular frontend provides the browser UI, and a FastAPI service calls OpenAI to produce the documentation.

## Architecture

- `frontend/` - Angular app for pasted code, file upload, GitHub file, and repository documentation workflows.
- `java-backend/` - Spring Boot API, compiled Angular frontend hosting, file upload handling, GitHub file fetching, and repository cloning.
- `ai-service/` - FastAPI service that receives code and language metadata, then calls the OpenAI API.

Request flow:

1. The browser or API client calls the Spring Boot backend.
2. The backend extracts code from direct input, an uploaded file, a GitHub file URL, or a cloned repository.
3. The backend posts `{ "code": "...", "language": "..." }` to the FastAPI service.
4. The FastAPI service returns generated documentation.

## Requirements

- Java 17
- Node.js and npm
- Python 3.11 or newer
- Maven wrapper included in `java-backend/`
- An OpenAI API key

## Configuration

Create the Python environment file:

```bash
cp ai-service/.env.example ai-service/.env
```

Then set:

```bash
OPENAI_API_KEY=your-api-key-here
OPENAI_MODEL=gpt-4o-mini
```

The backend calls the AI service at `http://127.0.0.1:8000/generate-docs` by default. Override it with:

```bash
AI_SERVICE_URL=http://127.0.0.1:8000/generate-docs
```

## Run Locally

Start the AI service:

```bash
cd ai-service
python -m venv venv
source venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --reload
```

In IntelliJ IDEA, create a Python run configuration:

- Script path: `ai-service/main.py`
- Working directory: `ai-service`
- Python interpreter: `ai-service/venv/bin/python`
- Environment variables: set `OPENAI_API_KEY`, or create `ai-service/.env` from `ai-service/.env.example`

Running `main.py` directly starts FastAPI on `http://127.0.0.1:8000`.

Start the backend:

```bash
cd java-backend
./mvnw spring-boot:run
```

Open the app at:

```text
http://127.0.0.1:8080/
```

## Frontend

The UI is an Angular app in `frontend/`. For production-style local use, build Angular into Spring Boot's static resources:

```bash
cd frontend
npm install
npm run build
```

That writes the compiled app to `java-backend/src/main/resources/static/`.

For Angular development with hot reload:

```bash
cd frontend
npm start
```

The Angular dev server uses `proxy.conf.json` to forward `/api` requests to the Spring Boot backend at `http://localhost:8080`.

## API

Generate docs from pasted code:

```http
POST /api/docs
Content-Type: application/json

{
  "code": "public class Example {}",
  "language": "java"
}
```

Generate docs from an uploaded file:

```http
POST /api/docs/upload
Content-Type: multipart/form-data

file=<source-file>
language=java
```

Generate docs from a GitHub file:

```http
POST /api/docs/github
Content-Type: application/x-www-form-urlencoded

url=https://github.com/user/repo/blob/main/src/App.java
language=java
```

Generate docs from a repository:

```http
POST /api/docs/github-repo
Content-Type: application/x-www-form-urlencoded

repoUrl=https://github.com/user/repo.git
language=java
```

Repository processing supports common extensions for Java, JavaScript, TypeScript, Python, Kotlin, Go, C#, C, C++, Ruby, PHP, Swift, Rust, and Scala.

## Tests

Run backend tests:

```bash
cd java-backend
./mvnw test
```

There are currently no Python tests.
