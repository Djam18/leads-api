# 00 — Technology Stack, Pinned Versions & Build Tooling

[<- Application User Flows](./00-product-and-flows/03-application-user-flows.md) | [Index](./README.md) | Next: [Context & Requirements ->](./01-system-design/01-context-and-requirements.md)

---

## 1. Golden Rule of Dependency Governance

To minimize custom boilerplate while keeping long-term maintenance near zero:

1. **90% Official Spring Boot `4.0.6` BOM Modules:** Upgrade compatibility across Spring MVC 7, Spring Security 7 OAuth2 Resource Server (Nimbus JWT), Hibernate 7.2, Spring Data JPA Auditing/Specifications, Flyway 11, Caffeine, Lombok, and Testcontainers 2.0 is governed by a **single parent version**.
2. **Only 3 High-Stability External Packages:** `springdoc-openapi-starter-webmvc-ui` (`3.2.1`) for automatic OpenAPI 3.1 generation, `bucket4j_jdk17-core` (`8.23.0`) for lock-free token-bucket rate limiting, and `commons-csv` (`1.14.1`) for RFC 4180 CSV streaming.

---

## 2. Core Runtimes & Build Managers

| Layer | Tool / Runtime | Pinned Version | Role & Rationale |
| :--- | :--- | :--- | :--- |
| **Backend Runtime** | Eclipse Temurin JDK / JRE | `21.0.5_11` (LTS) | Java records, pattern matching, virtual-thread readiness |
| **Backend Build Manager** | Apache Maven Wrapper (`./mvnw`) | `3.9.9` | Reproducible builds + `maven-enforcer-plugin` (`Java >= 21`) |
| **Database Engine** | PostgreSQL | `16.6-alpine` | Composite cross-tenant FKs, partial indexes, `FOR UPDATE SKIP LOCKED` |
| **Frontend Runtime** | Node.js | `22.12.0-alpine` (LTS) | Active LTS runtime for Next.js 15 standalone server |

---

## 3. Backend Dependencies (`backend/pom.xml`)

| Artifact | Version Source | Boilerplate Eliminated |
| :--- | :--- | :--- |
| `spring-boot-starter-webmvc` | Boot `4.0.6` BOM | REST controllers, SSE `SseEmitter`, native RFC 7807 `ProblemDetail` |
| `spring-boot-starter-data-jpa` | Boot `4.0.6` BOM | Hibernate 7.2 `@Version`, `@EnableJpaAuditing`, `JpaSpecificationExecutor` |
| `spring-boot-starter-security-oauth2-resource-server` | Boot `4.0.6` BOM | Official Nimbus `JwtEncoder` / `JwtDecoder` (replaces manual JWT crypto & filter) |
| `spring-boot-starter-validation` | Boot `4.0.6` BOM | Declarative DTO boundary validation (`@Valid`) |
| `spring-boot-starter-cache` + `caffeine` | Boot `4.0.6` BOM | Per-tenant read-through tariff cache (`@Cacheable` / `@CacheEvict`) |
| `spring-boot-starter-flyway` + `flyway-database-postgresql` | Boot `4.0.6` BOM | Versioned SQL schema migrations |
| `org.projectlombok:lombok` | Boot `4.0.6` BOM (`1.18.46`) | Eliminates repetitive entity getters/constructors (`@Getter`, `@NoArgsConstructor`) |
| `org.springdoc:springdoc-openapi-starter-webmvc-ui` | `3.2.1` (Pinned) | Auto-generates OpenAPI 3.1 spec & Swagger UI directly from controllers/DTOs |
| `com.bucket4j:bucket4j_jdk17-core` | `8.23.0` (Pinned) | Lock-free Token-Bucket rate limiter |
| `org.apache.commons:commons-csv` | `1.14.1` (Pinned) | Safe RFC 4180 CSV export streaming |
| `spring-boot-testcontainers` + `testcontainers-postgresql` | Boot `4.0.6` BOM (`2.0.5`) | Real PostgreSQL 16 integration, multi-tenancy, and concurrency verification |
