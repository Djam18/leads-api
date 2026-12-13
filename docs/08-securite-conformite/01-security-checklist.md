---
title: Security checklist
version: 1.2
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, Client
---

# Security checklist

**Why this document?** To make sure no obvious security item is forgotten
before go-live.

## OWASP Top 10 coverage (MVP scope)

| # | Category | Status | Notes |
|---|---|---|---|
| A01 | Broken access control | Addressed | BR-06 enforced via Spring Security filter + `@PreAuthorize` |
| A02 | Cryptographic failures | Addressed | BCrypt, HTTPS only (NFR-11, NFR-12) |
| A03 | Injection | Addressed | Spring Data JPA parameterised queries; no raw SQL except in Flyway migrations |
| A04 | Insecure design | Addressed | Threat model in `03-security-model.md` |
| A05 | Security misconfiguration | Addressed | The repository enables a minimal health response. Restrict management access in the target deployment and supply credentials during local bootstrap |
| A06 | Vulnerable components | Addressed | OWASP dependency-check Maven plugin + `npm audit` in CI |
| A07 | Auth failures | Addressed | Lock after 5 attempts (US-01) |
| A08 | Data integrity | Addressed | Audit log (BR-11) |
| A09 | Logging failures | Addressed | Structured JSON logs via SLF4J + Logback; no PII |
| A10 | SSRF | N/A | No user-provided URLs fetched |

## Pre-go-live checklist

- [ ] HTTPS with valid certificate (NFR-12)
- [ ] HSTS header enabled (Caddy config)
- [ ] Default admin password changed
- [ ] All secrets in environment variables (NFR-16)
- [ ] Spring Boot actuator endpoints restricted or disabled
- [ ] Database backups tested (restore, not only dump)
- [ ] Penetration test on auth and quote endpoints
- [ ] Audit log retention ≥ 12 months (NFR-15)
- [ ] OWASP dependency-check passes with no HIGH findings
- [ ] CSP header set on frontend
- [ ] Rate limiting on `/api/v1/auth/login`

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-15 | Technical Architect | Spring Boot / Maven / OWASP dependency-check |
| 1.2 | 2026-12-13 | Project team | Align portfolio design and evidence |