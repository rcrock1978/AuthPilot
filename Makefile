.SHELLFLAGS := -eu -o pipefail
.DEFAULT_GOAL := help

COMPOSE := docker compose -f infra/docker-compose.yml

.PHONY: help
help: ## Show available targets
	@awk 'BEGIN {FS = ":.*?## "} /^[a-zA-Z_-]+:.*?## / {printf "  \033[36m%-30s\033[0m %s\n", $$1, $$2}' $(MAKEFILE_LIST)

.PHONY: quickstart-up
quickstart-up: ## Bring up the local dev stack (Postgres, Redis, Service Bus, clearinghouse stub, mailcatcher)
	$(COMPOSE) up -d
	@echo "Waiting for services to be healthy..."
	@$(COMPOSE) ps

.PHONY: quickstart-down
quickstart-down: ## Tear down the local dev stack
	$(COMPOSE) down -v

.PHONY: db-migrate
db-migrate: ## Run Flyway migrations
	cd backend && mvn -B flyway:migrate \
		-Dflyway.url=jdbc:postgresql://localhost:5432/authpilot \
		-Dflyway.user=authpilot \
		-Dflyway.password=authpilot

.PHONY: db-seed
db-seed: db-migrate ## Apply migrations + load seed data
	cd backend && mvn -B exec:java -Dexec.mainClass=com.authpilot.shared.bootstrap.SeedRunner

.PHONY: quickstart-seed
quickstart-seed: db-seed ## Alias for db-seed

.PHONY: quickstart-load-rules
quickstart-load-rules: ## Load fixture payer rules
	cd backend && mvn -B exec:java -Dexec.mainClass=com.authpilot.pa_payer_rules.bootstrap.RuleFixtureLoader

.PHONY: quickstart-token
quickstart-token: ## Print a dev JWT for a seeded user
	@cd backend && mvn -B exec:java -Dexec.mainClass=com.authpilot.shared.bootstrap.DevTokenIssuer -Dexec.args="$(SCOPE) $(TENANT)"

.PHONY: backend-test
backend-test: ## Run backend unit + integration tests
	cd backend && mvn -B test

.PHONY: backend-build
backend-build: ## Build backend jar
	cd backend && mvn -B -DskipTests package

.PHONY: ai-test
ai-test: ## Run AI service tests + Ragas evals
	cd ai-service && pytest tests/ -v

.PHONY: frontend-lint
frontend-lint: ## Lint frontend
	cd frontend && npm run lint

.PHONY: frontend-test
frontend-test: ## Run Playwright E2E tests
	cd frontend && npx playwright test

.PHONY: quality-gates
quality-gates: backend-test ai-test frontend-lint frontend-test ## Run all quality gates (CI equivalent)
	@echo "All quality gates passed."

.PHONY: clearinghouse-decide
clearinghouse-decide: ## Drive the stub clearinghouse to a decision
	@curl -sS -X POST http://localhost:8088/decisions \
		-H "Content-Type: application/json" \
		-d '{"pa_id":"$(PA_ID)","status":"$(STATUS)","reason":"$(REASON)","source":"$(SOURCE)"}'

.PHONY: rule-change-ingest
rule-change-ingest: ## Trigger a payer rule change ingest
	@cd backend && mvn -B exec:java -Dexec.mainClass=com.authpilot.pa_payer_rules.bootstrap.RuleChangeIngestor -Dexec.args="$(RULE_ID) $(RISK)"

.PHONY: sla-warn
sla-warn: ## Force an SLA warning for a PA
	@cd backend && mvn -B exec:java -Dexec.mainClass=com.authpilot.pa_submission_tracking.bootstrap.SlaWarnTrigger -Dexec.args="$(PA_ID)"

.PHONY: worklist-stream
worklist-stream: ## Tail the worklist SSE stream
	@curl -N -H "Authorization: Bearer $(TOKEN)" http://localhost:8080/v1/worklist/stream

.PHONY: mailcatcher-list
mailcatcher-list: ## List messages in mailcatcher
	@curl -sS http://localhost:1080/messages

.PHONY: eval-narrative
eval-narrative: ## Score a narrative draft via Ragas
	@cd ai-service && python -m evals.eval_narrative $(NARRATIVE_ID)

.PHONY: eval-appeal
eval-appeal: ## Score an appeal draft via Ragas
	@cd ai-service && python -m evals.eval_appeal $(APPEAL_ID)
