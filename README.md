# 📦 Activity Master Client

[![CI](https://github.com/Activity-Master/Client/actions/workflows/maven-verify.yml/badge.svg)](https://github.com/Activity-Master/Client/actions/workflows/maven-verify.yml)
[![Issues](https://img.shields.io/github/issues/Activity-Master/Client)](https://github.com/Activity-Master/Client/issues)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](https://github.com/Activity-Master/Client/pulls)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)
[![JDK](https://img.shields.io/badge/JDK-25%2B-0A7?logo=java)](https://openjdk.org/projects/jdk/25/)
[![Build](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven)](https://maven.apache.org/)

<!-- Tech icons row -->
![Vert.x](https://img.shields.io/badge/Vert.x-5-4B9?logo=eclipsevertdotx&logoColor=white)
![Hibernate Reactive](https://img.shields.io/badge/Hibernate-Reactive-59666C?logo=hibernate)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15+-4169E1?logo=postgresql&logoColor=white)
![Guice](https://img.shields.io/badge/Guice-Enabled-2F4F4F)
![Guiced](https://img.shields.io/badge/GuicedEE-Client-0A7)

Client Library for the Activity Master.

Public persistence APIs accept `Mutiny.StatelessSession`. Stateful
`Mutiny.Session` methods are internal implementation details. See
[Session API visibility](docs/architecture/session-api.md).

## ✨ Features
- Guiced-based client services for Activity Master FSDM operations
- CRTP-style fluent builders and DTOs for type-safe request composition
- Reactive integrations (Vert.x 5 + Mutiny) for async flows
- Token cache helpers and secure propagation of SecurityToken metadata
- JPMS-friendly with ServiceLoader discovery for modules and binders

## 📦 Install (Maven)
Add the dependency to your Maven project. Versions are managed via the parent/BOM.

```xml
<dependency>
  <groupId>com.activity-master</groupId>
  <artifactId>activity-master-client</artifactId>
</dependency>
```

## 🚀 Quick Start
1. Add the dependency above to your app.
2. Register the client module in your Guiced bootstrap (e.g., include `ActivityMasterClientModuleInclusion`).
3. Copy `.env.example` to `.env` and fill in required values.
4. Build and run tests:

```bash
mvn -B clean verify
```

## System provisioning

`com.guicedee.activitymaster.fsdm.client.services.systems.SystemProvisioningContext`
carries the provisioned system and its taxonomy reader token alongside the enterprise's
ActivityMaster system and bootstrap credential. Use `identity().getId()` for the direct
read grant. Reserve `activityMasterIdentity()` for lifecycle provisioning. Runtime
authorization requires the verified actor's credential.

## ⚙️ Configuration
Environment variables follow the Rules Repository guidance (`rules/generative/platform/secrets-config/env-variables.md`). Common keys used in local/CI contexts:
- POSTGRES_APP_PASSWORD
- KEYCLOAK_ADMIN_PASSWORD
- JWT_TEST_TOKEN
- USERNAME, USER_TOKEN (for automation/publishing flows where applicable)

Keep secrets out of version control. Use `.env` locally and GitHub Actions Secrets in CI.

## 🧩 JPMS & SPI
- JPMS-ready; ServiceLoader is used for module/binder discovery.
- Follow RULES and the architecture docs to wire the module correctly within host apps.

## Rules Repository Adoption
This repository consumes the `rules/` submodule as the canonical set of enterprise RULES, GUIDES, and GLOSSARY artifacts; host-specific docs (PACT/RULES/GUIDES/IMPLEMENTATION/GLOSSARY) live at the repo root and link back to the submodule.

## Documentation Home
- PACT - [`PACT.md`](PACT.md) defines this collaboration and stage gates.
- RULES - [`RULES.md`](RULES.md) declares scope, stack references, and traceability mandates.
- GLOSSARY - [`GLOSSARY.md`](GLOSSARY.md) follows the topic-first precedence policy and links to every referenced topic glossary.
- GUIDES - [`GUIDES.md`](GUIDES.md) explains how to apply the RULES and maps the API surface to the submodule topics.
- IMPLEMENTATION - [`IMPLEMENTATION.md`](IMPLEMENTATION.md) captures the module layout, diagrams, and commit-ready traceability.
- Architecture - [`docs/architecture/README.md`](docs/architecture/README.md) indexes the C4/sequence/ERD diagrams produced via the Mermaid MCP server.

## How to Use These Rules
- Use the rules index at `rules/generative/data/activity-master/README.md` and the client topic index at `rules/generative/data/activity-master/client/README.md` when crafting prompts or adding features.
- Follow the modular rule files (lifecycle, builders, token cache, configuration, testing) under `rules/generative/data/activity-master/client/` and cross-link back to RULES/GUIDES/IMPLEMENTATION.
- Keep host docs and glossaries outside `rules/`; treat the submodule as read-only rules source material.

## Prompt Language Alignment & Glossary
- Topic-first: use the Activity Master glossary at `rules/generative/data/activity-master/GLOSSARY.md` as the authoritative list for this library; link from the host `GLOSSARY.md` instead of duplicating terms.
- Preserve canonical names (Activity Master Client, System token cache, CRTP query builders, Mutiny Session, Token Cache) in prompts and code comments.
- Reference Mermaid MCP-rendered diagrams under `docs/architecture/` to maintain traceability when describing flows.

## Architecture & Prompt Reference
Use the diagrams in `docs/architecture/` (context + container + component plus sequences/ERD) to understand the system boundaries before editing code. Every diagram is a Mermaid source rendered via `https://mcp.mermaidchart.com/mcp`. The prompt/tracing anchor lives in `docs/PROMPT_REFERENCE.md`.

## Getting Started
- Add the Maven artifact `com.activity-master:activity-master-client` (see `pom.xml`) to your Guiced module.
- Register the client via `ActivityMasterClientModuleInclusion` and rely on `IActivityMasterService` plus the supporting service APIs (`ISystemsService`, `IEnterpriseService`, etc.).
- Cache tokens through the built-in `SYSTEM_TOKEN_CACHE` helper and respect CRTP fluent setters when chaining builders.

## Configuration
- Copy `.env.example` as your local `.env` file; keep the keys and prefixes aligned with `rules/generative/platform/secrets-config/env-variables.md`.
- Inject PostgreSQL credentials, token secrets, and logging toggles via Terraform or GitHub Actions secrets before deployment.

## CI & Secrets
- GitHub Actions (see `.github/workflows/ci.yml`) wires the shared Guiced workflow and expects secrets such as `USERNAME`, `USER_TOKEN`, `SONA_USERNAME`, `SONA_PASSWORD`, `POSTGRES_APP_PASSWORD`, `KEYCLOAK_ADMIN_PASSWORD`, and `JWT_TEST_TOKEN`.
- Jacoco/BrowserStack coverage, health endpoints, and Log4j2 configuration all follow their respective rule guide links inside `rules/generative/platform/`.

## 🧰 Troubleshooting & Best Practices
- Ensure `.env` is present for local runs and that all required variables are set.
- Initialize the `rules/` submodule if you need to navigate referenced docs.
- Keep Stage 1/2 documentation updated before changing implementation code.

## Repository & Links
- GitHub: https://github.com/Activity-Master/Client
- Issues: https://github.com/Activity-Master/Client/issues
- Pull Requests: https://github.com/Activity-Master/Client/pulls

## Stage Gates & Diagrams
Blanket approval was granted for this run, so documentation stages proceed without STOP waits. Always reference the Mermaid MCP server when discussing diagrams to maintain traceability from PACT + RULES + GUIDES + IMPLEMENTATION + `docs/architecture/*`.

### Event link projections

Use `warehouse.event(scope, id)` when the event key comes from a derived table and the warehouse supplies the owner. Use `warehouse.eventRow(scope, event)` when correlating to a mapped event. Always scope the outer row. Use `involves(party)`, `typeNamed(expected).exists()` and `fieldsNamed(name).matching(field -> field.eqParameter("value", String.class, "value")).exists()` for candidate selection. Additional type names must all match the same row. Field names are alternatives. Apply grants, classification concept and effective windows separately.

Use `EventProjection.leftFields(warehouse, event)` to retain missing fields for ranking. `countRows(name)` counts matching rows even if the value is null. `ClassificationValues.columns` projects maxima with lower-case aliases. `WarehouseProjection.coreSystem` resolves the enterprise's taxonomy owner and deliberately fails on duplicates.

### Warehouse mutations

For a parent whose entire audience the caller owns, use `GrantReconciliation.forRecipients(session, enterprise, writer, tokenIds, Right.READ, Right.UPDATE)` and `replaceAll(GrantReconciliation.RESOURCE, parentId, SecurityException::new)`. Use `RESOURCE_DATA` for ResourceItemData or a matching mapped `Target(parent, grants)`. Run sequentially under the existing ownership lock and stateless transaction. Resolve and authorize the full roster first. Existing grants are scoped by enterprise and parent across writers. Never use this replacement for a partial audience or writer-specific ownership.

When an authorized resource must have exactly one data row and both share the same full audience, use `replaceResourceAndData(resourceId, SecurityException::new)`. This checks the scoped data ID and both grant sets at one statement time before any writes. Missing or ambiguous data fails. Only mismatched sets are replaced. Keep the ownership lock and stateless transaction through both writes.

The comparison counts all unexpired rows including future rows, matches exact current rights and checks distinct recipients. Empty input revokes all unexpired grants. Repeated tokens keep their input multiplicity on insertion. The parent supplies the active flag. The writer stamps the system and source system, the source UUID is zero and the grant table supplies date defaults. Check those conventions for each new target. Keep roster sizes bounded and test rollback if a later parent fails.

Construct `new WarehouseMutation(Mutation.on(session), enterprise, system)` in the caller's transaction. Use `row(id, source, flag, at, until)` to stamp provenance and UTC dates. Preserve domain-specific end times and source keys. `WarehouseMutation.grant` sets all four permission flags from an explicit set of rights. Batch distinct readers with identical row shapes and require the exact insert count. Keep asymmetric rights separate for each recipient.

`touch`, `end` and `delete` constrain enterprise and system. Add the intended row keys and authorization before executing. `copyFact` retains the source flag and end date. `copyReadGrants` keeps each previous token's read flag and validity window, including denied and expired grants, and clears create, update and delete. Require one fact and a nonempty audience. These helpers do not perform actor admission.

### Service and entity builders

Across ActivityMaster domains, start with the service interface for the mapped entity. Prefer an injected service. Where the application already has a Guice context, the equivalent lookup is

```java
ISecurityTokenService<?> tokens = IGuiceContext.get(ISecurityTokenService.class);
var token = tokens.get();
var builder = token.builder(session);
```

Apply the same pattern to party, classification, event, resource and other entity services. Check each interface for the actual factory, returned entity contract and available filters. SecurityTokenService.get() creates a fresh instance locally. IEventService.get() returns a Uni, so chain from it before calling the entity builder. In this checkout ClassificationService.get() exists on the implementation only. Check the client contract before calling get() through an interface. A builder terminal such as get(), exists() or getCount() executes when its reactive result is subscribed. Choose one terminal for the requested result and use a fresh builder for a different operation. Keep the caller's stateless session. Avoid bootstrapping a global injector inside a query plan.

For correlated projections, call `inProjection(p, scope)` on a fresh entity builder before filtering, or use its scoped constructor in a cached definition. Use `onRow(p, join)` for a mapped join. Call `asPredicate()` once so the owning projection incorporates hooks, joins, mandatory restrictions and their parameters. A raw `getFilters()` copy loses this lifecycle. For example, `new SecurityTokenQueryBuilder(p, count).withPrincipal(enterprise, canonical.get("token_id")).withKinds(kind -> active(count, kind), "User", "Identity").asPredicate()` pins an enterprise and token ID. Validate the canonical binding separately. Use `betweenParties(parent, child)` for directed edges.

`inActiveRange()` and `inVisibleRange()` test name sets. The active set includes Pending. Flag builders filter their own name and warehouse builders use the associated flag. Neither range enforces access or dates. For a grant flag, use `withAccess(flagId, enterprise, clock)`. For an exact Active fact add `withName("Active")` before `asPredicate()`. Also scope the owning row and check its own `effectiveAt(clock)` using the same statement time. Keep access, name ranges and read/write permissions separate. Use `Projection.select` for bound `canRead` or `canWrite` restrictions and avoid capturing actor data in a cached plan.

### Recursive role traversal

`IQueryBuilderSecurity.roles` builds an inherited membership CTE in the
caller's Hibernate Criteria query. The following policy is used by NE1
connections. Choose the kinds and limit that apply to the owning feature.

```java
var admitted = IQueryBuilderSecurity.roles(cb, query, model, this::live)
        .fromKinds("User", "Identity")
        .excludingParentKinds("System", "Plugin", "Application")
        .maxDepth(31)
        .admit("admitted", eligible);
```

The lifecycle function receives the current CTE query and row. Check the
enterprise, active flag and effective window at database statement time.
It runs on seed tokens and their classifications, then on every edge, parent
token and parent classification. The eligibility function receives the seed
query and token. Pin the verified identity or the authorized set of participants
there. Neither callback opens a session.

The result projects `origin`, `credential`, `member` and `depth`. Match grants
to `member` and retain both identity pins for multi-participant checks. The
seed is at depth zero. The maximum is inclusive. Excluded parents cannot be
used as intermediate roles. The explicit depth limit bounds cycles because
UNION DISTINCT treats different depths as distinct rows. Keep the policy
constant for a cached shape. Rebuild the traversal in each statement definition.

### Warehouse classification values and grants

Use `WarehouseProjection.named(p, "enterprise", "systemKey")` for named
ownership parameters. A `ClassificationValues` instance shares a prefix
expression across text-valued classification links in one projection.

```java
var values = new ClassificationValues(p, p.cb().parameter(String.class, "prefix"));
var reference = values.max(link, kind, "Reference");
var occurrences = values.count(link, kind, "Occurred");
var timestamp = values.instant(link, "Occurred");
```

`max` compares text. `count` excludes null values and includes duplicates.
`countSuffixes` strips the prefix length from already scoped names. It does
not validate ownership, concept or prefix. `instant` guards the cast by
the linked classification name. Keep the existing joins, scope checks and
authorization in the projection.

`IQueryBuilderSecurity.matchingGrant` starts a grant predicate for a base ID,
owning system, grant lifecycle, permission attribute and admitted token ID.
Supply the complete enterprise, flag and time predicate for the grant.
When traversing multiple actors, add origin and credential pins before
calling `build()`. Select permission attributes from trusted code.

### Scoped warehouse projections

Create a `WarehouseProjection` inside an EntityAssist projection from the
enterprise and system parameter expressions. Reuse those expressions in
each nested lookup. For example, an invitation can require exactly one creator
link and a grant for that specific link.

```java
var warehouse = new WarehouseProjection(p, enterprise, system);
var creators = warehouse.links(query, "EventXInvolvedParty", "eventID", event);
var granted = creators.where((scope, link) -> allowed.contains(scope, link.get("id")));
var valid = cb.and(warehouse.inScope(event), cb.equal(creators.count("id"), 1L), granted.exists());
```

`links` matches the associated parent ID, enterprise and system. Scope the
parent to the caller separately. `inScope(event, field, kind)` also checks
ownership of each related row. `leftJoinInScope` keeps ownership restrictions
in the join condition so missing metadata cannot hide malformed rows.
These helpers apply to mapped warehouse associations.

Use `IQueryBuilderSCD.effectiveAt` with `p.statementTime(Instant.class)` for
inclusive-start, exclusive-end windows. `IQueryBuilderFlags.accessibleFlag`
checks the enterprise, allow-access bit and flag window.
`IQueryBuilderFlags.currentAccessFlags` shares those flag keys in a named
statement CTE. Continue checking the owning row's dates, enterprise and
actor grants. Named visibility ranges and access eligibility are separate policies.

### Stateless relationship writes

Classification reuse keeps the existing value. Update uses the existing
history-preserving update path. Single classification and resource links use
restricted grants when security is enabled. Initial enterprise identity setup
can precede group-folder creation while security is disabled. Runtime lookup
failures propagate. The seven client tests and Core account, password and
relationship security fixtures exercise these paths. Run Maven verify with
JDK 25 and use the matching Core snapshot for integration coverage.
