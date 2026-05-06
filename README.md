# kian-coffee-blog

Spring Boot blog service backing `kian.coffee/blog`. See `projects/kian-coffee/docs/blog/` (in the `kian.sh` outer repo) for the full plan.

## Stack

- Java 21
- Spring Boot 3.5
- Postgres (CNPG) + Flyway
- OAuth2 resource server — JWT issued by Keycloak realm `kian-coffee` on `sso.dev.techgarden.gg` (shared instance, separate realm)
- commonmark-java + OWASP Java HTML Sanitizer for the markdown pipeline

## Build & test

```sh
./gradlew test
./gradlew bootJar
```

## Run locally

Requires Postgres + a reachable Keycloak realm. Override env vars as needed:

```sh
PG_HOST=localhost PG_DB=kian_coffee PG_USER=kian_coffee PG_PASSWORD=… \
KEYCLOAK_ISSUER_URI=https://sso.dev.techgarden.gg/realms/kian-coffee \
BLOG_ADMIN_SUB=<keycloak-user-sub> \
./gradlew bootRun
```

## Deploy

Image is published to `ghcr.io/techgardencode/kian-coffee-blog` by `.github/workflows/build-and-publish.yml` on pushes to `main`. The workflow then dispatches `update-image` to the `homelab` repo, which bumps the tag in `kubernetes/clusters/*/kian-coffee/kian-coffee-blog/values.yaml`.
