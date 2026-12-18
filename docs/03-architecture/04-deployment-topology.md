# Target Deployment Topology

The local clone is described in the [start guide](../04-setup-technique/local.md). The portfolio hosting target uses a VPS and Docker Compose, with synthetic data. For a real firm, the location of all providers depends on the [compliance file](../08-securite-conformite/02-compliance-notes.md).

```mermaid
flowchart LR
    U[Browser] -->|HTTPS| C[Caddy and React assets]
    M[External probe] -->|HTTPS| C
    C -->|Same-origin API| A[Spring Boot]
    A --> P[(PostgreSQL 17)]
    A --> S[SMTP]
    P --> B[Encrypted off-host backup]
```

- DNS points to Caddy, which terminates TLS and serves React resources. Spring and PostgreSQL remain on the internal network. Versioned static files can be cached for a long time. Authenticated and PDF responses are private and use `Cache-Control: no-store`.
- The interface and the API share the same origin. Actuator and Swagger are reserved for internal production controls. The external probe tests from outside an availability path with synthetic data and a limited privilege account. Liveness checks the process. API availability includes PostgreSQL. An SMTP failure triggers an alert on the delivery of account emails.
- The VPS is a single point of failure. The initial target is a restore tested on a new host in four hours, from a backup no more than 24 hours old. Plan a maintenance interruption as long as only one instance serves traffic.
- The reference budget is 30,000 XOF per month. Evaluate the VPS offer, domain, storage and email together before any engagement. Review the dimensioning if the load profile does not hold or if the measured restoration time exceeds the target.

See [CI/CD](../04-setup-technique/ci-cd.md), the [deployment procedure](../10-deploiement/01-deployment-procedure.md) and [monitoring](../10-deploiement/04-monitoring.md).
