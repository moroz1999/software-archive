# Everyday commands of the project; `make` alone lists them.
# The backend runs on the host through the Maven wrapper, the frontend inside its container (it owns node_modules).

MVNW := cd backend && ./mvnw

# The OpenAI key of the AI assistant, from the git-ignored .env, for the backend run here (docs/local-dev.md).
-include .env
export OPENAI_API_KEY
FRONTEND := docker compose exec frontend npm run

.DEFAULT_GOAL := help
.PHONY: help up down wsl-up run run-fixtures reindex clean format test verify api-types check test-front lint typecheck build

help: ## List the commands
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "} {printf "  \033[36m%-14s\033[0m %s\n", $$1, $$2}'

# Infrastructure

up: ## Start postgres, typesense and the frontend dev server
	docker compose up -d

down: ## Stop the containers
	docker compose down

wsl-up: ## Point the frontend /api proxy at a backend inside WSL, then start the containers
	./scripts/wsl-api-target.sh
	docker compose up -d

# Backend

run: ## Run the backend (applies migrations)
	$(MVNW) spring-boot:run

run-fixtures: ## Run the backend with the fixture data set; cleans the build so no stale fixture is applied
	$(MVNW) clean spring-boot:run -Dspring-boot.run.profiles=fixtures

reindex: ## Run the backend, building the search collections anew from the database on start
	$(MVNW) spring-boot:run -Dspring-boot.run.arguments=--search.rebuild=true

clean: ## Clean the backend build
	$(MVNW) clean

format: ## Format the backend Java sources (every backend build does it too)
	$(MVNW) spotless:apply

test: ## Backend unit tests
	$(MVNW) test

verify: ## Backend unit and integration tests (Testcontainers)
	$(MVNW) verify

api-types: ## Write the OpenAPI documents (into the frontend, and of the public API into backend/public-api) and generate the frontend types
	$(MVNW) -q test-compile failsafe:integration-test failsafe:verify -Dit.test=OpenApiContractIT,PublicApiContractIT -Dopenapi.write=true
	$(FRONTEND) api:types

# Frontend

check: ## Frontend: types, ESLint, Stylelint, Steiger and tests
	$(FRONTEND) check

test-front: ## Frontend tests
	$(FRONTEND) test

lint: ## Frontend ESLint, Stylelint and Steiger
	$(FRONTEND) lint
	$(FRONTEND) lint:css
	$(FRONTEND) lint:fsd

typecheck: ## Frontend types
	$(FRONTEND) typecheck

build: ## Frontend production build
	$(FRONTEND) build
