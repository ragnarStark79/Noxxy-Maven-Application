#!/bin/bash

# 1. Check if Docker is running
if ! docker info > /dev/null 2>&1; then
  echo "❌ Error: Docker is not running!"
  echo "👉 Please open Docker Desktop and wait for it to start."
  exit 1
fi

echo "🧹 Cleaning up old processes..."
# Force kill anything on port 8080 (Spring Boot)
lsof -ti :8080 | xargs kill -9 2>/dev/null || true

echo "🐳 Cleaning up Docker containers..."
cd noxxy
# Now we are in the correct directory for docker-compose.yml
docker compose down --remove-orphans || true

echo "🔨 Building Backend (Maven)..."
mvn clean package -DskipTests

echo "🚀 Starting Docker Environment..."
docker compose up --build -d

echo "✅ Backend deployed!"
echo "📜 Streaming Logs (Press Ctrl+C to stop viewing logs, app will continue running)..."
docker compose logs -f

echo ""
echo "✅ Backend started on http://localhost:8081"
echo "📱 Frontend will start on http://localhost:3001"
echo ""
echo "To start frontend, run in a new terminal:"
echo "  cd noxxy-frontend && python3 -m http.server 3001"
echo ""
echo "Or just run: ./start-frontend.sh"
