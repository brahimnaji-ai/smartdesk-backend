# SmartDesk backend

SmartDesk is a Java 25 Spring Boot modular monolith for internal IT incident management.

See [Local development infrastructure](docs/deployment/local-development.md) for Oracle 26ai, Docker Compose, runtime credentials, readiness checks, local image builds, GHCR pulls, and manual deployment.

GitHub Actions runs `clean verify` on pull requests and pushes to `main`. A successful push to `main` publishes the verified API image to GHCR with the full commit SHA as its tag. See the deployment guide for the manual image pull and Compose startup commands.

