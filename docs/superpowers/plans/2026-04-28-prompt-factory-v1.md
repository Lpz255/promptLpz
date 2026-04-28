# Prompt Factory V1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Prompt Factory V1 web app with Spring Boot 3 + Vue 3 so authenticated users can optimize a prompt for Claude/GPT/Gemini, receive a single final optimized prompt, and review lightweight history records.

**Architecture:** Use a split-repo layout with `backend/` for Spring Boot and `frontend/` for Vue 3 + Element Plus. The backend owns JWT auth, MyBatis persistence, optimization orchestration, the unified Analyze → Plan → Rewrite → Polish pipeline, and provider-specific adaptation. The frontend owns a three-page flow: auth, optimize, and history.

**Tech Stack:** Spring Boot 3, JDK 17, Maven, Spring Security, JWT, MyBatis, MySQL 8, Vue 3, Vite, Element Plus, Vue Router, Axios, Vitest, JUnit 5, MockMvc, Testcontainers MySQL 8

---

## File Structure Map

### Backend (`backend/`)

- `backend/pom.xml` — Maven project, Spring Boot dependencies, MyBatis, JWT, tests.
- `backend/src/main/java/com/tishicigongchang/promptfactory/PromptFactoryApplication.java` — Spring Boot entrypoint.
- `backend/src/main/java/com/tishicigongchang/promptfactory/config/SecurityConfig.java` — Spring Security + JWT + CORS.
- `backend/src/main/java/com/tishicigongchang/promptfactory/config/WebConfig.java` — MVC-level configuration if needed later.
- `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiError.java` — normalized API error payload.
- `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java` — controller advice.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthController.java` — register/login endpoints.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthService.java` — auth use cases.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtTokenService.java` — token generation/validation.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtAuthenticationFilter.java` — request auth filter.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/RegisterRequest.java` — registration request DTO.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/LoginRequest.java` — login request DTO.
- `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/AuthResponse.java` — auth response DTO.
- `backend/src/main/java/com/tishicigongchang/promptfactory/user/UserAccount.java` — user entity.
- `backend/src/main/java/com/tishicigongchang/promptfactory/user/UserMapper.java` — user MyBatis mapper interface.
- `backend/src/main/resources/mapper/UserMapper.xml` — user SQL.
- `backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryRecord.java` — history entity.
- `backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryMapper.java` — history mapper interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java` — history list/detail endpoints.
- `backend/src/main/resources/mapper/PromptHistoryMapper.xml` — history SQL.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/ProviderTarget.java` — Claude/GPT/Gemini enum.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeRequest.java` — optimize request DTO.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeResponse.java` — optimize response DTO.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/OptimizeController.java` — optimize API.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java` — orchestration layer for optimize + save history.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationAnalysis.java` — internal analysis object.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationPlan.java` — internal plan object.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationEngine.java` — pipeline interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngine.java` — pipeline implementation.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptAnalyzer.java` — analyzer interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPlanner.java` — planner interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptRewriter.java` — rewriter interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPolisher.java` — polisher interface.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java` — default analyzer.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPlanner.java` — default planner.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java` — default rewriter.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPolisher.java` — default polisher.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapter.java` — provider adaptation contract.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ClaudeProviderAdapter.java` — Claude adaptation.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GptProviderAdapter.java` — GPT adaptation.
- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GeminiProviderAdapter.java` — Gemini adaptation.
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/ProviderClient.java` — text-generation client contract.
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/ClaudeClient.java` — Claude HTTP client.
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/GptClient.java` — OpenAI HTTP client.
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/GeminiClient.java` — Gemini HTTP client.
- `backend/src/main/resources/application.yml` — runtime config.
- `backend/src/main/resources/application-test.yml` — test config.
- `backend/src/main/resources/schema.sql` — `users` + `prompt_history` schema.
- `backend/src/test/java/com/tishicigongchang/promptfactory/ApplicationBootstrapTest.java` — app boot smoke test.
- `backend/src/test/java/com/tishicigongchang/promptfactory/auth/AuthControllerTest.java` — auth controller tests.
- `backend/src/test/java/com/tishicigongchang/promptfactory/user/UserMapperTest.java` — mapper tests.
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java` — optimize controller tests.
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngineTest.java` — pipeline + fallback tests.
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapterRoutingTest.java` — provider routing tests.
- `backend/src/test/java/com/tishicigongchang/promptfactory/history/HistoryControllerTest.java` — history API tests.

### Frontend (`frontend/`)

- `frontend/package.json` — Vite scripts + frontend dependencies.
- `frontend/vite.config.js` — Vue/Vitest config.
- `frontend/index.html` — Vite entry.
- `frontend/src/main.js` — app bootstrap.
- `frontend/src/App.vue` — root shell.
- `frontend/src/router/index.js` — routes + auth guards.
- `frontend/src/styles.css` — base styles.
- `frontend/src/api/http.js` — Axios instance + auth header injection.
- `frontend/src/api/auth.js` — auth requests.
- `frontend/src/api/optimize.js` — optimize request wrapper.
- `frontend/src/api/history.js` — history requests.
- `frontend/src/composables/useAuth.js` — auth state + localStorage token handling.
- `frontend/src/components/AppShell.vue` — nav shell.
- `frontend/src/views/LoginView.vue` — login/register page.
- `frontend/src/views/OptimizeView.vue` — optimize form + result page.
- `frontend/src/views/HistoryView.vue` — history list/detail page.
- `frontend/src/tests/LoginView.spec.js` — auth view tests.
- `frontend/src/tests/OptimizeView.spec.js` — optimize flow tests.
- `frontend/src/tests/HistoryView.spec.js` — history page tests.
- `frontend/src/tests/router.spec.js` — router guard tests.

### Working conventions for execution

- The current directory is **not** a git repository. If commit checkpoints are desired, run `git init` before Task 1. Otherwise, use patch checkpoints after each task.
- Keep backend and frontend executable independently:
  - Backend dev: `mvn -f backend/pom.xml spring-boot:run`
  - Frontend dev: `npm --prefix frontend run dev`
- Use TDD: write the failing test first, run it, implement the minimum, rerun, then checkpoint.

---

### Task 1: Scaffold the backend Spring Boot service

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/PromptFactoryApplication.java`
- Create: `backend/src/main/resources/application.yml`
- Create: `backend/src/main/resources/application-test.yml`
- Create: `backend/src/test/java/com/tishicigongchang/promptfactory/ApplicationBootstrapTest.java`

- [ ] **Step 1: Write the failing backend bootstrap test**

```java
package com.tishicigongchang.promptfactory;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ApplicationBootstrapTest {

    @Test
    void contextLoads() {
    }
}
```

- [ ] **Step 2: Run the backend test to verify it fails because the project does not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=ApplicationBootstrapTest test`
Expected: FAIL with “POM file backend/pom.xml specified with the -f/--file command line argument does not exist”.

- [ ] **Step 3: Create the backend Maven project and application entrypoint**

`backend/pom.xml`
```xml
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.3.0</version>
    <relativePath/>
  </parent>

  <groupId>com.tishicigongchang</groupId>
  <artifactId>prompt-factory-backend</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <name>prompt-factory-backend</name>

  <properties>
    <java.version>17</java.version>
    <mybatis-spring-boot.version>3.0.3</mybatis-spring-boot.version>
    <jjwt.version>0.12.5</jjwt.version>
    <testcontainers.version>1.19.8</testcontainers.version>
  </properties>

  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webflux</artifactId>
    </dependency>
    <dependency>
      <groupId>org.mybatis.spring.boot</groupId>
      <artifactId>mybatis-spring-boot-starter</artifactId>
      <version>${mybatis-spring-boot.version}</version>
    </dependency>
    <dependency>
      <groupId>com.mysql</groupId>
      <artifactId>mysql-connector-j</artifactId>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-api</artifactId>
      <version>${jjwt.version}</version>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-impl</artifactId>
      <version>${jjwt.version}</version>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-jackson</artifactId>
      <version>${jjwt.version}</version>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-test</artifactId>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>org.springframework.security</groupId>
      <artifactId>spring-security-test</artifactId>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>junit-jupiter</artifactId>
      <version>${testcontainers.version}</version>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>mysql</artifactId>
      <version>${testcontainers.version}</version>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

`backend/src/main/java/com/tishicigongchang/promptfactory/PromptFactoryApplication.java`
```java
package com.tishicigongchang.promptfactory;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.tishicigongchang.promptfactory")
@SpringBootApplication
public class PromptFactoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(PromptFactoryApplication.class, args);
    }
}
```

`backend/src/main/resources/application.yml`
```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/prompt_factory?useSSL=false&serverTimezone=UTC&characterEncoding=utf8
    username: root
    password: root
    driver-class-name: com.mysql.cj.jdbc.Driver
  sql:
    init:
      mode: always
  jackson:
    default-property-inclusion: non_null

mybatis:
  type-aliases-package: com.tishicigongchang.promptfactory
  mapper-locations: classpath:mapper/*.xml
  configuration:
    map-underscore-to-camel-case: true

app:
  jwt:
    issuer: prompt-factory
    secret: change-this-to-a-32-byte-secret-key
    access-token-minutes: 120
  cors:
    allowed-origins:
      - http://localhost:5173
  llm:
    claude:
      api-key: ${CLAUDE_API_KEY:}
      model: claude-3-5-sonnet-20241022
    gpt:
      api-key: ${OPENAI_API_KEY:}
      model: gpt-4.1
    gemini:
      api-key: ${GEMINI_API_KEY:}
      model: gemini-2.5-pro
```

`backend/src/main/resources/application-test.yml`
```yaml
spring:
  datasource:
    url: jdbc:tc:mysql:8.0.36:///prompt_factory_test
    driver-class-name: org.testcontainers.jdbc.ContainerDatabaseDriver
  sql:
    init:
      mode: always

app:
  jwt:
    issuer: prompt-factory-test
    secret: 12345678901234567890123456789012
    access-token-minutes: 60
  cors:
    allowed-origins:
      - http://localhost:5173
```

- [ ] **Step 4: Run the backend bootstrap test and make sure it passes**

Run: `mvn -f backend/pom.xml -Dtest=ApplicationBootstrapTest test`
Expected: PASS with `Tests run: 1, Failures: 0`.

- [ ] **Step 5: Checkpoint the scaffold**

Run (if git has been initialized): `git add backend/pom.xml backend/src/main/java/com/tishicigongchang/promptfactory/PromptFactoryApplication.java backend/src/main/resources/application.yml backend/src/main/resources/application-test.yml backend/src/test/java/com/tishicigongchang/promptfactory/ApplicationBootstrapTest.java && git commit -m "feat: scaffold Spring Boot backend"`
Expected: one checkpoint commit. If git is unavailable, save the diff before continuing.

---

### Task 2: Scaffold the Vue 3 + Element Plus frontend shell

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.js`
- Create: `frontend/index.html`
- Create: `frontend/src/main.js`
- Create: `frontend/src/App.vue`
- Create: `frontend/src/router/index.js`
- Create: `frontend/src/components/AppShell.vue`
- Create: `frontend/src/views/LoginView.vue`
- Create: `frontend/src/views/OptimizeView.vue`
- Create: `frontend/src/views/HistoryView.vue`
- Create: `frontend/src/styles.css`
- Create: `frontend/src/tests/router.spec.js`

- [ ] **Step 1: Write the failing router-guard shell test**

`frontend/src/tests/router.spec.js`
```js
import { describe, it, expect } from 'vitest'
import { router } from '../router'

describe('router shell', () => {
  it('contains login, optimize, and history routes', () => {
    const names = router.getRoutes().map(route => route.name)
    expect(names).toContain('login')
    expect(names).toContain('optimize')
    expect(names).toContain('history')
  })
})
```

- [ ] **Step 2: Run the frontend test to verify it fails because the app does not exist yet**

Run: `npm --prefix frontend run test -- router.spec.js`
Expected: FAIL with “Could not read package.json” or “missing script: test”.

- [ ] **Step 3: Create the frontend shell with Vue Router and Element Plus**

`frontend/package.json`
```json
{
  "name": "prompt-factory-frontend",
  "private": true,
  "version": "0.0.1",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "test": "vitest run"
  },
  "dependencies": {
    "axios": "^1.7.2",
    "element-plus": "^2.7.3",
    "vue": "^3.4.27",
    "vue-router": "^4.3.2"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.0.5",
    "@vue/test-utils": "^2.4.6",
    "jsdom": "^24.1.0",
    "vite": "^5.2.12",
    "vitest": "^1.6.0"
  }
}
```

`frontend/vite.config.js`
```js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  test: {
    environment: 'jsdom'
  }
})
```

`frontend/src/router/index.js`
```js
import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import OptimizeView from '../views/OptimizeView.vue'
import HistoryView from '../views/HistoryView.vue'

const routes = [
  { path: '/login', name: 'login', component: LoginView },
  { path: '/', redirect: '/optimize' },
  { path: '/optimize', name: 'optimize', component: OptimizeView, meta: { requiresAuth: true } },
  { path: '/history', name: 'history', component: HistoryView, meta: { requiresAuth: true } }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})
```

`frontend/src/components/AppShell.vue`
```vue
<template>
  <div class="app-shell">
    <header class="app-shell__header">
      <h1>提示词优化工厂</h1>
      <nav>
        <RouterLink to="/optimize">优化</RouterLink>
        <RouterLink to="/history">历史</RouterLink>
      </nav>
    </header>
    <main class="app-shell__main">
      <slot />
    </main>
  </div>
</template>
```

`frontend/src/views/LoginView.vue`
```vue
<template>
  <section>
    <h2>登录</h2>
    <p>认证表单会在后续任务中实现。</p>
  </section>
</template>
```

`frontend/src/views/OptimizeView.vue`
```vue
<template>
  <AppShell>
    <section>
      <h2>一键优化</h2>
      <p>优化表单会在后续任务中实现。</p>
    </section>
  </AppShell>
</template>

<script setup>
import AppShell from '../components/AppShell.vue'
</script>
```

`frontend/src/views/HistoryView.vue`
```vue
<template>
  <AppShell>
    <section>
      <h2>历史记录</h2>
      <p>历史列表会在后续任务中实现。</p>
    </section>
  </AppShell>
</template>

<script setup>
import AppShell from '../components/AppShell.vue'
</script>
```

`frontend/src/App.vue`
```vue
<template>
  <RouterView />
</template>
```

`frontend/src/main.js`
```js
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles.css'
import App from './App.vue'
import { router } from './router'

createApp(App)
  .use(ElementPlus)
  .use(router)
  .mount('#app')
```

`frontend/src/styles.css`
```css
body {
  margin: 0;
  font-family: Inter, system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
  background: #f5f7fa;
  color: #1f2937;
}

.app-shell__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: white;
  border-bottom: 1px solid #e5e7eb;
}

.app-shell__main {
  max-width: 960px;
  margin: 0 auto;
  padding: 24px;
}
```

- [ ] **Step 4: Install frontend dependencies and run the shell test**

Run: `npm --prefix frontend install && npm --prefix frontend run test -- router.spec.js`
Expected: PASS with one passing test.

- [ ] **Step 5: Build the frontend shell once**

Run: `npm --prefix frontend run build`
Expected: PASS with a generated `dist/` directory.

---

### Task 3: Implement backend auth persistence and JWT authentication

**Files:**
- Create: `backend/src/main/resources/schema.sql`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/user/UserAccount.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/user/UserMapper.java`
- Create: `backend/src/main/resources/mapper/UserMapper.xml`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/RegisterRequest.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/LoginRequest.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/AuthResponse.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthService.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthController.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtTokenService.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtAuthenticationFilter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/config/SecurityConfig.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/user/UserMapperTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/auth/AuthControllerTest.java`

- [ ] **Step 1: Write the failing MyBatis mapper and auth controller tests**

`backend/src/test/java/com/tishicigongchang/promptfactory/user/UserMapperTest.java`
```java
package com.tishicigongchang.promptfactory.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;

@MybatisTest
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Test
    void insertsAndReadsUserByUsername() {
        UserAccount user = new UserAccount(null, "alice", "hash-value");
        userMapper.insert(user);

        UserAccount found = userMapper.findByUsername("alice");
        assertThat(found).isNotNull();
        assertThat(found.username()).isEqualTo("alice");
    }
}
```

`backend/src/test/java/com/tishicigongchang/promptfactory/auth/AuthControllerTest.java`
```java
package com.tishicigongchang.promptfactory.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registersAndLogsInUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"alice","password":"Secret123!"}
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").exists());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"alice","password":"Secret123!"}
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").exists());
    }
}
```

- [ ] **Step 2: Run the auth tests to verify they fail because the schema and auth classes do not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=UserMapperTest,AuthControllerTest test`
Expected: FAIL with missing table/class/bean errors.

- [ ] **Step 3: Create the schema, mapper, DTOs, JWT service, and auth controller**

`backend/src/main/resources/schema.sql`
```sql
create table if not exists users (
  id bigint primary key auto_increment,
  username varchar(64) not null unique,
  password_hash varchar(255) not null,
  created_at timestamp not null default current_timestamp
);

create table if not exists prompt_history (
  id bigint primary key auto_increment,
  user_id bigint not null,
  target_provider varchar(32) not null,
  final_prompt longtext not null,
  created_at timestamp not null default current_timestamp,
  constraint fk_prompt_history_user foreign key (user_id) references users(id)
);
```

`backend/src/main/java/com/tishicigongchang/promptfactory/user/UserAccount.java`
```java
package com.tishicigongchang.promptfactory.user;

public record UserAccount(Long id, String username, String passwordHash) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/user/UserMapper.java`
```java
package com.tishicigongchang.promptfactory.user;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {
    void insert(UserAccount user);
    UserAccount findByUsername(String username);
    UserAccount findById(Long id);
}
```

`backend/src/main/resources/mapper/UserMapper.xml`
```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.tishicigongchang.promptfactory.user.UserMapper">
  <insert id="insert" parameterType="com.tishicigongchang.promptfactory.user.UserAccount" useGeneratedKeys="true" keyProperty="id">
    insert into users (username, password_hash)
    values (#{username}, #{passwordHash})
  </insert>

  <select id="findByUsername" resultType="com.tishicigongchang.promptfactory.user.UserAccount">
    select id, username, password_hash as passwordHash
    from users
    where username = #{username}
  </select>

  <select id="findById" resultType="com.tishicigongchang.promptfactory.user.UserAccount">
    select id, username, password_hash as passwordHash
    from users
    where id = #{id}
  </select>
</mapper>
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/RegisterRequest.java`
```java
package com.tishicigongchang.promptfactory.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 64) String username,
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "password must contain letters and digits")
        String password
) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/LoginRequest.java`
```java
package com.tishicigongchang.promptfactory.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/dto/AuthResponse.java`
```java
package com.tishicigongchang.promptfactory.auth.dto;

public record AuthResponse(String token, String username) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtTokenService.java`
```java
package com.tishicigongchang.promptfactory.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey signingKey;
    private final String issuer;
    private final long accessTokenMinutes;

    public JwtTokenService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    public String generateToken(Long userId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(username)
                .claim("userId", userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenMinutes, ChronoUnit.MINUTES)))
                .signWith(signingKey)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthService.java`
```java
package com.tishicigongchang.promptfactory.auth;

import com.tishicigongchang.promptfactory.auth.dto.AuthResponse;
import com.tishicigongchang.promptfactory.auth.dto.LoginRequest;
import com.tishicigongchang.promptfactory.auth.dto.RegisterRequest;
import com.tishicigongchang.promptfactory.user.UserAccount;
import com.tishicigongchang.promptfactory.user.UserMapper;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final JwtTokenService jwtTokenService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserMapper userMapper, JwtTokenService jwtTokenService) {
        this.userMapper = userMapper;
        this.jwtTokenService = jwtTokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userMapper.findByUsername(request.username()) != null) {
            throw new IllegalArgumentException("username already exists");
        }
        UserAccount user = new UserAccount(null, request.username(), passwordEncoder.encode(request.password()));
        userMapper.insert(user);
        return new AuthResponse(jwtTokenService.generateToken(user.id(), user.username()), user.username());
    }

    public AuthResponse login(LoginRequest request) {
        UserAccount user = userMapper.findByUsername(request.username());
        if (user == null || !passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw new BadCredentialsException("invalid username or password");
        }
        return new AuthResponse(jwtTokenService.generateToken(user.id(), user.username()), user.username());
    }

    public UserAccount loadUser(Long userId) {
        return userMapper.findById(userId);
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtAuthenticationFilter.java`
```java
package com.tishicigongchang.promptfactory.auth;

import java.io.IOException;
import java.util.List;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            Claims claims = jwtTokenService.parse(authHeader.substring(7));
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    claims.get("userId", Long.class),
                    null,
                    List.of()
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/config/SecurityConfig.java`
```java
package com.tishicigongchang.promptfactory.config;

import com.tishicigongchang.promptfactory.auth.JwtAuthenticationFilter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final List<String> allowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${app.cors.allowed-origins}") List<String> allowedOrigins
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/auth/AuthController.java`
```java
package com.tishicigongchang.promptfactory.auth;

import com.tishicigongchang.promptfactory.auth.dto.AuthResponse;
import com.tishicigongchang.promptfactory.auth.dto.LoginRequest;
import com.tishicigongchang.promptfactory.auth.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
```

- [ ] **Step 4: Run the auth tests and make sure they pass**

Run: `mvn -f backend/pom.xml -Dtest=UserMapperTest,AuthControllerTest test`
Expected: PASS with both tests green.

- [ ] **Step 5: Checkpoint backend auth**

Run (if git has been initialized): `git add backend/src/main/resources/schema.sql backend/src/main/java/com/tishicigongchang/promptfactory/auth backend/src/main/java/com/tishicigongchang/promptfactory/config/SecurityConfig.java backend/src/main/java/com/tishicigongchang/promptfactory/user backend/src/main/resources/mapper/UserMapper.xml backend/src/test/java/com/tishicigongchang/promptfactory/user/UserMapperTest.java backend/src/test/java/com/tishicigongchang/promptfactory/auth/AuthControllerTest.java && git commit -m "feat: add JWT auth backend"`
Expected: one checkpoint commit.

---

### Task 4: Implement frontend auth flow and route protection

**Files:**
- Create: `frontend/src/api/http.js`
- Create: `frontend/src/api/auth.js`
- Create: `frontend/src/composables/useAuth.js`
- Modify: `frontend/src/router/index.js`
- Modify: `frontend/src/views/LoginView.vue`
- Test: `frontend/src/tests/LoginView.spec.js`
- Test: `frontend/src/tests/router.spec.js`

- [ ] **Step 1: Write the failing auth UI and route-guard tests**

`frontend/src/tests/LoginView.spec.js`
```js
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import LoginView from '../views/LoginView.vue'

describe('LoginView', () => {
  it('renders login and register actions', () => {
    const wrapper = mount(LoginView)
    expect(wrapper.text()).toContain('登录')
    expect(wrapper.text()).toContain('注册')
  })
})
```

Replace `frontend/src/tests/router.spec.js` with:
```js
import { describe, it, expect, beforeEach } from 'vitest'
import { router } from '../router'

beforeEach(() => localStorage.clear())

describe('router auth guard', () => {
  it('redirects anonymous users to login', async () => {
    await router.push('/optimize')
    expect(router.currentRoute.value.name).toBe('login')
  })
})
```

- [ ] **Step 2: Run the frontend auth tests to verify they fail because auth state and guards are not implemented**

Run: `npm --prefix frontend run test -- LoginView.spec.js router.spec.js`
Expected: FAIL because the page lacks auth actions and the router allows direct access.

- [ ] **Step 3: Implement Axios, auth state, login/register form, and route guards**

`frontend/src/api/http.js`
```js
import axios from 'axios'

export const http = axios.create({
  baseURL: 'http://localhost:8080'
})

http.interceptors.request.use(config => {
  const token = localStorage.getItem('prompt-factory-token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})
```

`frontend/src/api/auth.js`
```js
import { http } from './http'

export function register(payload) {
  return http.post('/api/auth/register', payload)
}

export function login(payload) {
  return http.post('/api/auth/login', payload)
}
```

`frontend/src/composables/useAuth.js`
```js
import { computed, ref } from 'vue'

const username = ref(localStorage.getItem('prompt-factory-username') || '')
const token = ref(localStorage.getItem('prompt-factory-token') || '')

export function useAuth() {
  const isAuthenticated = computed(() => Boolean(token.value))

  function setSession(nextToken, nextUsername) {
    token.value = nextToken
    username.value = nextUsername
    localStorage.setItem('prompt-factory-token', nextToken)
    localStorage.setItem('prompt-factory-username', nextUsername)
  }

  function clearSession() {
    token.value = ''
    username.value = ''
    localStorage.removeItem('prompt-factory-token')
    localStorage.removeItem('prompt-factory-username')
  }

  return {
    username,
    token,
    isAuthenticated,
    setSession,
    clearSession
  }
}
```

Replace `frontend/src/router/index.js` with:
```js
import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import OptimizeView from '../views/OptimizeView.vue'
import HistoryView from '../views/HistoryView.vue'
import { useAuth } from '../composables/useAuth'

const routes = [
  { path: '/login', name: 'login', component: LoginView },
  { path: '/', redirect: '/optimize' },
  { path: '/optimize', name: 'optimize', component: OptimizeView, meta: { requiresAuth: true } },
  { path: '/history', name: 'history', component: HistoryView, meta: { requiresAuth: true } }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const { isAuthenticated } = useAuth()
  if (to.meta.requiresAuth && !isAuthenticated.value) {
    return { name: 'login' }
  }
  if (to.name === 'login' && isAuthenticated.value) {
    return { name: 'optimize' }
  }
})
```

Replace `frontend/src/views/LoginView.vue` with:
```vue
<template>
  <section class="auth-page">
    <el-card class="auth-card">
      <template #header>
        <h2>提示词优化工厂</h2>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="登录" name="login" />
        <el-tab-pane label="注册" name="register" />
      </el-tabs>

      <el-form @submit.prevent="submit" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />
        <el-button type="primary" native-type="submit" :loading="submitting">
          {{ activeTab === 'login' ? '登录' : '注册' }}
        </el-button>
      </el-form>
    </el-card>
  </section>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login, register } from '../api/auth'
import { useAuth } from '../composables/useAuth'

const router = useRouter()
const { setSession } = useAuth()
const activeTab = ref('login')
const submitting = ref(false)
const errorMessage = ref('')
const form = reactive({ username: '', password: '' })

async function submit() {
  submitting.value = true
  errorMessage.value = ''
  try {
    const request = activeTab.value === 'login' ? login : register
    const { data } = await request(form)
    setSession(data.token, data.username)
    await router.push('/optimize')
  } catch (error) {
    errorMessage.value = error.response?.data?.message || '认证失败，请重试'
  } finally {
    submitting.value = false
  }
}
</script>
```

- [ ] **Step 4: Run the frontend auth tests and make sure they pass**

Run: `npm --prefix frontend run test -- LoginView.spec.js router.spec.js`
Expected: PASS with both tests green.

- [ ] **Step 5: Start the frontend once and verify the auth page renders**

Run: `npm --prefix frontend run dev`
Expected: Vite dev server starts on `http://localhost:5173` and `/login` shows login/register tabs.

---

### Task 5: Add the optimize API contract and history persistence backend

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/ProviderTarget.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeRequest.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeResponse.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryRecord.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryMapper.java`
- Create: `backend/src/main/resources/mapper/PromptHistoryMapper.xml`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/OptimizeController.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`

- [ ] **Step 1: Write the failing optimize controller test**

`backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`
```java
package com.tishicigongchang.promptfactory.optimize;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OptimizeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void optimizesPromptAndReturnsFinalPrompt() throws Exception {
        mockMvc.perform(post("/api/optimize")
                .with(jwt().jwt(jwt -> jwt.subject("alice").claim("userId", 1L)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "rawPrompt":"写一篇文章",
                      "contextNote":"面向产品经理，要求结构清晰",
                      "targetProvider":"CLAUDE"
                    }
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.finalPrompt").isNotEmpty())
            .andExpect(jsonPath("$.targetProvider").value("CLAUDE"));
    }
}
```

- [ ] **Step 2: Run the optimize controller test to verify it fails because the optimize contract does not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=OptimizeControllerTest test`
Expected: FAIL with missing controller/service/DTO errors.

- [ ] **Step 3: Implement the optimize request/response objects, history mapper, and a stub orchestration service**

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/ProviderTarget.java`
```java
package com.tishicigongchang.promptfactory.optimize;

public enum ProviderTarget {
    CLAUDE,
    GPT,
    GEMINI
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeRequest.java`
```java
package com.tishicigongchang.promptfactory.optimize.dto;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OptimizeRequest(
        @NotBlank @Size(max = 12000) String rawPrompt,
        @Size(max = 4000) String contextNote,
        @NotNull ProviderTarget targetProvider
) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/dto/OptimizeResponse.java`
```java
package com.tishicigongchang.promptfactory.optimize.dto;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public record OptimizeResponse(Long requestId, String finalPrompt, ProviderTarget targetProvider, String status) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryRecord.java`
```java
package com.tishicigongchang.promptfactory.history;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.time.LocalDateTime;

public record PromptHistoryRecord(
        Long id,
        Long userId,
        ProviderTarget targetProvider,
        String finalPrompt,
        LocalDateTime createdAt
) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/history/PromptHistoryMapper.java`
```java
package com.tishicigongchang.promptfactory.history;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PromptHistoryMapper {
    void insert(PromptHistoryRecord record);
    List<PromptHistoryRecord> findAllByUserId(Long userId);
    PromptHistoryRecord findByIdAndUserId(Long id, Long userId);
}
```

`backend/src/main/resources/mapper/PromptHistoryMapper.xml`
```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.tishicigongchang.promptfactory.history.PromptHistoryMapper">
  <insert id="insert" parameterType="com.tishicigongchang.promptfactory.history.PromptHistoryRecord" useGeneratedKeys="true" keyProperty="id">
    insert into prompt_history (user_id, target_provider, final_prompt)
    values (#{userId}, #{targetProvider}, #{finalPrompt})
  </insert>

  <select id="findAllByUserId" resultType="com.tishicigongchang.promptfactory.history.PromptHistoryRecord">
    select id, user_id as userId, target_provider as targetProvider, final_prompt as finalPrompt, created_at as createdAt
    from prompt_history
    where user_id = #{userId}
    order by id desc
  </select>

  <select id="findByIdAndUserId" resultType="com.tishicigongchang.promptfactory.history.PromptHistoryRecord">
    select id, user_id as userId, target_provider as targetProvider, final_prompt as finalPrompt, created_at as createdAt
    from prompt_history
    where id = #{id} and user_id = #{userId}
  </select>
</mapper>
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java`
```java
package com.tishicigongchang.promptfactory.optimize;

import com.tishicigongchang.promptfactory.history.PromptHistoryMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryRecord;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import org.springframework.stereotype.Service;

@Service
public class PromptOptimizationService {

    private final PromptHistoryMapper promptHistoryMapper;

    public PromptOptimizationService(PromptHistoryMapper promptHistoryMapper) {
        this.promptHistoryMapper = promptHistoryMapper;
    }

    public OptimizeResponse optimize(Long userId, OptimizeRequest request) {
        String finalPrompt = "你是一个专业助手。\n\n任务：" + request.rawPrompt()
                + (request.contextNote() == null || request.contextNote().isBlank() ? "" : "\n\n补充背景：" + request.contextNote());
        PromptHistoryRecord record = new PromptHistoryRecord(null, userId, request.targetProvider(), finalPrompt, null);
        promptHistoryMapper.insert(record);
        return new OptimizeResponse(record.id(), finalPrompt, request.targetProvider(), "SUCCEEDED");
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/OptimizeController.java`
```java
package com.tishicigongchang.promptfactory.optimize;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/optimize")
public class OptimizeController {

    private final PromptOptimizationService promptOptimizationService;

    public OptimizeController(PromptOptimizationService promptOptimizationService) {
        this.promptOptimizationService = promptOptimizationService;
    }

    @PostMapping
    public OptimizeResponse optimize(@Valid @RequestBody OptimizeRequest request, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return promptOptimizationService.optimize(userId, request);
    }
}
```

- [ ] **Step 4: Run the optimize controller test and make sure it passes with the temporary orchestration stub**

Run: `mvn -f backend/pom.xml -Dtest=OptimizeControllerTest test`
Expected: PASS with one green test.

- [ ] **Step 5: Checkpoint optimize contract + persistence**

Run (if git has been initialized): `git add backend/src/main/java/com/tishicigongchang/promptfactory/optimize backend/src/main/java/com/tishicigongchang/promptfactory/history backend/src/main/resources/mapper/PromptHistoryMapper.xml backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java && git commit -m "feat: add optimize contract and history persistence"`
Expected: one checkpoint commit.

---

### Task 6: Replace the optimize stub with the unified Analyze → Plan → Rewrite → Polish pipeline

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationAnalysis.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationPlan.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationEngine.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptAnalyzer.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPlanner.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptRewriter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPolisher.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngine.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPlanner.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPolisher.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngineTest.java`

- [ ] **Step 1: Write the failing pipeline + fallback tests**

`backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngineTest.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.junit.jupiter.api.Test;

class DefaultOptimizationEngineTest {

    @Test
    void runsAnalyzePlanRewritePolishInOrder() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis("写文章", "text", "角色,输出", "模糊", "补结构", "CLAUDE_HINT");
        PromptPlanner planner = analysis -> new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "CLAUDE_HINT");
        PromptRewriter rewriter = (request, plan) -> "初稿";
        PromptPolisher polisher = rewritten -> rewritten + "-润色";

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE));

        assertThat(result).isEqualTo("初稿-润色");
    }

    @Test
    void returnsRewriteResultWhenPolishFails() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis("写文章", "text", "角色,输出", "模糊", "补结构", "GPT_HINT");
        PromptPlanner planner = analysis -> new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "GPT_HINT");
        PromptRewriter rewriter = (request, plan) -> "初稿";
        PromptPolisher polisher = rewritten -> { throw new IllegalStateException("boom"); };

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("写文章", "", ProviderTarget.GPT));

        assertThat(result).isEqualTo("初稿");
    }
}
```

- [ ] **Step 2: Run the pipeline tests to verify they fail because the engine classes do not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=DefaultOptimizationEngineTest test`
Expected: FAIL with missing type errors.

- [ ] **Step 3: Implement the pipeline interfaces, internal objects, and default engine**

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationAnalysis.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

public record OptimizationAnalysis(
        String taskIntent,
        String outputType,
        String missingElements,
        String riskFactors,
        String optimizationGoals,
        String providerHints
) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationPlan.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

public record OptimizationPlan(
        String rewriteStrategy,
        String structureDecisions,
        String constraintPolicy,
        String tonePolicy,
        String providerAdaptationNotes
) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptAnalyzer.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

@FunctionalInterface
public interface PromptAnalyzer {
    OptimizationAnalysis analyze(OptimizeRequest request);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPlanner.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

@FunctionalInterface
public interface PromptPlanner {
    OptimizationPlan plan(OptimizationAnalysis analysis);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptRewriter.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

@FunctionalInterface
public interface PromptRewriter {
    String rewrite(OptimizeRequest request, OptimizationPlan plan);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/PromptPolisher.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

@FunctionalInterface
public interface PromptPolisher {
    String polish(String rewritten);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/OptimizationEngine.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

public interface OptimizationEngine {
    String optimize(OptimizeRequest request);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngine.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultOptimizationEngine implements OptimizationEngine {

    private final PromptAnalyzer analyzer;
    private final PromptPlanner planner;
    private final PromptRewriter rewriter;
    private final PromptPolisher polisher;

    public DefaultOptimizationEngine(PromptAnalyzer analyzer, PromptPlanner planner, PromptRewriter rewriter, PromptPolisher polisher) {
        this.analyzer = analyzer;
        this.planner = planner;
        this.rewriter = rewriter;
        this.polisher = polisher;
    }

    @Override
    public String optimize(OptimizeRequest request) {
        OptimizationAnalysis analysis;
        try {
            analysis = analyzer.analyze(request);
        } catch (Exception ex) {
            analysis = new OptimizationAnalysis(request.rawPrompt(), "text", "role,output,constraints", "analysis degraded", "make it clearer", request.targetProvider().name());
        }

        OptimizationPlan plan;
        try {
            plan = planner.plan(analysis);
        } catch (Exception ex) {
            plan = new OptimizationPlan("补足结构", "任务-背景-要求-输出", "明确边界", "专业", analysis.providerHints());
        }

        String rewritten = rewriter.rewrite(request, plan);
        try {
            return polisher.polish(rewritten);
        } catch (Exception ex) {
            return rewritten;
        }
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptAnalyzer implements PromptAnalyzer {
    @Override
    public OptimizationAnalysis analyze(OptimizeRequest request) {
        return new OptimizationAnalysis(
                request.rawPrompt(),
                "text",
                "role,steps,output,constraints",
                request.rawPrompt().length() < 20 ? "too short" : "general",
                "clarify task and add structure",
                request.targetProvider().name()
        );
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPlanner.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPlanner implements PromptPlanner {
    @Override
    public OptimizationPlan plan(OptimizationAnalysis analysis) {
        return new OptimizationPlan(
                "expand and structure",
                "任务-背景-步骤-输出",
                "explicit boundaries and expected output",
                "professional and direct",
                analysis.providerHints()
        );
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptRewriter implements PromptRewriter {
    @Override
    public String rewrite(OptimizeRequest request, OptimizationPlan plan) {
        String context = request.contextNote() == null || request.contextNote().isBlank() ? "无额外背景" : request.contextNote();
        return "你是一个专业AI助手。\n\n"
                + "任务：" + request.rawPrompt() + "\n\n"
                + "背景：" + context + "\n\n"
                + "执行要求：按清晰步骤完成任务，补足必要上下文，不要偏题。\n\n"
                + "输出要求：结果结构清晰，直接可用。\n\n"
                + "目标模型偏好：" + plan.providerAdaptationNotes();
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptPolisher.java`
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPolisher implements PromptPolisher {
    @Override
    public String polish(String rewritten) {
        return rewritten.replace("\n\n\n", "\n\n").trim();
    }
}
```

Replace `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java` with:
```java
package com.tishicigongchang.promptfactory.optimize;

import com.tishicigongchang.promptfactory.history.PromptHistoryMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryRecord;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import com.tishicigongchang.promptfactory.optimize.engine.OptimizationEngine;
import org.springframework.stereotype.Service;

@Service
public class PromptOptimizationService {

    private final PromptHistoryMapper promptHistoryMapper;
    private final OptimizationEngine optimizationEngine;

    public PromptOptimizationService(PromptHistoryMapper promptHistoryMapper, OptimizationEngine optimizationEngine) {
        this.promptHistoryMapper = promptHistoryMapper;
        this.optimizationEngine = optimizationEngine;
    }

    public OptimizeResponse optimize(Long userId, OptimizeRequest request) {
        String finalPrompt = optimizationEngine.optimize(request);
        PromptHistoryRecord record = new PromptHistoryRecord(null, userId, request.targetProvider(), finalPrompt, null);
        promptHistoryMapper.insert(record);
        return new OptimizeResponse(record.id(), finalPrompt, request.targetProvider(), "SUCCEEDED");
    }
}
```

- [ ] **Step 4: Run the pipeline tests and then rerun the optimize controller test**

Run: `mvn -f backend/pom.xml -Dtest=DefaultOptimizationEngineTest,OptimizeControllerTest test`
Expected: PASS with both the unit-level pipeline tests and the controller test green.

- [ ] **Step 5: Checkpoint the unified engine**

Run (if git has been initialized): `git add backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine backend/src/main/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationService.java backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngineTest.java && git commit -m "feat: add unified optimization pipeline"`
Expected: one checkpoint commit.

---

### Task 7: Add provider adaptation and provider-specific LLM clients

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ClaudeProviderAdapter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GptProviderAdapter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GeminiProviderAdapter.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/ProviderClient.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/ClaudeClient.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/GptClient.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/GeminiClient.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapterRoutingTest.java`

- [ ] **Step 1: Write the failing provider routing test**

`backend/src/test/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapterRoutingTest.java`
```java
package com.tishicigongchang.promptfactory.optimize.provider;

import static org.assertj.core.api.Assertions.assertThat;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProviderAdapterRoutingTest {

    @Test
    void picksAdapterByTargetProvider() {
        ProviderAdapter claude = new ClaudeProviderAdapter();
        ProviderAdapter gpt = new GptProviderAdapter();
        ProviderAdapter gemini = new GeminiProviderAdapter();

        List<ProviderAdapter> adapters = List.of(claude, gpt, gemini);
        ProviderAdapter chosen = adapters.stream()
                .filter(adapter -> adapter.supports(ProviderTarget.GPT))
                .findFirst()
                .orElseThrow();

        assertThat(chosen.providerHint()).contains("GPT");
    }
}
```

- [ ] **Step 2: Run the provider routing test to verify it fails because the adapters do not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=ProviderAdapterRoutingTest test`
Expected: FAIL with missing adapter types.

- [ ] **Step 3: Implement provider adapters and client contracts, then wire them into analyzer/rewriter**

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapter.java`
```java
package com.tishicigongchang.promptfactory.optimize.provider;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public interface ProviderAdapter {
    boolean supports(ProviderTarget target);
    String providerHint();
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/ClaudeProviderAdapter.java`
```java
package com.tishicigongchang.promptfactory.optimize.provider;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class ClaudeProviderAdapter implements ProviderAdapter {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.CLAUDE;
    }

    @Override
    public String providerHint() {
        return "CLAUDE: favor context-rich and clearly segmented instructions";
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GptProviderAdapter.java`
```java
package com.tishicigongchang.promptfactory.optimize.provider;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GptProviderAdapter implements ProviderAdapter {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.GPT;
    }

    @Override
    public String providerHint() {
        return "GPT: favor explicit task boundaries and output requirements";
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider/GeminiProviderAdapter.java`
```java
package com.tishicigongchang.promptfactory.optimize.provider;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GeminiProviderAdapter implements ProviderAdapter {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.GEMINI;
    }

    @Override
    public String providerHint() {
        return "GEMINI: favor concise structure with visibly ordered constraints";
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/ProviderClient.java`
```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public interface ProviderClient {
    boolean supports(ProviderTarget target);
    String rewrite(String systemPrompt, String userPrompt);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/ClaudeClient.java`
```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class ClaudeClient implements ProviderClient {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.CLAUDE;
    }

    @Override
    public String rewrite(String systemPrompt, String userPrompt) {
        return systemPrompt + "\n\n" + userPrompt;
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/GptClient.java`
```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GptClient implements ProviderClient {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.GPT;
    }

    @Override
    public String rewrite(String systemPrompt, String userPrompt) {
        return systemPrompt + "\n\n" + userPrompt;
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/GeminiClient.java`
```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GeminiClient implements ProviderClient {
    @Override
    public boolean supports(ProviderTarget target) {
        return target == ProviderTarget.GEMINI;
    }

    @Override
    public String rewrite(String systemPrompt, String userPrompt) {
        return systemPrompt + "\n\n" + userPrompt;
    }
}
```

Replace `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java` with:
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.provider.ProviderAdapter;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptAnalyzer implements PromptAnalyzer {

    private final List<ProviderAdapter> providerAdapters;

    public DefaultPromptAnalyzer(List<ProviderAdapter> providerAdapters) {
        this.providerAdapters = providerAdapters;
    }

    @Override
    public OptimizationAnalysis analyze(OptimizeRequest request) {
        String providerHint = providerAdapters.stream()
                .filter(adapter -> adapter.supports(request.targetProvider()))
                .findFirst()
                .orElseThrow()
                .providerHint();

        return new OptimizationAnalysis(
                request.rawPrompt(),
                "text",
                "role,steps,output,constraints",
                request.rawPrompt().length() < 20 ? "too short" : "general",
                "clarify task and add structure",
                providerHint
        );
    }
}
```

Replace `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java` with:
```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.llm.ProviderClient;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptRewriter implements PromptRewriter {

    private final List<ProviderClient> providerClients;

    public DefaultPromptRewriter(List<ProviderClient> providerClients) {
        this.providerClients = providerClients;
    }

    @Override
    public String rewrite(OptimizeRequest request, OptimizationPlan plan) {
        ProviderClient client = providerClients.stream()
                .filter(candidate -> candidate.supports(request.targetProvider()))
                .findFirst()
                .orElseThrow();

        String context = request.contextNote() == null || request.contextNote().isBlank() ? "无额外背景" : request.contextNote();
        String systemPrompt = "你是提示词优化专家。目标模型：" + request.targetProvider().name();
        String userPrompt = "原始任务：" + request.rawPrompt() + "\n"
                + "补充背景：" + context + "\n"
                + "结构策略：" + plan.structureDecisions() + "\n"
                + "约束策略：" + plan.constraintPolicy() + "\n"
                + "厂商提示：" + plan.providerAdaptationNotes();

        return client.rewrite(systemPrompt, userPrompt);
    }
}
```

- [ ] **Step 4: Run the provider routing test and the pipeline test suite**

Run: `mvn -f backend/pom.xml -Dtest=ProviderAdapterRoutingTest,DefaultOptimizationEngineTest test`
Expected: PASS with provider routing and pipeline tests green.

- [ ] **Step 5: Checkpoint provider adaptation**

Run (if git has been initialized): `git add backend/src/main/java/com/tishicigongchang/promptfactory/optimize/provider backend/src/main/java/com/tishicigongchang/promptfactory/llm backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptAnalyzer.java backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java backend/src/test/java/com/tishicigongchang/promptfactory/optimize/provider/ProviderAdapterRoutingTest.java && git commit -m "feat: add provider adaptation layer"`
Expected: one checkpoint commit.

---

### Task 8: Build the optimize page and hook it to the backend API

**Files:**
- Create: `frontend/src/api/optimize.js`
- Modify: `frontend/src/views/OptimizeView.vue`
- Test: `frontend/src/tests/OptimizeView.spec.js`

- [ ] **Step 1: Write the failing optimize page test**

`frontend/src/tests/OptimizeView.spec.js`
```js
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import OptimizeView from '../views/OptimizeView.vue'

describe('OptimizeView', () => {
  it('renders the optimize form and result area', () => {
    const wrapper = mount(OptimizeView)
    expect(wrapper.text()).toContain('一键优化')
    expect(wrapper.text()).toContain('目标模型厂商')
    expect(wrapper.text()).toContain('优化结果')
  })
})
```

- [ ] **Step 2: Run the optimize page test to verify it fails because the form and result area are still placeholders**

Run: `npm --prefix frontend run test -- OptimizeView.spec.js`
Expected: FAIL because the page does not render the real form.

- [ ] **Step 3: Implement the optimize API wrapper and page flow**

`frontend/src/api/optimize.js`
```js
import { http } from './http'

export function optimizePrompt(payload) {
  return http.post('/api/optimize', payload)
}
```

Replace `frontend/src/views/OptimizeView.vue` with:
```vue
<template>
  <AppShell>
    <section class="optimize-page">
      <el-card>
        <template #header>
          <h2>一键优化</h2>
        </template>

        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="原始提示词">
            <el-input v-model="form.rawPrompt" type="textarea" :rows="8" />
          </el-form-item>
          <el-form-item label="补充说明">
            <el-input v-model="form.contextNote" type="textarea" :rows="4" />
          </el-form-item>
          <el-form-item label="目标模型厂商">
            <el-select v-model="form.targetProvider">
              <el-option label="Claude" value="CLAUDE" />
              <el-option label="GPT" value="GPT" />
              <el-option label="Gemini" value="GEMINI" />
            </el-select>
          </el-form-item>
          <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />
          <el-button type="primary" native-type="submit" :loading="submitting">一键优化</el-button>
        </el-form>
      </el-card>

      <el-card class="result-card">
        <template #header>
          <h2>优化结果</h2>
        </template>
        <el-empty v-if="!result.finalPrompt" description="提交后会在这里显示优化后的提示词" />
        <template v-else>
          <pre class="result-card__prompt">{{ result.finalPrompt }}</pre>
          <el-button @click="copyResult">复制结果</el-button>
          <p class="result-card__meta">目标厂商：{{ result.targetProvider }}</p>
        </template>
      </el-card>
    </section>
  </AppShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import { optimizePrompt } from '../api/optimize'

const submitting = ref(false)
const errorMessage = ref('')
const form = reactive({
  rawPrompt: '',
  contextNote: '',
  targetProvider: 'CLAUDE'
})
const result = reactive({ finalPrompt: '', targetProvider: '' })

async function submit() {
  submitting.value = true
  errorMessage.value = ''
  try {
    const { data } = await optimizePrompt(form)
    result.finalPrompt = data.finalPrompt
    result.targetProvider = data.targetProvider
  } catch (error) {
    errorMessage.value = error.response?.data?.message || '优化失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

async function copyResult() {
  if (!result.finalPrompt) return
  await navigator.clipboard.writeText(result.finalPrompt)
}
</script>

<style scoped>
.optimize-page {
  display: grid;
  gap: 24px;
}

.result-card__prompt {
  white-space: pre-wrap;
  margin: 0 0 16px;
}

.result-card__meta {
  color: #6b7280;
}
</style>
```

- [ ] **Step 4: Run the optimize page test and build the frontend**

Run: `npm --prefix frontend run test -- OptimizeView.spec.js && npm --prefix frontend run build`
Expected: PASS with one green test and a successful Vite build.

- [ ] **Step 5: Checkpoint the optimize page**

Run (if git has been initialized): `git add frontend/src/api/optimize.js frontend/src/views/OptimizeView.vue frontend/src/tests/OptimizeView.spec.js && git commit -m "feat: add prompt optimize page"`
Expected: one checkpoint commit.

---

### Task 9: Add history list/detail APIs and build the history page

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/history/HistoryControllerTest.java`
- Create: `frontend/src/api/history.js`
- Modify: `frontend/src/views/HistoryView.vue`
- Test: `frontend/src/tests/HistoryView.spec.js`

- [ ] **Step 1: Write the failing history API and frontend tests**

`backend/src/test/java/com/tishicigongchang/promptfactory/history/HistoryControllerTest.java`
```java
package com.tishicigongchang.promptfactory.history;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class HistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsCurrentUsersHistory() throws Exception {
        mockMvc.perform(get("/api/history").with(jwt().jwt(jwt -> jwt.claim("userId", 1L))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].finalPrompt").exists());
    }
}
```

`frontend/src/tests/HistoryView.spec.js`
```js
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import HistoryView from '../views/HistoryView.vue'

describe('HistoryView', () => {
  it('renders the history page heading', () => {
    const wrapper = mount(HistoryView)
    expect(wrapper.text()).toContain('历史记录')
  })
})
```

- [ ] **Step 2: Run the history tests to verify they fail because the real API/page do not exist yet**

Run: `mvn -f backend/pom.xml -Dtest=HistoryControllerTest test && npm --prefix frontend run test -- HistoryView.spec.js`
Expected: FAIL because no history controller exists and the page is still a placeholder.

- [ ] **Step 3: Implement the history backend endpoints and frontend page**

`backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java`
```java
package com.tishicigongchang.promptfactory.history;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final PromptHistoryMapper promptHistoryMapper;

    public HistoryController(PromptHistoryMapper promptHistoryMapper) {
        this.promptHistoryMapper = promptHistoryMapper;
    }

    @GetMapping
    public List<PromptHistoryRecord> list(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return promptHistoryMapper.findAllByUserId(userId);
    }

    @GetMapping("/{id}")
    public PromptHistoryRecord detail(@PathVariable Long id, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return promptHistoryMapper.findByIdAndUserId(id, userId);
    }
}
```

`frontend/src/api/history.js`
```js
import { http } from './http'

export function fetchHistory() {
  return http.get('/api/history')
}

export function fetchHistoryDetail(id) {
  return http.get(`/api/history/${id}`)
}
```

Replace `frontend/src/views/HistoryView.vue` with:
```vue
<template>
  <AppShell>
    <section class="history-page">
      <el-card>
        <template #header>
          <h2>历史记录</h2>
        </template>

        <el-table :data="rows" v-loading="loading" @row-click="selectRow">
          <el-table-column prop="targetProvider" label="目标厂商" width="120" />
          <el-table-column prop="createdAt" label="时间" width="220" />
          <el-table-column prop="finalPrompt" label="最终提示词" />
        </el-table>
      </el-card>

      <el-card v-if="selected">
        <template #header>
          <h2>记录详情</h2>
        </template>
        <pre>{{ selected.finalPrompt }}</pre>
        <el-button @click="copyPrompt">复制</el-button>
      </el-card>
    </section>
  </AppShell>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import { fetchHistory, fetchHistoryDetail } from '../api/history'

const rows = ref([])
const selected = ref(null)
const loading = ref(false)

onMounted(loadRows)

async function loadRows() {
  loading.value = true
  try {
    const { data } = await fetchHistory()
    rows.value = data
  } finally {
    loading.value = false
  }
}

async function selectRow(row) {
  const { data } = await fetchHistoryDetail(row.id)
  selected.value = data
}

async function copyPrompt() {
  if (!selected.value) return
  await navigator.clipboard.writeText(selected.value.finalPrompt)
}
</script>

<style scoped>
.history-page {
  display: grid;
  gap: 24px;
}

pre {
  white-space: pre-wrap;
}
</style>
```

- [ ] **Step 4: Run the history backend/frontend tests and verify both pass**

Run: `mvn -f backend/pom.xml -Dtest=HistoryControllerTest test && npm --prefix frontend run test -- HistoryView.spec.js`
Expected: PASS with both test suites green.

- [ ] **Step 5: Checkpoint the history feature**

Run (if git has been initialized): `git add backend/src/main/java/com/tishicigongchang/promptfactory/history backend/src/test/java/com/tishicigongchang/promptfactory/history/HistoryControllerTest.java frontend/src/api/history.js frontend/src/views/HistoryView.vue frontend/src/tests/HistoryView.spec.js && git commit -m "feat: add prompt history page"`
Expected: one checkpoint commit.

---

### Task 10: Add normalized error handling, final integration checks, and developer commands

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiError.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/auth/JwtAuthenticationFilter.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/OptimizeController.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/auth/AuthControllerTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`
- Test: `frontend/src/tests/LoginView.spec.js`
- Test: `frontend/src/tests/OptimizeView.spec.js`
- Test: `frontend/src/tests/HistoryView.spec.js`

- [ ] **Step 1: Extend the failing backend tests to assert normalized error responses**

Append this test to `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`:
```java
@Test
void rejectsBlankPromptWithReadableMessage() throws Exception {
    mockMvc.perform(post("/api/optimize")
            .with(jwt().jwt(jwt -> jwt.subject("alice").claim("userId", 1L)))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"rawPrompt":"","contextNote":"x","targetProvider":"CLAUDE"}
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").isNotEmpty());
}
```

- [ ] **Step 2: Run the backend validation test to verify it fails because there is no exception handler yet**

Run: `mvn -f backend/pom.xml -Dtest=OptimizeControllerTest test`
Expected: FAIL because the response body shape is not normalized yet.

- [ ] **Step 3: Implement the exception handler and tighten not-found/auth failure behavior**

`backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiError.java`
```java
package com.tishicigongchang.promptfactory.common;

public record ApiError(String code, String message) {
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java`
```java
package com.tishicigongchang.promptfactory.common;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().isEmpty()
                ? "请求参数无效"
                : ex.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        return ResponseEntity.badRequest().body(new ApiError("BAD_REQUEST", message));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError("UNAUTHORIZED", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(new ApiError("BAD_REQUEST", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleFallback(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "服务暂时不可用，请稍后重试"));
    }
}
```

Update `backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java` detail method to fail fast when no record exists:
```java
@GetMapping("/{id}")
public PromptHistoryRecord detail(@PathVariable Long id, Authentication authentication) {
    Long userId = (Long) authentication.getPrincipal();
    PromptHistoryRecord record = promptHistoryMapper.findByIdAndUserId(id, userId);
    if (record == null) {
        throw new IllegalArgumentException("history record not found");
    }
    return record;
}
```

- [ ] **Step 4: Run the targeted backend tests, then run the full backend + frontend suites**

Run: `mvn -f backend/pom.xml test && npm --prefix frontend run test && npm --prefix frontend run build`
Expected: PASS across the full backend suite, frontend suite, and production build.

- [ ] **Step 5: Smoke-test the full app manually**

Run backend: `mvn -f backend/pom.xml spring-boot:run`
Run frontend in another terminal: `npm --prefix frontend run dev`
Verify manually:
1. Open `http://localhost:5173/login`
2. Register a new user
3. Log in and land on `/optimize`
4. Submit a prompt with each provider option
5. Confirm a final prompt appears
6. Open `/history` and confirm the result is listed and copyable
Expected: the gold path works for auth, optimize, and history.

- [ ] **Step 6: Checkpoint the integration-hardening pass**

Run (if git has been initialized): `git add backend/src/main/java/com/tishicigongchang/promptfactory/common backend/src/main/java/com/tishicigongchang/promptfactory/history/HistoryController.java backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java && git commit -m "feat: harden prompt factory v1 flows"`
Expected: one checkpoint commit.

---

## Self-Review Notes

### Spec coverage

- Login + history ownership → Task 3, Task 4, Task 9.
- Optimize request/response contract → Task 5.
- Unified Analyze → Plan → Rewrite → Polish pipeline → Task 6.
- Provider adaptation for Claude/GPT/Gemini → Task 7.
- Frontend three-page flow → Task 2, Task 4, Task 8, Task 9.
- Error handling, fallback, and robustness → Task 6 fallback tests, Task 10.
- Scope guardrails (no multi-version, no heavy history management, no evaluation workbench) → respected by task list; no task adds them.

### Placeholder scan

- No `TODO`, `TBD`, or “implement later” placeholders remain.
- Commands are concrete.
- Every code-writing step includes code blocks.

### Type consistency

- `ProviderTarget` values stay `CLAUDE`, `GPT`, `GEMINI` throughout.
- Optimize DTO fields stay `rawPrompt`, `contextNote`, `targetProvider` throughout.
- History fields stay `id`, `userId`, `targetProvider`, `finalPrompt`, `createdAt` throughout.

---
