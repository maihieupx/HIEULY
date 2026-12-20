import type { Env, JwtPayload } from "./types";

const encoder = new TextEncoder();
const decoder = new TextDecoder();

const DEV_FALLBACK_SECRET = "hieuly-dev-only-jwt-secret-change-in-production";

function base64UrlEncode(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.byteLength; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlDecode(str: string): Uint8Array {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (str.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function getHmacKey(secret: string): Promise<CryptoKey> {
  return crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign", "verify"],
  );
}

export async function signJwt(userId: string, email: string, env: Env, ttlSeconds = 60 * 60 * 24 * 30): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlEncode(encoder.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const payload: JwtPayload = { sub: userId, email, iat: now, exp: now + ttlSeconds };
  const payloadB64 = base64UrlEncode(encoder.encode(JSON.stringify(payload)));
  const signingInput = `${header}.${payloadB64}`;

  const key = await getHmacKey(env.JWT_SECRET || DEV_FALLBACK_SECRET);
  const sig = await crypto.subtle.sign("HMAC", key, encoder.encode(signingInput));
  return `${signingInput}.${base64UrlEncode(new Uint8Array(sig))}`;
}

export async function verifyJwt(token: string, env: Env): Promise<JwtPayload | null> {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    const [headerB64, payloadB64, sigB64] = parts;
    const signingInput = `${headerB64}.${payloadB64}`;

    const key = await getHmacKey(env.JWT_SECRET || DEV_FALLBACK_SECRET);
    const sigBytes = base64UrlDecode(sigB64);
    const valid = await crypto.subtle.verify("HMAC", key, sigBytes, encoder.encode(signingInput));
    if (!valid) return null;

    const payload = JSON.parse(decoder.decode(base64UrlDecode(payloadB64))) as JwtPayload;
    if (!payload.sub || !payload.exp) return null;
    if (payload.exp < Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch {
    return null;
  }
}

export interface GoogleTokenInfo {
  sub: string;
  email: string;
  name: string;
  picture: string;
  aud?: string;
  email_verified?: string;
}

export async function verifyGoogleIdToken(idToken: string, expectedClientId?: string): Promise<GoogleTokenInfo | null> {
  try {
    const url = `https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`;
    const res = await fetch(url);
    if (!res.ok) return null;
    const data = (await res.json()) as Partial<GoogleTokenInfo> & { error_description?: string };
    if (!data.sub || !data.email) return null;
    if (expectedClientId && expectedClientId.trim().length > 0 && data.aud !== expectedClientId.trim()) {
      return null;
    }
    return {
      sub: data.sub,
      email: data.email.toLowerCase(),
      name: data.name || data.email.split("@")[0],
      picture: data.picture || "",
      aud: data.aud,
      email_verified: data.email_verified,
    };
  } catch {
    return null;
  }
}

export function generateInviteCode(length = 6): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = new Uint8Array(length);
  crypto.getRandomValues(bytes);
  let code = "";
  for (let i = 0; i < length; i++) {
    code += alphabet[bytes[i] % alphabet.length];
  }
  return code;
}

export function generateId(): string {
  return crypto.randomUUID();
}
