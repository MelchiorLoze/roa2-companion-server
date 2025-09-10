#!/bin/bash

# Setup script for installing git hooks and development tools
# Run this script after cloning the repository

set -e

echo "🚀 Setting up development environment..."

# Check if we're in a git repository
if ! git rev-parse --git-dir > /dev/null 2>&1; then
    echo "❌ Not in a git repository. Please run this script from the project root."
    exit 1
fi

# Install pre-commit hook
echo "📦 Installing pre-commit hook..."
if [ -f "scripts/pre-commit" ]; then
    cp scripts/pre-commit .git/hooks/pre-commit
    chmod +x .git/hooks/pre-commit
    echo "✅ Pre-commit hook installed successfully"
else
    echo "❌ scripts/pre-commit not found"
    exit 1
fi

# Run initial formatting
echo "🔧 Running initial code formatting..."
./mvnw spotless:apply

echo "✅ Development environment setup complete!"
echo ""
echo "🛠️  Available commands:"
echo "   ./mvnw spotless:check  - Check code formatting"
echo "   ./mvnw spotless:apply  - Apply code formatting"
