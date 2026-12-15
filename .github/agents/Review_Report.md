# Review Report: Agent File and Phase Prompts

## Problems found

| # | Problem | Impact | Fix applied |
|---|---|---|---|
| 1 | Prompt numbers did not match agent roadmap from Phase 10 (prompt 10 = Search, agent 10 = Customer Frontend; prompt 11 = React, agent 11 = Seller Backend; prompt 12 = Production Readiness, agent 12 = Seller Dashboard) | Agent would build the wrong thing | Roadmap renumbered to 22 phases. Prompts 1-11 now match. Production Readiness moved to 21, Final Review is 22 |
| 2 | Phase 7 (Inventory) prompt missing | Overselling rules never enforced | New prompt with atomic deduction and concurrency test |
| 3 | No prompts for Seller, Admin, Integration, Sonar, Security, Performance, Docker | Agent roadmap had no runnable prompts | 8 new prompts (12-20) |
| 4 | Phase 11 React prompt said "React + Vite", agent requires TypeScript | JS code would break the agent rules | TypeScript, src/customer + shared, tests |
| 5 | Frontend prompt missed Checkout, Payment, Order Tracking, Profile | Customer portal incomplete | Added |
| 6 | Phase 12 prompt asked "Global API Response" | Wrapping responses breaks existing API and frontend | Changed to keep error shape, no envelope without approval |
| 7 | Phase 3 had no rule for role at registration | Client could self-register as ADMIN | Role always server-assigned CUSTOMER |
| 8 | Phase 3 with Spring Security starter would lock all endpoints early | Phase 2/3 APIs break | Use spring-security-crypto only until Phase 4 |
| 9 | Get All Users / Get User By Id stayed open forever | Personal data leak | Phase 4 restricts to self or ADMIN |
| 10 | Phase 4 had no roles and no JWT_SECRET startup validation | Conflicts with agent security rules | Added roles, secret validation, 401 vs 403 |
| 11 | Phase 1 did not say `backend/` folder | Agent tree expects backend/ | Added, plus profiles |
| 12 | H2 not in MySQL mode | Painful MySQL migration later | MODE=MySQL, MySQL-compatible Flyway |
| 13 | Orders had no price snapshot or transition rules | Old orders change when prices change | Snapshot fields and allowed transitions |
| 14 | Payment prompt had no idempotency detail or deterministic simulation | Hard to test | Idempotency-Key, deterministic rules |
| 15 | Notifications not stored | Phase 16 could not verify them | notifications table, AFTER_COMMIT listeners |
| 16 | Search sort fields open | Sort injection or 500 errors | Whitelisted sort fields |
| 17 | Agent: no frontend tests, no frontend security rules, no prompt vs agent conflict rule | Gaps | Added sections: Phase Prompt Handling, Frontend Rules, API Contract Rules, Known Platform Risks, frontend testing |
| 18 | Agent: Phase 12 Seller needs seller_id on products and order items, nothing planned | Data migration surprise | Phase 12 prompt plans nullable seller_id and backfill |
| 19 | Agent: admin creation not defined | No safe way to get first admin | ADMIN_EMAIL / ADMIN_PASSWORD from environment (Phase 14) |

## Risks to know (not changed)

- Spring Boot 2.7.x is past open-source end of support. Kept because you chose it. Reviewed in Phases 18 and 21. Upgrade only with your approval.
- Recent SonarQube servers may need Java 17. Phase 17 checks this and falls back to free alternatives.
- Docker may not be installed. Phase 20 reports unverified steps honestly.
- VS Code desktop notification cannot be guaranteed by the agent (already stated in your agent file).

## Things that were already good

- Stop-after-phase rule and APPROVE COMMIT / APPROVE PUSH flow
- BigDecimal rule, ownership validation, no secrets rule
- Modular monolith with DTOs and constructor injection
- Existing project protection rules
