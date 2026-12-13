# CabShare Push Worker (Free Tier, Zero Credit Card)

Provides background **FCM HTTP v1** push notifications and weekly cleanup on Cloudflare Workers Free Tier (100,000 requests/day, no billing card required).

## Setup
1. `cd cloudflare-worker && npm install`
2. `npx wrangler login`
3. In Firebase Console -> Project Settings -> Service accounts -> **Generate new private key** (JSON). Keep it outside git!
4. Upload the secret:
   ```powershell
   npx wrangler secret put FIREBASE_SERVICE_ACCOUNT_JSON
   ```
5. Set `FIREBASE_PROJECT_ID` in `wrangler.toml` (`[vars]`) or via `npx wrangler secret put FIREBASE_PROJECT_ID`.
6. Deploy:
   ```powershell
   npm run deploy
   ```
7. Copy the deployed `https://cabshare-push-worker.<your-subdomain>.workers.dev` URL into root `local.properties` as `PUSH_WORKER_URL`.
