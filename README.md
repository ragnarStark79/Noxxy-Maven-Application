# Noxxy (Monorepo)

Noxxy is a simple notes app consisting of:

- **Backend**: Spring Boot + MongoDB REST API (folder: `noxxy/`)
- **Frontend**: Static HTML/CSS/JS UI served by any static server (folder: `noxxy-frontend/`)

## Repository layout

```
.
├── noxxy/                 # Spring Boot backend (API)
├── noxxy-frontend/        # Static frontend (HTML/CSS/JS)
├── start-backend.sh       # Helper script to build & run backend via Docker
├── start-frontend.sh      # Helper script to run a simple frontend web server
└── STARTUP_GUIDE.md       # Step-by-step startup guide
```

## Backend (noxxy/)

The backend README lives at: `noxxy/README.md`.

Key folders:

```
noxxy/
├── src/main/java/com/example/noxxy/
│   ├── ai/           # AI integration/services
│   ├── config/       # Security/JWT/OpenAPI and global config
│   ├── controller/   # REST controllers
│   ├── dto/          # Request/response DTOs
│   ├── model/        # MongoDB document models
│   ├── repository/   # Spring Data repositories
│   ├── service/      # Business logic
│   ├── util/         # Helpers (JWT, etc.)
│   └── NoxxyApplication.java
├── src/main/resources/
│   ├── application.yml
│   └── data/seed.json
├── src/test/...
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

## Frontend (noxxy-frontend/)

The frontend README lives at: `noxxy-frontend/README.md`.

Key files:

```
noxxy-frontend/
├── index.html          # Auth page (login/register)
├── dashboard.html      # Notes dashboard
├── css/styles.css      # UI styles
├── js/auth.js          # Auth client logic
├── js/dashboard.js     # Dashboard logic
└── assets/images/      # Images/icons
```

## Run locally

Follow `STARTUP_GUIDE.md`.

Typical flow:

- `./start-backend.sh`
- `./start-frontend.sh`

## What to commit to GitHub

Commit:
- Source code (`src/**`, `*.html`, `*.css`, `*.js`)
- Build files (`pom.xml`, `Dockerfile`, `docker-compose.yml`)
- Docs (`README.md`, `STARTUP_GUIDE.md`)

Do **not** commit:
- Build output (`**/target/`, `*.class`, `*.jar`)
- Local env/secrets (`.env`, `.env.*`)
- IDE files (`.idea/`, `.vscode/`)
- OS caches (`.DS_Store`)
- Dependency folders (`node_modules/`)

> A root `.gitignore` is provided to cover these.
