# Client

Angular 22 + Angular Material SPA. See the root `CLAUDE.md` for conventions.

```bash
npm run dev          # ng serve on :4200, proxies /api to the server on :5000
npm run build        # production build to dist/ (served by the server)
npm run build:stage  # production build labelled "Stage" (environment.stage.ts)
npm run lint         # angular-eslint
npm test             # Vitest via the Angular unit-test builder, once
npm run test:watch   # same, in watch mode
```
