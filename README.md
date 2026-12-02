# Orgwise

Orgwise helps a student organization plan event budgets, approve expenses, pay members and review its finances. Browsers and Postman enter through Spring Cloud Gateway. The reporting service reads aggregates from the services that own the figures and stores complete results in its own database.

| Member | Domain service | Shared deliverables |
| --- | --- | --- |
| Pat | Identity | Config Server, common authentication code |
| Rain | Events and budgets | Eureka, architecture diagrams, RFC editor |
| Meg | Expenses and approvals | Internal API contracts |
| Lui | Treasury and transfers | MySQL initialization, Docker Compose |
| Aki | Reporting | Gateway, frontend shell, finance dashboard, README and Postman |

## Build and test

Use JDK 17, the Maven wrapper, Node.js 22 and npm. Run from the repository root.

```sh
./mvnw verify
(cd frontend && npm ci && npm test && npm run build)
```

The reactor includes all five services and the infrastructure modules. See the [system notes](docs/system-documentation.md) for verification scope and the [internal contracts](docs/internal-api-contracts.md) for upstream inputs.

The Java test run also creates per-module JaCoCo reports and a project-wide Java coverage report at `jacoco-aggregate/target/site/jacoco-aggregate/index.html`. Frontend coverage is separate.

## Run with Compose

Copy the environment template on first setup and supply local database passwords and a shared Base64 JWT key (at least 32 bytes before encoding). Compose config validation works independently of building the applications.

```sh
cp .env.example .env
docker compose config --quiet
docker compose up -d mysql
```

Run the full stack from the same directory.

```sh
docker compose up --build -d
docker compose ps
```

The default ports are 3000 for the SPA, 8080 for the gateway, 8761 for Eureka and 3307 for MySQL. Each service connects with its own database user. MySQL initializes schemas and accounts on first startup with an empty data volume.

## Run locally

Build with the commands above. With Compose MySQL running, export the local values so the JVMs use the same accounts and secret. These commands assume a shell-compatible local .env.

```sh
set -a
. ./.env
set +a
export DB_HOST=127.0.0.1 DB_PORT="${MYSQL_HOST_PORT:-3307}"
export CONFIG_SERVER_URL=http://localhost:8888 EUREKA_URL=http://localhost:8761/eureka/
java -jar config-server/target/config-server.jar
```

Start Eureka on port 8761, then launch each packaged domain service from the repository root in its own terminal with the same environment, for example `java -jar treasury-service/target/treasury-service.jar`. Start the gateway with `java -jar api-gateway/target/*.jar`. For frontend development run `cd frontend && npm run dev` and open localhost:5173. Vite forwards /api to localhost:8080. The gateway Swagger UI is at /swagger-ui.html.

## Gateway endpoints

All prefixes below start at /api/v1. Services apply the role and resource checks for their own endpoints.

| Domain | Method and path | Use |
| --- | --- | --- |
| Identity | POST /auth/register, /auth/login | Register an Associate or get a JWT |
| Identity | GET /auth/me, /officers/me | Current authenticated officer |
| Identity | GET, POST, PATCH /admin/officers and subpaths | Admin officer management |
| Event | /events/** | Event and budget operations once the service is integrated |
| Expense | /expenses/** | Expense workflow once the service is integrated |
| Treasury | GET /treasury | Balance for Finance Head, President or Admin |
| Treasury | GET /treasury/disbursable, POST /transfers | Finance Head’s approved queue and payment action |
| Transfers | GET /transfers, /transfers/me, /transfers/{reference} | Privileged ledger, personal history and authorized detail |
| Reporting | GET /reports/summary, /reports/events/{id} | Organization summary and individual event report |
| Internal | /internal/** | The gateway denies external requests |

Import the [collection](postman/orgwise-mco2.postman_collection.json) and [environment](postman/orgwise-mco2.postman_environment.json) into Postman. Fill in local demo credentials. Use the numbered folders separately. The first creates officers in a fresh database, the second checks authentication and routing, and the final two exercise a real approved payment and an Expense outage. Their descriptions list the needed event and expense IDs.

The [group plan](docs/MCO2-Microservices-Plan.md), [RFC](docs/rfc/RFC-001-orgwise-decomposition.md) and [test case records](docs/test-cases/) provide the design and defense material.
