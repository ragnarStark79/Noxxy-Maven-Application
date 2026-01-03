#!/bin/bash
echo "🧹 Cleaning up old frontend server..."
lsof -ti :3001 | xargs kill -9 2>/dev/null || true

echo "🌐 Starting Frontend Server..."
cd noxxy-frontend && python3 -m http.server 3001
