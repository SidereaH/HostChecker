# HostService IP Region Microservice

Production-ready microservice on Java 21 + Spring Boot 3.x for IP geolocation aggregation, ASN/subnet storage, resolve history, REST API, and a Thymeleaf admin UI.

## Features

- REST API for resolving IP region and browsing stored data
- External IP detection by majority vote across identity endpoints
- ASN lookup with primary/backup fallback
- Geo providers split into `primary`, `custom`, `cdn`
- Separate IPv4/IPv6 handling
- PostgreSQL persistence for:
  - resolve executions
  - IP observations
  - ASN subnet aggregates
  - country stats per subnet
  - provider observations
- Flyway migrations
- Thymeleaf admin UI with pages:
  - dashboard
  - subnets
  - observations
  - resolve-history
  - ASN/subnet drill-down
- Actuator health/readiness/liveness
- Prometheus metrics
- Docker and docker-compose for quick startup

## Quick Start

1. Create env file:

```bash
cp .env.example .env
```

2. Start everything:

```bash
docker compose up --build
```

3. Open:

- App: `http://localhost:8080`
- Admin UI: `http://localhost:8080/admin/ip-region`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Actuator health: `http://localhost:8080/actuator/health`

## Docker Compose

The stack contains:

- `postgres` on `5432`
- `app` on `8080`

Main files:

- [docker-compose.yml](/home/siderea/IdeaProjects/HostService/docker-compose.yml)
- [Dockerfile](/home/siderea/IdeaProjects/HostService/Dockerfile)
- [.env.example](/home/siderea/IdeaProjects/HostService/.env.example)

## Local Development

Run tests:

```bash
GRADLE_USER_HOME=$PWD/.gradle ./gradlew test
```

Build jar with Maven:

```bash
mvn package
```

## Configuration

Main application config:

- [application.yml](/home/siderea/IdeaProjects/HostService/src/main/resources/application.yml)

Important environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `DB_DRIVER`
- `IP_REGION_IPV4_PREFIX`
- `IP_REGION_IPV6_PREFIX`
- `IPREGISTRY_API_KEY`
- `GEOAPIFY_API_KEY`
- `IATA_LOOKUP_AUTH`
- `SPOTIFY_API_KEY`
- `SPOTIFY_CLIENT_ID`

## Database Model

Flyway migration:

- [V1__init_ip_region.sql](/home/siderea/IdeaProjects/HostService/src/main/resources/db/migration/V1__init_ip_region.sql)

Core tables:

- `resolve_executions`
- `asn_subnets`
- `ip_observations`
- `provider_observations`
- `asn_subnet_country_stats`

## REST API

Base path: `/api/v1/ip-region`

### Resolve

`POST /api/v1/ip-region/resolve`

Example:

```json
{
  "group": "ALL",
  "timeoutSeconds": 6,
  "includeStats": true,
  "includeAsn": true,
  "includeRaw": false
}
```

### Read APIs

- `GET /api/v1/ip-region/subnets`
- `GET /api/v1/ip-region/subnets?asn=64500`
- `GET /api/v1/ip-region/subnets?subnet=203.0.113.0/24`
- `GET /api/v1/ip-region/observations`
- `GET /api/v1/ip-region/observations?asn=64500&subnet=203.0.113.0/24`

## Admin UI

Admin root:

- `GET /admin/ip-region`

Pages:

- `/admin/ip-region`
- `/admin/ip-region/subnets`
- `/admin/ip-region/observations`
- `/admin/ip-region/resolve-history`
- `/admin/ip-region/subnets/{asn}/{subnetToken}`

The admin UI uses local static assets only. Charts are rendered by:

- [charts.js](/home/siderea/IdeaProjects/HostService/src/main/resources/static/admin/charts.js)

Main templates:

- [dashboard.html](/home/siderea/IdeaProjects/HostService/src/main/resources/templates/admin/dashboard.html)
- [subnets.html](/home/siderea/IdeaProjects/HostService/src/main/resources/templates/admin/subnets.html)
- [observations.html](/home/siderea/IdeaProjects/HostService/src/main/resources/templates/admin/observations.html)
- [resolve-history.html](/home/siderea/IdeaProjects/HostService/src/main/resources/templates/admin/resolve-history.html)
- [subnet-detail.html](/home/siderea/IdeaProjects/HostService/src/main/resources/templates/admin/subnet-detail.html)

## Testing

Current test suite covers:

- providers
- orchestration
- persistence and query layer
- controllers
- subnet aggregation
- admin pages

Run:

```bash
GRADLE_USER_HOME=$PWD/.gradle ./gradlew test
```
