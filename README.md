# pivot-template-core

GitHub template repository for PIVOT module-core services (Spring Boot 4.x).

This template generates the scaffold for a new `pivot-{module}-core` repo
(e.g. `pivot-collaboratif-core`, `pivot-pilotage-core`, `pivot-agilite-core`).

## Using this template

1. Click **"Use this template"** on GitHub, or via CLI:
   ```bash
   gh repo create PIVOT-PLATFORM/pivot-{module}-core \
     --template PIVOT-PLATFORM/pivot-template-core \
     --public
   ```

2. Replace every occurrence of `{module}` (lowercase) and `{Module}` (PascalCase)
   with your module name throughout the repository:

   | Placeholder | Example |
   |-------------|---------|
   | `{module}` | `collaboratif` |
   | `{Module}` | `Collaboratif` |

   Files to update:
   - `pom.xml` — groupId, artifactId, distributionManagement URL
   - `src/main/java/fr/pivot/module/` → rename directory to `fr/pivot/{module}/`
   - `src/main/java/fr/pivot/module/{Module}Application.java` → rename + update package/class
   - `src/main/java/fr/pivot/module/module/{Module}PivotModule.java` → rename + update package/class/ID
   - `src/test/java/fr/pivot/module/{Module}ApplicationTests.java` → rename + update package/class
   - `src/main/resources/application.yml` — `spring.application.name`
   - `src/main/resources/db/migration/V1__init_{module}.sql` → rename file + update CREATE SCHEMA
   - `.github/workflows/ci.yml` — `sonar.projectKey`
   - `CLAUDE.md` — module name in all relevant sections

3. Configure GitHub Packages authentication (see below).

4. Set up SonarCloud project for `PIVOT-PLATFORM_pivot-{module}-core`.

5. Add required secrets in GitHub repo settings:
   - `SONAR_TOKEN` — SonarCloud token

## GitHub Packages authentication

This module depends on `fr.pivot:pivot-core-starter` published to
`https://maven.pkg.github.com/PIVOT-PLATFORM/pivot-core`.

GitHub Packages requires authentication even for public packages.
Add the following to your `~/.m2/settings.xml`:

```xml
<settings>
  <servers>
    <server>
      <id>github-pivot-core</id>
      <username>YOUR_GITHUB_USERNAME</username>
      <password>YOUR_GITHUB_PAT</password>
    </server>
  </servers>
</settings>
```

Your GitHub PAT needs the `read:packages` scope.

In CI, the `setup-java` composite action uses `GITHUB_TOKEN` automatically
via the `github-pivot-core` server ID configured in `.github/actions/setup-java/action.yml`.

## Stack

- Java 25 / `--release 24` (no preview features)
- Spring Boot 4.1.x
- Maven (single-module JAR)
- `fr.pivot:pivot-core-starter` — module system, tenant, auth, Flyway multi-schema config
- PostgreSQL (schema `{module}`, managed by `ModuleFlywayConfigurer` from pivot-core-starter)
- GitHub Actions CI (build + test + SonarCloud + Trivy SCA)
- GitHub Packages (Maven)

## Module contract

Your module must implement `PivotModule` (from `pivot-core-starter`):

```java
public interface PivotModule {
    String getId();        // unique module ID, e.g. "collaboratif"
    String getName();      // display name, e.g. "Collaboratif"
    String getVersion();
    boolean isEnabled(TenantContext ctx);
}
```

The `@Component`-annotated implementation is auto-detected and registered in the
pivot-core module registry at startup.

## Database schema

pivot-core manages the `public` schema (tenants, users, teams).
This module manages the `{module}` schema via Flyway.

Cross-schema FK are allowed only to `public.tenants(id)` and `public.teams(id)`.
Never reference other module schemas directly — use the event bus
(`ApplicationEventPublisher`) for cross-module communication.

## CI/CD

- **CI** (`.github/workflows/ci.yml`): compile, test, SonarCloud analysis, Trivy SCA — triggers on push to `main`/`develop` and PRs.
- **Release** (`.github/workflows/release.yml`): publishes JAR to GitHub Packages when commit message contains `Release-Trigger: true` on its own line.

## Documentation

Full architecture, ADR, backlog → [pivot-docs](https://github.com/PIVOT-PLATFORM/pivot-docs)
