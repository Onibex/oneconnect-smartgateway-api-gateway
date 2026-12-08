# Onibex OneConnect — API Gateway

Spring Cloud Gateway with edge JWT authentication (static routing). Part of the **Onibex OneConnect** platform.

> **Two gateway topologies.** This repository is the **standalone** API gateway: static routes with edge JWT authentication (no service discovery). For the Eureka-based, load-balanced gateway, see [`oneconnect-smartgateway-loadbalancer`](https://github.com/Onibex/oneconnect-smartgateway-loadbalancer).

## Role

Spring Cloud Gateway API gateway for the Onibex OneConnect platform.

## Build

```bash
./mvnw -q clean package -DskipTests
java -jar target/*.jar
```

Or build a container image:

```bash
docker build -t oneconnect-api-gateway .
```

## Deployment

Designed to run on **Kubernetes** as part of the OneConnect platform. See the documentation hub (below) for the Helm charts / manifests and configuration.

## Configuration

Configuration is read from environment variables (`${VAR:default}` in the Spring config). Variables marked *required* have no default and must be provided (on Kubernetes, via the Helm chart and its Secrets):

| Environment variable | Property | Required |
|---|---|---|
| `AUTH_SOFTAUTHTOKEN` | `auth.softauthtoken` | yes |
| `CORS_ALLOWED_ORIGINS` | `security.cors-allowed-origins` | no |
| `RATE_LIMIT_MAX_REQUESTS` | `security.rate-limit-max-requests` | no |
| `RATE_LIMIT_WINDOW_SECONDS` | `security.rate-limit-window-seconds` | no |

## Tech stack

- Java
- Spring Boot
- Spring Cloud Gateway
- JWT

## Documentation

See the OneConnect documentation hub: https://github.com/onibex/oneconnect-docs

## License

Source-available under [LICENSE.md](LICENSE.md) — dual **PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0**. Read, study and evaluate freely; **commercial or production use requires a commercial license** (see [COMMERCIAL-LICENSE.md](COMMERCIAL-LICENSE.md) · `contact@onibex.com`). Third-party dependencies keep their own licenses — see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

© 2026 Onibex, LLC — https://onibex.com
