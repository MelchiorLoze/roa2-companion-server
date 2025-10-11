# Makefile for Rivals of Aether II Companion Server

# Load environment variables from .env file
-include .env
export

# Colors for output
BLUE := \033[34m
GREEN := \033[32m
YELLOW := \033[33m
RED := \033[31m
RESET := \033[0m

# Default target
.DEFAULT_GOAL := help

# Phony targets (not files)
.PHONY: help dev-setup env-check install-pre-commit start build package test test-integration \
 format format-check clean deps deps-check info \
 docker-build docker-up docker-down docker-logs docker-restart docker-clean docker-shell

##@ Help
help: ## Display this help message
	@printf "$(BLUE)🚀 Rivals of Aether II Companion Server$(RESET)\n"
	@echo ""
	@awk 'BEGIN {FS = ":.*##"; printf "Usage:\n  make $(BLUE)<target>$(RESET)\n"} /^[a-zA-Z_0-9-]+:.*?##/ { printf "  $(BLUE)%-15s$(RESET) %s\n", $$1, $$2 } /^##@/ { printf "\n$(YELLOW)%s$(RESET)\n", substr($$0, 5) } ' $(MAKEFILE_LIST)
	@echo ""
	@printf "$(YELLOW)📋 Available profiles:$(RESET) dev, prod\n"
	@printf "$(YELLOW)🌐 Available endpoints:$(RESET)\n"
	@echo "   GET /api/v1/health      - Health check"
	@echo "   GET /api/v1/tournaments - Tournament data"

##@ Development Setup
dev-setup: env-check install-pre-commit format ## Setup development environment
	@printf "$(GREEN)✅ Development environment setup complete!$(RESET)\n"
	@echo ""
	@printf "$(YELLOW)🛠️  Available commands:$(RESET)\n"
	@echo "   make start           - Start the application"
	@echo "   make test            - Run tests"
	@echo "   make format          - Format code"
	@echo "   make format-check    - Check code formatting"
	@echo "   make docker-build    - Build Docker image"
	@echo "   make docker-up       - Start with Docker"

env-check: ## Check for .env file and provide setup instructions
	@printf "$(BLUE)🔍 Checking environment setup...$(RESET)\n"
	@if [ -f ".env" ]; then \
		printf "$(GREEN)✅ Found .env file$(RESET)\n"; \
		printf "$(GREEN)✅ Environment variables loaded from .env$(RESET)\n"; \
	else \
		printf "$(YELLOW)⚠️  No .env file found. Setting up template:$(RESET)\n"; \
		if [ -f ".env.template" ]; then \
			cp .env.template .env; \
			printf "$(GREEN)✅ Created .env from template$(RESET)\n"; \
			printf "$(YELLOW)📝 Please edit .env with your API token:$(RESET)\n"; \
			echo "   APP_START_GG_API_TOKEN=your-actual-token-here"; \
		else \
			printf "$(RED)❌ .env.template not found$(RESET)\n"; \
		fi; \
	fi

install-pre-commit: ## Install pre-commit git hooks
	@printf "$(BLUE)📦 Installing pre-commit hook...$(RESET)\n"
	@if ! git rev-parse --git-dir > /dev/null 2>&1; then \
		printf "$(RED)❌ Not in a git repository$(RESET)\n"; \
		exit 1; \
	fi
	@if [ -f "scripts/pre-commit" ]; then \
		cp scripts/pre-commit .git/hooks/pre-commit; \
		chmod +x .git/hooks/pre-commit; \
		printf "$(GREEN)✅ Pre-commit hook installed successfully$(RESET)\n"; \
	else \
		printf "$(RED)❌ scripts/pre-commit not found$(RESET)\n"; \
		exit 1; \
	fi

##@ Build & Test
build: ## Build the application
	@printf "$(BLUE)🔨 Building application...$(RESET)\n"
	./mvnw clean compile

##@ Application
start: env-check ## Start the application with specified profile (default: dev)
	@printf "$(BLUE)🚀 Starting Rivals of Aether II Companion Server...$(RESET)\n"
	@echo ""
	@printf "$(BLUE)📋 Using profile: $(SPRING_PROFILES_ACTIVE)$(RESET)\n"
	@echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
	./mvnw spring-boot:run -Dmaven.test.skip=true

package: ## Package the application into JAR
	@printf "$(BLUE)📦 Packaging application...$(RESET)\n"
	./mvnw clean package

test: ## Run all tests
	@printf "$(BLUE)🧪 Running tests...$(RESET)\n"
	./mvnw test -DtrimStackTrace=true -DtestFailureIgnore=false -Dsurefire.printSummary=true

test-integration: ## Run integration tests
	@printf "$(BLUE)🧪 Running integration tests...$(RESET)\n"
	./mvnw test -Dtest="*IntegrationTest"

##@ Code Quality
format: ## Apply code formatting with Spotless
	@printf "$(BLUE)🔧 Running code formatting...$(RESET)\n"
	./mvnw spotless:apply

format-check: ## Check code formatting with Spotless
	@printf "$(BLUE)🔍 Checking code formatting...$(RESET)\n"
	./mvnw spotless:check

##@ Cleanup
clean: ## Clean build artifacts
	@printf "$(BLUE)🧹 Cleaning build artifacts...$(RESET)\n"
	./mvnw clean

##@ Docker
docker-build: ## Build Docker image
	@printf "$(BLUE)🐳 Building Docker image...$(RESET)\n"
	docker-compose build

docker-up: env-check ## Start application with Docker Compose
	@printf "$(BLUE)🐳 Starting application with Docker Compose...$(RESET)\n"
	docker-compose up

docker-down: ## Stop Docker containers
	@printf "$(BLUE)🐳 Stopping Docker containers...$(RESET)\n"
	docker-compose down

docker-logs: ## View Docker container logs
	@printf "$(BLUE)🐳 Viewing Docker logs...$(RESET)\n"
	docker-compose logs -f

docker-restart: ## Restart Docker containers
	@printf "$(BLUE)🐳 Restarting Docker containers...$(RESET)\n"
	docker-compose restart

docker-clean: ## Remove Docker containers, images and volumes
	@printf "$(BLUE)🐳 Cleaning Docker resources...$(RESET)\n"
	docker-compose down -v --rmi all
	@printf "$(GREEN)✅ Docker resources cleaned$(RESET)\n"

docker-shell: ## Open a shell in the running container
	@printf "$(BLUE)🐳 Opening shell in container...$(RESET)\n"
	docker-compose exec roa2-companion sh

##@ Utilities
open-docs: ## Opens OpenAPI docs in browser
	@printf "$(BLUE)🌐 Opening OpenAPI documentation...$(RESET)\n"
	@xdg-open http://localhost:8080/swagger-ui.html || open http://localhost:8080/swagger-ui.html

deps: ## Show dependency tree
	@printf "$(BLUE)📊 Showing dependency tree...$(RESET)\n"
	./mvnw dependency:tree

deps-check: ## Check for dependency updates
	@printf "$(BLUE)🔍 Checking for dependency updates...$(RESET)\n"
	./mvnw versions:display-dependency-updates

info: ## Show project information
	@printf "$(BLUE)📋 Project Information$(RESET)\n"
	@echo "Name: Rivals of Aether II Companion"
	@echo "Version: $$(./mvnw help:evaluate -Dexpression=project.version -q -DforceStdout)"
	@echo "Java Version: $$(./mvnw help:evaluate -Dexpression=java.version -q -DforceStdout)"
	@echo "Kotlin Version: $$(./mvnw help:evaluate -Dexpression=kotlin.version -q -DforceStdout)"
	@echo "Spring Boot Version: $$(./mvnw help:evaluate -Dexpression=project.parent.version -q -DforceStdout)"
