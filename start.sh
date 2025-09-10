#!/bin/bash

# Enhanced startup script for Rivals of Aether II Companion Server
# Supports different profiles and .env file loading

set -e

echo "🚀 Starting Rivals of Aether II Companion Server..."
echo ""

# Check for profile argument
PROFILE=${1:-dev}
echo "📋 Using profile: $PROFILE"

# Handle .env file for local development
if [ "$PROFILE" = "dev" ]; then
    if [ -f ".env" ]; then
        echo "✅ Found .env file - environment variables will be loaded"
    else
        echo "⚠️  No .env file found. Copy .env.template to .env and configure your settings:"
        echo "   cp .env.template .env"
        echo "   # Edit .env with your API token"
        echo ""
    fi
fi

echo "🌐 Available endpoints:"
echo "   GET /api/health      - Health check"
echo "   GET /api/tournaments - Tournament data"
echo ""

echo "🎮 Starting application with profile: $PROFILE"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# Start the application with the specified profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=$PROFILE -Dmaven.test.skip=true
