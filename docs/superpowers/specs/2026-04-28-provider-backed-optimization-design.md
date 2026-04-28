# Provider-backed Prompt Optimization Design

> Status: Drafted for review
> Date: 2026-04-28
> Scope: Make optimize requests call the selected real model provider from backend configuration, and fail explicitly when provider configuration or remote calls are invalid.

## Problem statement

The current optimize flow gives the impression that model-specific optimization is working, but the actual runtime behavior is inconsistent:

- The frontend optimize request only sends `rawPrompt`, `contextNote`, and `targetProvider`.
- The backend request DTO only accepts those same three fields.
- `DefaultPromptRewriter` only attempts a real remote model call when `targetProvider == GPT`.
- `CLAUDE` and `GEMINI` always return the local fallback prompt instead of calling a real model.
- When the GPT remote call fails, the backend silently falls back to a local template, which looks like success to the user.

This creates a false-success path: users think the selected model was used even when no remote provider call happened.

## Confirmed decisions

1. Configuration source: backend-managed configuration only.
   - Provider credentials and endpoints come from `application.yml` and environment variables.
   - The frontend does not send API keys or base URLs.
2. Delivery scope: minimal fix rather than broad refactor.
   - Keep the current optimize request contract unchanged.
   - Fix the provider invocation path so the selected provider is actually used.
3. Failure behavior: explicit failure, no silent fallback.
   - If the selected provider is misconfigured, unreachable, or returns an upstream error, the request should fail visibly.
   - The system should not produce a template-based "success" result in those cases.

## Goals

- Make `targetProvider` control a real provider call for Claude, GPT, and Gemini.
- Read provider credentials and endpoint configuration only from backend configuration.
- Preserve the existing frontend optimize form and request payload.
- Return clear errors to the frontend when the chosen provider cannot be used.
- Add focused tests that prove provider routing and failure behavior.

## Non-goals

- No user-specific API key management.
- No frontend settings form for API key or base URL.
- No database schema change.
- No history schema change.
- No broader redesign of the optimization pipeline beyond what is needed for provider-backed execution.

## Current-state evidence

### Frontend

- `frontend/src/views/OptimizeView.vue` only captures:
  - `rawPrompt`
  - `contextNote`
  - `targetProvider`
- `frontend/src/api.js` posts only those three fields to `/optimize`.

### Backend request contract

- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeRequest.java` only contains:
  - `rawPrompt`
  - `contextNote`
  - `targetProvider`

### Backend provider execution

- `DefaultPromptRewriter` contains a hardcoded GPT-only remote path.
- Claude and Gemini never call real provider clients.
- GPT remote call exceptions are caught and converted into fallback output instead of surfacing a failure.

## Target design

### 1. Separate provider prompt adaptation from provider transport

Keep the existing `ProviderAdapter` layer responsible for prompt-shaping advice such as:

- system-role guidance
- output-format guidance
- constraint-style guidance

Add a new provider transport boundary dedicated to real remote execution.

Recommended structure:

- `LlmRewriteClient` interface
- `ClaudeRewriteClient`
- `GptRewriteClient`
- `GeminiRewriteClient`
- `LlmRewriteClientFactory`

Responsibilities:

- `ProviderAdapter`: tells the system how to shape a prompt for a target provider.
- `LlmRewriteClient`: actually sends the shaped prompt to the selected upstream model service.

This keeps prompt strategy and network transport clearly separated.

### 2. Route by selected provider in `DefaultPromptRewriter`

`DefaultPromptRewriter` should stop hardcoding `GPT` as the only remote-backed path.

New flow:

1. Build the system prompt from the optimization plan and provider adapter.
2. Build the user prompt from raw prompt, context note, and selected provider.
3. Resolve the matching `LlmRewriteClient` from `targetProvider`.
4. Execute the remote rewrite request through that client.
5. Return the remote result to the remaining optimization pipeline.

Important behavior change:

- Remove the catch-and-fallback behavior around remote rewrite execution.
- If the provider client fails, let that failure propagate as an application error.

### 3. Provider-specific configuration sources

#### Claude

Read from backend config:

- `app.llm.claude.api-key`
- `app.llm.claude.model`
- optional provider-specific base URL only if the implementation needs one

#### GPT

Read from backend config:

- `app.llm.gpt.api-key`
- `app.llm.gpt.base-url`
- `app.llm.gpt.model`

#### Gemini

Read from backend config:

- `app.llm.gemini.api-key`
- `app.llm.gemini.model`
- optional provider-specific base URL only if the implementation needs one

Configuration rules:

- Missing required credentials must fail at client construction or first client use with a clear message.
- Provider-specific URLs should not silently default to unrelated services.
- Unsafe or misleading hardcoded defaults should be removed.

### 4. Error handling model

The selected provider request must fail explicitly in these cases:

- required API key missing
- required base URL missing for providers that need it
- upstream authentication failure
- upstream 4xx or 5xx response
- remote response empty or unparsable

User-visible behavior:

- the frontend optimize page should show the returned backend error message
- the request should not appear successful when the chosen provider was not actually called successfully

Backend behavior:

- provider clients throw meaningful exceptions
- global exception handling converts them into clear API errors
- `PromptOptimizationService` should not save history when optimization fails before a valid final prompt is produced

### 5. Keep request contract unchanged

No request DTO change is needed for this iteration.

The request remains:

- `rawPrompt`
- `contextNote`
- `targetProvider`

This keeps the frontend stable while fixing the backend behavior that actually determines whether the selected model is used.

## Data flow after the change

1. User selects Claude, GPT, or Gemini in the existing frontend form.
2. Frontend sends `rawPrompt`, `contextNote`, and `targetProvider` to `/api/optimize`.
3. Backend analyzes and plans the optimization as it does now.
4. `DefaultPromptRewriter` builds provider-shaped prompts.
5. `LlmRewriteClientFactory` resolves the concrete client for the selected provider.
6. The concrete client uses backend configuration to call the real upstream model.
7. On success, the optimized prompt continues through polish and gets saved to history.
8. On failure, the request returns a clear error and no fake success result is produced.

## Implementation impact by component

### `frontend/src/views/OptimizeView.vue`

- No functional scope increase.
- Keep the current form.
- Continue displaying backend error messages on optimize failure.

### `frontend/src/api.js`

- No request payload change.
- Keep the current optimize API call shape.

### `OptimizeRequest`

- No field change.

### `DefaultPromptRewriter`

- Replace GPT-only remote execution logic with provider-agnostic client resolution.
- Remove silent fallback on remote execution failure.

### Provider client layer

- Introduce provider-specific clients for Claude, GPT, and Gemini.
- Share common request-building helpers only where it reduces duplication without hiding provider differences.

### Global error handling

- Ensure upstream provider failures become useful API error responses.

## Testing strategy

Add targeted backend tests for:

1. provider routing
   - `CLAUDE` selects the Claude client
   - `GPT` selects the GPT client
   - `GEMINI` selects the Gemini client

2. configuration validation
   - missing provider credentials produces explicit failure
   - invalid provider base URL configuration fails clearly where applicable

3. remote failure behavior
   - upstream error does not silently return a fallback prompt
   - failure prevents a history record from being stored

4. success path preservation
   - a successful provider call still returns `OptimizeResponse`
   - successful results still persist to history

Frontend verification for this scope:

- confirm the optimize page still submits the same payload
- confirm backend error messages are shown to the user when provider execution fails

## Security and config hygiene

- Remove committed secrets or suspicious hardcoded API credentials from application config.
- Prefer environment variables for secrets in runtime environments.
- Keep example defaults non-functional unless they are safe placeholders.
- Avoid shipping a default base URL that points to an unexpected third-party host.

## Risks and mitigations

### Risk: Provider APIs differ significantly

Mitigation:
- isolate each provider behind its own client implementation
- keep the shared interface minimal: rewrite one system prompt and one user prompt into output text

### Risk: Existing fallback behavior may have masked upstream instability

Mitigation:
- explicit failure is an intended product correction for this iteration
- surface the real provider error instead of pretending success

### Risk: Over-refactoring the pipeline

Mitigation:
- keep the existing analysis, planning, polish, request DTO, and persistence flow intact
- only change the provider execution seam and failure behavior needed for correctness

## Acceptance criteria

The change is complete when all of the following are true:

- selecting Claude actually calls the Claude provider using backend configuration
- selecting GPT actually calls the GPT provider using backend configuration
- selecting Gemini actually calls the Gemini provider using backend configuration
- missing or invalid provider config produces an explicit optimize failure
- remote provider failures do not return a local fallback result
- successful optimize requests still return a final prompt and persist history
- frontend payload remains unchanged

## Open implementation note

This design intentionally does not choose a single shared HTTP abstraction for all providers. During implementation, the code should prefer the lightest approach that keeps provider differences explicit and maintainable. The fix should stay focused on correctness rather than introducing an unnecessary platform layer.
