# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Repository status

- This directory is not currently a git repository, so workflows that depend on git history, branches, or worktrees are not available.
- The project has a full-stack implementation: Spring Boot 3 backend under `backend/`, Vue 3 + Element Plus frontend under `frontend/`.
- `.omc/state/` contains Claude/OMC session state, not application source code.

## Commands

### Backend (from repo root)
- Build: `mvn -f backend/pom.xml compile`
- Test all: `mvn -f backend/pom.xml -Dspring.profiles.active=test test`
- Test single class: `mvn -f backend/pom.xml -Dspring.profiles.active=test -Dtest=ClassName test`
- Run: `mvn -f backend/pom.xml spring-boot:run`

### Frontend (from repo root)
- Install: `cd frontend && npm install`
- Dev server: `cd frontend && npm run dev`
- Build: `cd frontend && npm run build`
- Test: `cd frontend && npm run test`

### Prerequisites
- JDK 17+, Maven 3.9+
- Node 18+, npm 9+
- MySQL 8 running locally on port 3306
- Database: `prompt_factory` (auto-created by schema.sql), test DB: `prompt_factory_test`
- MySQL user: root / password: 1234 (see application.yml / application-test.yml)

## Architecture

### Backend — Spring Boot 3 + MyBatis + MySQL

**Package structure:** `com.tishicigongchang.promptfactory`

| Package | Responsibility |
|---------|---------------|
| `auth` | JWT token service, auth filter, register/login endpoints, DTOs |
| `user` | UserAccount record, UserMapper |
| `optimize` | OptimizeController, PromptOptimizationService, DTOs, ProviderTarget enum |
| `optimize.engine` | Analyze → Plan → Rewrite → Polish pipeline with provider adapters |
| `history` | PromptHistoryRecord, PromptHistoryMapper, HistoryService, HistoryController |
| `config` | SecurityConfig (CORS, JWT filter chain) |
| `common` | ApiError, ApiExceptionHandler |

**Key patterns:**
- All domain objects are Java records — MyBatis cannot backfill generated keys into records. After insert, re-read by natural key (username / latest-by-userId) instead of using `useGeneratedKeys`.
- `@MapperScan` is scoped to `user` and `history` packages only — broader scanning accidentally registers optimization engine interfaces as MyBatis beans.
- `SecurityConfig` uses `@Value` with `String` (not `List<String>`) for CORS origins — Spring cannot inject YAML lists into `List<String>` via `@Value`.
- Optimization pipeline: `PromptAnalyzer → PromptPlanner → PromptRewriter → PromptPolisher`, each stage wrapped in try/catch with degraded fallbacks.
- Provider adaptation: `ProviderAdapterFactory` routes `ProviderTarget` (CLAUDE/GPT/GEMINI) to per-provider adapters that inject model-specific role/format/constraint advice into the rewritten prompt.
- Tests use `@ActiveProfiles("test")` against local MySQL (`prompt_factory_test`), not Docker/Testcontainers or H2.

### Frontend — Vue 3 + Element Plus + Vite

- `src/api.js` — axios instance with JWT Bearer interceptor and 401 redirect
- `src/router/index.js` — routes with `requiresAuth` meta guard
- `src/views/LoginView.vue` — register/login toggle form
- `src/views/OptimizeView.vue` — raw prompt + context + provider selection → one-click optimize
- `src/views/HistoryView.vue` — table list with detail dialog
- `src/components/AppShell.vue` — header nav with username + logout

### API contract

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/register` | No | Returns `{token, username}` |
| POST | `/api/auth/login` | No | Returns `{token, username}` |
| POST | `/api/optimize` | JWT | Body: `{rawPrompt, contextNote, targetProvider}` → `{requestId, finalPrompt, targetProvider, status}` |
| GET | `/api/history` | JWT | Returns `[{id, userId, targetProvider, finalPrompt, createdAt}]` |
| GET | `/api/history/{id}` | JWT | Returns single record, 400 if not owner |

### Design docs
- `docs/superpowers/specs/2026-04-28-prompt-factory-design.md` — V1 product spec
- `docs/superpowers/plans/2026-04-28-prompt-factory-v1.md` — implementation plan
