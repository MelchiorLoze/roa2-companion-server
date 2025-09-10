# Rivals of Aether II Companion Server

Backend for the [Rivals of Aether II Companion app](https://github.com/MelchiorLoze/roa2-companion).

A clean architecture server that fetches tournament data from [start.gg GraphQL API](https://developer.start.gg/docs/intro) and exposes it through a cached REST interface. Built with **Spring Boot 3.5.5** and **Kotlin**, featuring comprehensive testing and production-ready configuration.

## 🚀 Quick Start

```bash
# Development setup
cp .env.template .env  # Edit with your start.gg API token
./start.sh dev

# Test the API
curl http://localhost:8080/api/health
curl http://localhost:8080/api/tournaments
```

## 🏗️ Clean Architecture

**Dependency Flow:** `Presentation → Application → Domain ← Infrastructure`

```
src/main/kotlin/com/cp0/roa2companion/
├── domain/              # Business entities & repository interfaces
├── application/         # Use cases & business logic orchestration
├── infrastructure/      # External APIs, caching, data persistence
└── presentation/        # REST controllers & HTTP handling
```

### Setup & Running

```bash
# Setup development environment
./scripts/setup-dev.sh

# Run tests
./mvnw test

# Check code formatting
./mvnw spotless:check

# Apply code formatting
./mvnw spotless:apply

# Build and run
./start.sh dev
```
