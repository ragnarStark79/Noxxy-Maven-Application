# 🚀 Noxxy Startup Guide

This guide will help you start the Noxxy application cleanly and reliably.

## Prerequisites
- **Docker Desktop** must be running.
- **Python 3** (for the frontend server).
- **Java 17+** (for the backend).

## ⚡️ Quick Start

We have updated the startup scripts to automatically clean up old processes and ensure a fresh start.

### 1. Start the Backend
Open a terminal in the project root and run:
```bash
./start-backend.sh
```
*This will:*
- Stop and remove any existing Noxxy containers.
- Build the application (skipping tests for speed).
- Start the Docker containers (MongoDB and Noxxy App).
- Stream the logs so you can see when it's ready.

### 2. Start the Frontend
Open a **new terminal window** in the project root and run:
```bash
./start-frontend.sh
```
*This will:*
- Kill any existing Python server on port 3001.
- Start a new simple HTTP server for the frontend.

## 🛠️ Troubleshooting

**"Port already in use"**
The new scripts should handle this automatically. If you still see issues, run:
```bash
# Kill process on 8080 (Backend)
lsof -ti :8080 | xargs kill -9

# Kill process on 3001 (Frontend)
lsof -ti :3001 | xargs kill -9
```

**"Docker daemon not running"**
Make sure Docker Desktop is open and the whale icon is visible in your taskbar.
