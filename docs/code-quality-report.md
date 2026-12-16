# Phase 17 — Code Quality Report

**Generated:** 2026-12-16T11:53:18+05:30
**Target:** Smart E-Commerce Platform
**Runtime:** OpenJDK 11.0.19

## Summary

SonarQube and `sonar-scanner` are not installed in this environment. No SonarQube analysis or security-hotspot result is claimed. Since no installed server version was found, its Java runtime requirement could not be verified. Free local alternatives were used for static analysis, tests, coverage, and frontend dependency review.

| Area | Result |
|---|---|
| Backend build and tests | `mvn clean verify` passed: 131 tests, 0 failures, 0 errors, 0 skipped |
| Java line / branch coverage | JaCoCo 0.8.12: 76.38% / 59.01% |
| Java static analysis | PMD 3.26.0: 5 findings before cleanup, 0 afterward; SpotBugs 4.8.6.6: 38 priority-2 findings requiring manual review |
| Frontend build and lint | `npm run build` and `npm run lint` passed; no Oxlint warnings |
| Frontend tests and coverage | 19 test files, 34 tests passed; 34.39% lines, 33.15% statements, 38.81% branches, 28.02% functions |
| Frontend dependency audit | `npm audit`: 0 vulnerabilities |
| SonarQube | Not available; no SonarQube result |

## Issues Found and Fixed

PMD reported five low-priority cleanup findings:

- Removed the unused `RegisterUserRequest` import from `SellerService`.
- Removed a redundant same-package `ApiResponse` import from `HealthController`.
- Replaced redundant fully qualified names for `Payment`, `Query`, and `Param` with their existing imports.

PMD reports zero remaining findings after these changes. No production behavior was changed, and no warning suppressions were added.

## Coverage

JaCoCo is configured to create `backend/target/site/jacoco/` during `mvn verify`. The frontend has a `test:coverage` script using Vitest's V8 provider; its generated `frontend/coverage/` output is ignored by Git.

Frontend coverage is low overall, and the admin and seller page modules are not exercised by the current component suite. Coverage is evidence of execution, not a quality threshold; additional page and workflow tests remain worthwhile.

## Static Analysis Notes

SpotBugs reported:

- 20 `EI_EXPOSE_REP2` findings
- 17 `EI_EXPOSE_REP` findings
- 1 `CT_CONSTRUCTOR_THROW` finding

These are priority-2 warnings, primarily involving constructor-injected dependencies, JPA relationships, and collection-backed response objects; the constructor warning is from fail-fast JWT configuration validation. They were reviewed but not broadly suppressed or changed because no safe, uniform refactor was justified. Individual response-collection findings may merit defensive-copy review if these DTOs become shared mutable objects.

TypeScript compilation passed as part of the Vite build. Java compilation and tests passed. No dedicated Java nullness analyzer or SonarQube security-hotspot analysis was available.

## Dependency Review and Remaining Issues

- The full npm audit returned zero known vulnerabilities for the lockfile.
- Maven's resolved dependency tree was inspected. The project remains on Spring Boot 2.7.18, which is past open-source support; no framework or dependency upgrades were made in this phase.
- No Java dependency CVE scanner was configured or run, so this report does not claim a clean Java CVE scan.
- Maven emitted PKIX certificate-chain warnings while attempting to read metadata from Spring release, snapshot, and milestone repositories. `mvn clean verify` still completed successfully using resolved dependencies.
- SonarQube, Checkstyle, ESLint, and a Java nullness analyzer were not configured/available. Oxlint, PMD, SpotBugs, JaCoCo, Vitest coverage, Maven verification, and npm audit were used instead.

## Commands Executed

```text
backend: mvn.cmd clean verify
backend: mvn.cmd -q -DskipTests org.apache.maven.plugins:maven-pmd-plugin:3.26.0:pmd
backend: mvn.cmd -q -DskipTests com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:spotbugs
backend: mvn.cmd -q dependency:tree "-DoutputFile=target/dependency-tree.txt"
frontend: npm.cmd run test:coverage
frontend: npm.cmd run build
frontend: npm.cmd run lint
frontend: npm.cmd audit
```
