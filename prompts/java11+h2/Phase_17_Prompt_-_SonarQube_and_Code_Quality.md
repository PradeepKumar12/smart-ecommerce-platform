# PHASE-17: SONARQUBE AND CODE QUALITY

Check first: which Java version does the installed SonarQube need? Recent server versions may need Java 17. If it cannot run locally, report that and use free alternatives (SonarLint, SpotBugs, PMD, Checkstyle, ESLint with TypeScript rules, OWASP Dependency-Check). Do not claim a SonarQube result you did not get.

Analyze:

- Static code analysis (backend and frontend)
- Java null-safety warnings
- TypeScript warnings
- Code smells
- Duplicate code
- Unused code
- Security hotspots
- Test coverage (JaCoCo for Java, Vitest coverage for frontend)
- Dependency review

Rules:

- Fix real issues. Do not suppress legitimate warnings.
- Verify references before deleting any code (see agent file cleanup rules).
- No unrelated large refactoring.

Generate docs/code-quality-report.md: issues found, fixed, remaining, coverage numbers.

Verify: `mvn clean verify`, `npm run build`, `npm run lint`.

Stop after Code Quality.
