# Production Readiness Learning Notes

- A response contract change should be made at a clear boundary. Controllers explicitly declare `ApiResponse<T>`, which keeps OpenAPI response schemas aligned with runtime JSON.
- Spring Security filter-chain failures happen before MVC advice, so authentication and access-denied handlers must serialize the API's error model independently.
- Environment placeholders without fallback secrets make misconfiguration visible at startup. Test credentials belong only in the test profile.
- Access checks must constrain the query as well as the route: user lookup combines the requested ID with the authenticated email, and order/cart/payment operations are owner-scoped.
- Fetch graphs and targeted indexes solve different performance problems: fetch graphs reduce repeated relationship reads; indexes reduce database work for matching/filtering.
- API DTO validation should reflect storage precision and domain constraints, such as positive identifiers and two-decimal currency values.
