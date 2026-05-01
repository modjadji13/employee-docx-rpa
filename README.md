# Employee Docx RPA

Multi-service employee document automation system built around:

- `employee-docx-rpa-core-api`: Spring Boot service that owns business state and final decisions
- `employee-docx-rpa-agent-service`: Python agent service that extracts leave data and reviews documents
- `employee-docx-rpa-dashboard`: React HR dashboard for intake testing and request review
- `postgres`: database for employees, requests, documents, audits, and agent runs

## Services

### `employee-docx-rpa-core-api`

Responsibilities:

- accept leave intake requests
- persist requests, documents, and audit events
- call the agent service
- apply deterministic leave-policy rules
- expose HR APIs

### `employee-docx-rpa-agent-service`

Responsibilities:

- normalize messy leave text
- inspect attachments at a coarse level
- recommend `APPROVE`, `REJECT`, `FLAG_FOR_REVIEW`, or `REQUEST_DOCUMENT`

The current implementation includes a heuristic fallback so the project can run without a Gemini key. When `GEMINI_API_KEY` is present and the SDK is installed, the agent service can be extended to call Gemini directly.

## Local run

1. Copy `.env.example` to `.env` and adjust values.
2. Start the stack:

```powershell
docker compose up --build
```

3. Call the intake endpoint:

```powershell
curl -X POST http://localhost:8080/api/intake/email `
  -H "Content-Type: application/json" `
  -d "{\"senderEmail\":\"nurse@example.com\",\"senderName\":\"Jane Smith\",\"subject\":\"Sick leave request\",\"body\":\"I need 3 days sick leave from 2026-05-04 to 2026-05-06. Doctor advised bed rest.\",\"attachments\":[{\"fileName\":\"sick-note.pdf\",\"mimeType\":\"application/pdf\",\"base64\":\"c2FtcGxl\"}]}"
```

4. List requests:

```powershell
curl http://localhost:8080/api/leave-requests
```

5. Open the dashboard:

```text
http://localhost:4173
```

## Layout

```text
employee-docx-rpa/
+-- docker-compose.yml
+-- .env.example
+-- employee-docx-rpa-core-api/
|   +-- pom.xml
|   `-- src/
+-- employee-docx-rpa-dashboard/
|   +-- package.json
|   `-- src/
`-- employee-docx-rpa-agent-service/
    +-- requirements.txt
    `-- app/
```

## Notes

- Final approval remains in Spring Boot.
- The agent service only returns structured analysis and recommendation.
- Attachment storage defaults to the local filesystem for development.
