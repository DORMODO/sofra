# Sofra public demo

The Worker serves a Next.js static export and the public preview API from one origin. It does not proxy to the local Java stack. The data in catalog.json mirrors the six fictional restaurants in DemoCatalog.java.

Build from the repository root with Node.js 24.

```sh
npm ci --prefix frontend
node live/api.test.mjs
node live/export.mjs
node live/bundle.mjs
```

The final command generates an ES module at `live/worker.mjs` for a Workers-compatible runtime. It includes the exported pages, their assets and the API. Account-management screens, local environment files and uploads are excluded. No cloud credentials are required to build.

The preview uses a separate Secure, HttpOnly cookie per restaurant. The server treats its contents as untrusted input. Clearing site cookies resets the visitor's changes. This is a private simulator for trying review workflows. It provides neither authenticated ownership nor a shared review database.
