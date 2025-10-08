# Rivals of Aether II Companion Server

Backend for the [Rivals of Aether II Companion app](https://github.com/MelchiorLoze/roa2-companion).

A clean architecture server that fetches tournament data from [start.gg GraphQL API](https://developer.start.gg/docs/intro) and exposes it through a cached REST interface. Built with **Spring Boot 3.5.5** and **Kotlin**, featuring comprehensive testing and production-ready configuration.

[_How to generate a Start.gg API token_](https://developer.start.gg/docs/authentication).

## 🚀 Quick Start

```bash
# Create .env file if missing (don't forget to set your auth token)
make env-check
# Start the server in development mode
make start-dev

# Get the available commands
make help

# Test the API
curl http://localhost:8080/api/v1/health
curl http://localhost:8080/api/v1/tournaments
```

## 🏗️ Clean Architecture

**Dependency Flow:** `Presentation → Application → Domain ← Infrastructure`

```bash
src/main/kotlin/com/cp0/roa2companion/
├── domain/              # Business entities & repository interfaces
├── application/         # Use cases & business logic orchestration
├── infrastructure/      # External APIs, caching, data persistence
└── presentation/        # REST controllers & HTTP handling
```
