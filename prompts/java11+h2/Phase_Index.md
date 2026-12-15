# Phase Prompts Index

Place these files in `docs/phase-prompts/`. Use one prompt per run, in order.
Each prompt says WHAT to build. The agent file (`.github/agents/ecommerce-fullstack-java11-h2.agent.md`) holds the RULES.

| Phase | Prompt | Status |
|---|---|---|
| 1 | Bootstrap | updated |
| 2 | Product Module | updated |
| 3 | User Module | updated |
| 4 | Authentication | updated |
| 5 | Cart | updated |
| 6 | Order | updated |
| 7 | Inventory | NEW |
| 8 | Payment | updated |
| 9 | Notification | updated |
| 10 | Search and Pagination | updated, renamed file |
| 11 | Customer Frontend | updated (TypeScript, checkout, tests) |
| 12 | Seller Backend | NEW |
| 13 | Seller Dashboard | NEW |
| 14 | Admin Backend | NEW |
| 15 | Admin Dashboard | NEW |
| 16 | Full Integration Testing | NEW |
| 17 | SonarQube and Code Quality | NEW |
| 18 | Security Hardening | NEW |
| 19 | Performance Optimization | NEW |
| 20 | Docker and Local Deployment | NEW |
| 21 | Production Readiness | moved from old Phase 12, merged with agent Phase 20 |
| 22 | Final Project Review | moved from Final Prompt |

How to run: in VS Code chat select the agent, then paste the prompt text (or attach the file).
After each phase the agent stops and waits for `APPROVE COMMIT`, then `APPROVE PUSH`.
