/**
 * CabShare V2 Zero-Cost Background Notification & Maintenance Worker
 *
 * Runs on Cloudflare Workers Free Tier (100,000 req/day, no credit card required).
 * - Verifies caller Firebase ID tokens using Google's public JWKS (no firebase-admin needed).
 * - Sends FCM HTTP v1 push notifications using WebCrypto RS256 OAuth2 JWT exchange.
 */

export interface Env {
  // Store full Firebase Service Account JSON via: `wrangler secret put FIREBASE_SERVICE_ACCOUNT_JSON`
  FIREBASE_SERVICE_ACCOUNT_JSON: string;
  FIREBASE_PROJECT_ID: string;
}

interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

interface NotifyRequestBody {
  targetUid: string;
  title: string;
  body: string;
  type: string;
  rideId?: string;
  roomId?: string;
}

const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method !== "POST") {
      return jsonResponse({ error: "Method not allowed" }, 405);
    }

    const url = new URL(request.url);
    if (url.pathname !== "/notify") {
      return jsonResponse({ error: "Not found" }, 404);
    }

    const authHeader = request.headers.get("Authorization") ?? "";
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!idToken) {
      return jsonResponse({ error: "Missing Bearer Firebase ID token" }, 401);
    }

    try {
      const serviceAccount: ServiceAccount = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON);
      const projectId = env.FIREBASE_PROJECT_ID || serviceAccount.project_id;

      // 1. Verify caller's Firebase Auth ID token
      const callerUid = await verifyFirebaseIdToken(idToken, projectId);
      if (!callerUid) {
        return jsonResponse({ error: "Invalid Firebase ID token" }, 401);
      }

      const payload = (await request.json()) as NotifyRequestBody;
      if (!payload.targetUid || !payload.title || !payload.body) {
        return jsonResponse({ error: "Missing targetUid, title, or body" }, 400);
      }

      // 2. Mint OAuth2 access token for FCM + Firestore REST API
      const accessToken = await getGoogleAccessToken(serviceAccount, [
        "https://www.googleapis.com/auth/firebase.messaging",
        "https://www.googleapis.com/auth/datastore",
      ]);

      // 3. Read target user's fcmToken from Firestore REST API
      const fcmToken = await fetchUserFcmToken(projectId, payload.targetUid, accessToken);
      if (!fcmToken) {
        return jsonResponse({ sent: false, reason: "No FCM token registered for user" }, 200);
      }

      // 4. Dispatch FCM HTTP v1 notification
      const fcmRes = await fetch(
        `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${accessToken}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token: fcmToken,
              notification: {
                title: payload.title,
                body: payload.body,
              },
              data: {
                type: payload.type || "OTHER",
                rideId: payload.rideId || "",
                roomId: payload.roomId || "",
                senderUid: callerUid,
              },
            },
          }),
        }
      );

      const fcmBody = await fcmRes.json();
      if (!fcmRes.ok) {
        return jsonResponse({ sent: false, error: fcmBody }, 502);
      }

      return jsonResponse({ sent: true, fcmBody }, 200);
    } catch (err) {
      const message = err instanceof Error ? err.message : "Unknown error";
      return jsonResponse({ error: message }, 500);
    }
  },

  async scheduled(_event: ScheduledEvent, _env: Env, _ctx: ExecutionContext): Promise<void> {
    // Dev 2: Add weekly RTDB expired chat cleanup (>7 days past ride dateTime) here.
  },
};

async function fetchUserFcmToken(
  projectId: string,
  uid: string,
  accessToken: string
): Promise<string | null> {
  const docUrl = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/users/${encodeURIComponent(
    uid
  )}`;
  const res = await fetch(docUrl, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (!res.ok) return null;
  const doc = (await res.json()) as {
    fields?: { fcmToken?: { stringValue?: string } };
  };
  return doc.fields?.fcmToken?.stringValue ?? null;
}

async function verifyFirebaseIdToken(token: string, projectId: string): Promise<string | null> {
  const parts = token.split(".");
  if (parts.length !== 3) return null;

  const header = JSON.parse(decodeBase64Url(parts[0])) as { kid?: string; alg?: string };
  const claims = JSON.parse(decodeBase64Url(parts[1])) as {
    aud?: string;
    iss?: string;
    sub?: string;
    exp?: number;
  };

  const now = Math.floor(Date.now() / 1000);
  if (
    header.alg !== "RS256" ||
    !header.kid ||
    claims.aud !== projectId ||
    claims.iss !== `https://securetoken.google.com/${projectId}` ||
    !claims.sub ||
    !claims.exp ||
    claims.exp < now
  ) {
    return null;
  }

  const jwksRes = await fetch(GOOGLE_JWKS_URL);
  if (!jwksRes.ok) return null;
  const jwks = (await jwksRes.json()) as { keys: Array<JsonWebKey & { kid?: string }> };
  const jwk = jwks.keys.find((k) => k.kid === header.kid);
  if (!jwk) return null;

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );

  const signatureBytes = base64UrlToUint8Array(parts[2]);
  const signedData = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signatureBytes,
    signedData
  );

  return valid ? claims.sub : null;
}

async function getGoogleAccessToken(sa: ServiceAccount, scopes: string[]): Promise<string> {
  const iat = Math.floor(Date.now() / 1000);
  const exp = iat + 3600;

  const header = encodeBase64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claimSet = encodeBase64Url(
    JSON.stringify({
      iss: sa.client_email,
      scope: scopes.join(" "),
      aud: "https://oauth2.googleapis.com/token",
      iat,
      exp,
    })
  );

  const unsignedJwt = `${header}.${claimSet}`;
  const binaryKey = pemToArrayBuffer(sa.private_key);
  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    binaryKey,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );

  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    new TextEncoder().encode(unsignedJwt)
  );
  const assertion = `${unsignedJwt}.${encodeBase64Url(signature)}`;

  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${assertion}`,
  });

  const tokenData = (await tokenRes.json()) as { access_token?: string };
  if (!tokenData.access_token) {
    throw new Error("Failed to mint Google OAuth2 access token");
  }
  return tokenData.access_token;
}

function pemToArrayBuffer(pem: string): ArrayBuffer {
  const cleaned = pem.replace(/-----(BEGIN|END) PRIVATE KEY-----/g, "").replace(/\s/g, "");
  const bin = atob(cleaned);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes.buffer;
}

function encodeBase64Url(input: string | ArrayBuffer): string {
  const bytes =
    typeof input === "string" ? new TextEncoder().encode(input) : new Uint8Array(input);
  let bin = "";
  for (let i = 0; i < bytes.byteLength; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function decodeBase64Url(str: string): string {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  return atob(padded);
}

function base64UrlToUint8Array(str: string): Uint8Array {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  const bin = atob(padded);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

function jsonResponse(data: unknown, status: number): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
