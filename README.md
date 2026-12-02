
## End-to-end tests (Playwright)

```
docker compose up -d --build          # needs a populated .env
cd e2e && npm install && npx playwright install chromium
E2E_BASE_URL=http://localhost:8088 E2E_ADMIN_USER=admin E2E_ADMIN_PASSWORD=<bootstrap admin password> npx playwright test
```
