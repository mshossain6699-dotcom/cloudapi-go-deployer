# CloudAPI (GoFlutter Deployer)

Android client and deployment dashboard built for managing Go backend APIs and cloud deployments on Render, Fly.io, and Railway.

## Features
- **Project Dashboard:** Track Go backend projects, Docker containerization stages, status badges, and live endpoint ping latency.
- **API Client & Live Logs:** Send `GET /items`, `POST /items`, and `DELETE /items/{id}` requests with real-time HTTP responses and logs.
- **Deployment Guide & Config:** Configure Render, Fly.io, or Railway deployment details and copy ready-to-use `main.go`, `Dockerfile`, and `curl` templates.
- **OLED Black Theme:** Clean dark interface built with Kotlin.

## Project Structure
- `app/` — Android application source code, UI screens, ViewModel, and network/repository layers
- `gradle/` & `*.gradle.kts` — Gradle build configuration
- `.env.example` — Sample environment variable template (no secrets included)
