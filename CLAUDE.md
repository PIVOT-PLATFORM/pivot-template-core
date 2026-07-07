# CLAUDE.md — pivot-{module}-core

> **Template file.** Replace `{module}` (lowercase) and `{Module}` (PascalCase) with your
> module name throughout this file after cloning the template.
> Example: `{module}` → `collaboratif`, `{Module}` → `Collaboratif`.

## Projet

**pivot-{module}-core** — backend Spring Boot du domaine {Module} dans la suite collaborative PIVOT.

Rôle : implémenter la logique métier du domaine `{module}`, exposer son API REST, gérer son schéma
BDD `{module}`, et s'enregistrer dans le registre de modules pivot-core via `PivotModule`.

**Dépendance clé :** `fr.pivot:pivot-core-starter` (GitHub Packages) — fournit :
- Interface `PivotModule` + registre modules
- `TenantContext` / `TenantContextHolder` / `@TenantAware`
- `ModuleFlywayConfigurer` (gestion Flyway schéma `{module}`)
- Entités partagées : `Team`, `TeamMember` (schéma `public`)
- Config Spring Security (opaque tokens + OIDC resource server)

**Ce repo ne contient pas :** l'authentification, la gestion des tenants/users/teams (dans
`pivot-core`), le frontend Angular (dans `pivot-{module}-ui`).

---

## Communication

Concise et directe. Techniquement précise. Pas de récapitulatifs inutiles.

---

## Stack technique

| Couche | Technologie |
|--------|-------------|
| Backend | Java 25 · Spring Boot 4.x · Maven · `--release 24` (pas de preview features) |
| BDD | PostgreSQL · Spring Data JPA · Flyway (schéma `{module}`) |
| Auth | Via `pivot-core-starter` — opaque tokens + OIDC resource server |
| Tests | JUnit 5 · Mockito · Testcontainers (TI) |
| CI/CD | GitHub Actions · SonarCloud · GitHub Packages (Maven) |

---

## Structure du dépôt

```
pivot-{module}-core/
├── pom.xml                                 ← single-module Maven JAR
├── src/
│   ├── main/
│   │   ├── java/fr/pivot/{module}/
│   │   │   ├── {Module}Application.java   ← @SpringBootApplication
│   │   │   └── module/
│   │   │       └── {Module}PivotModule.java ← implements PivotModule
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   │           └── V1__init_{module}.sql  ← CREATE SCHEMA IF NOT EXISTS {module}
│   └── test/
│       └── java/fr/pivot/{module}/
│           └── {Module}ApplicationTests.java
├── .github/
│   ├── actions/setup-java/action.yml      ← composite action (Java 25 Temurin + cache)
│   └── workflows/
│       ├── ci.yml                         ← compile + test + sonar + trivy
│       └── release.yml                   ← mvn deploy → GitHub Packages
└── CLAUDE.md
```

---

## Contrat de module (PivotModule)

```java
public interface PivotModule {
    String getId();                        // "{module}" — identifiant unique
    String getName();                      // "{Module}" — nom affiché en UI
    String getVersion();
    boolean isEnabled(TenantContext ctx);  // activable par admin tenant
}
```

- Implémentation annotée `@Component` — auto-détectée et enregistrée au démarrage
- Module désactivé = 403 côté API + module non chargé côté Angular
- Aucune logique inter-module directe — bus d'événements (`ApplicationEventPublisher`)
- Changement de contrat de module = **hard block Gate 4 + Breaking Point 2**

---

## Architecture BDD — schéma `{module}`

- `pivot-core` gère le schéma `public` (tenants, users, teams, access_tokens)
- Ce repo gère uniquement le schéma `{module}` via Flyway (via `ModuleFlywayConfigurer`)
- FK cross-schéma autorisées **uniquement** vers `public.tenants(id)` et `public.teams(id)`
- Ne jamais référencer d'autres schémas modules directement

**Migrations Flyway — fichier V1 unique avant la BETA :** tant que le schéma n'est pas stabilisé,
tout changement de schéma est plié dans l'unique `V1__init_{module}.sql`. Ne pas créer de nouveau
fichier numéroté sans feu vert explicite du mainteneur.

---

## Authentification et isolation tenant

- `tenantId` extrait **exclusivement** du `TenantContext` (injecté depuis le token porteur)
- N'accepte **jamais** un `tenantId` ou `userId` venant du body, query param ou header custom
- Appartenance invalide → **404** (ne pas confirmer l'existence cross-tenant)
- Test TI cross-tenant **obligatoire** sur chaque endpoint

---

## CI/CD

**CI (`ci.yml`)** — déclenché sur push `main`/`develop` et PRs :
1. Compile + Checkstyle
2. Tests + coverage JaCoCo
3. SonarCloud (après tests)
4. Trivy SCA (audit dépendances)

**Release (`release.yml`)** — déclenché sur push `main` avec `Release-Trigger: true` :
- `mvn deploy` → GitHub Packages (`https://maven.pkg.github.com/PIVOT-PLATFORM/pivot-{module}-core`)

**GitHub Packages auth (local)** — `~/.m2/settings.xml` :
```xml
<settings>
  <servers>
    <server>
      <id>github-pivot-core</id>
      <username>YOUR_GITHUB_USERNAME</username>
      <password>YOUR_GITHUB_PAT</password>  <!-- scope: read:packages -->
    </server>
  </servers>
</settings>
```

---

## Workflow — Branches

| Préfixe | Usage |
|---------|-------|
| `feat/{us-id}-{slug}` | Implémentation d'une US |
| `feat/{en-id}-{slug}` | Implémentation d'un Enabler |
| `fix/{id}-{slug}` | Correction bug |
| `chore/{slug}` | CI, deps, config |

- Jamais de travail direct sur `main`
- Une branche = un item de sprint
- Rebase avant merge → squash WIP

---

## Workflow — Commits

Format **Conventional Commits** (`type(scope): message`).

Co-author sur chaque commit :
```
Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>
```

---

## Gates ACDD

| Gate | Moment | Seuils |
|------|--------|--------|
| **1 — READINESS** | Avant implémentation | = 100 → procéder · < 100 → PO Agent réécrit ACs |
| **2 — COVERAGE** | Par commit | ≥ 85 → continuer · 70–84 → compléter tests · < 70 → stop |
| **3 — QUALITY** | Après CI verte | Hard blocks : secret Gitleaks, label `security`/`breaking-change` |
| **4 — MERGE CONFIDENCE** | Avant merge | = 100 → MERGE_AUTONOMOUS · 60–99 → MERGE_DOCUMENTED · < 60 → Breaking Point 2 |

---

## Règles absolues

| Interdit | Raison |
|----------|--------|
| `--no-verify` | Contourne les hooks qualité |
| `git push origin main` | Jamais — tout code passe par PR + review |
| `git add .` en bloc | Risque d'inclure `.env`, clés, binaires |
| Merger avec label `security` sans revue humaine | Hard block Gate 4 |
| Commiter `.env`, tokens, secrets | Exposition définitive |
| Entités JPA exposées directement en API | Fuite de schéma, IDOR |
| `tenantId` extrait du body/header | IDOR cross-tenant |
| Logique inter-module directe (sans event bus) | Couplage fort, impossible à désactiver |
| Implémenter sans US tracée dans pivot-docs | Perte de traçabilité |

---

## Boucles de problèmes — règle d'escalade

### Limite 10 commandes en échec successif

Si 10 commandes consécutives échouent :
1. Stopper la tâche courante
2. Poster un commentaire de gate avec `decision: ESCALATED`
3. Label `needs-human-review` + signal mainteneur
4. Proposer une alternative

### Règle 2 tentatives (stratégie identique)

Après 2 tentatives sans succès : stopper, commenter PR, signaler mainteneur.

---

## Référence

- Architecture générale, ADR, backlog → **pivot-docs**
- Contrat `pivot-core-starter` (interface PivotModule, TenantContext, ModuleFlywayConfigurer) → **pivot-core/CLAUDE.md**
- Frontend du domaine → **pivot-{module}-ui/CLAUDE.md**
