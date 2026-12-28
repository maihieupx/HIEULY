import { Hono } from "hono";
import { cors } from "hono/cors";
import { generateId, generateInviteCode, signJwt, verifyGoogleIdToken, verifyJwt } from "./auth";
import type { AppVariables, CoupleRow, Env, RealtimeEvent, UserRow } from "./types";

export { CoupleRoomDO } from "./coupleRoom";

const app = new Hono<{ Bindings: Env; Variables: AppVariables }>();

app.onError((err, c) => {
  console.error("Unhandled Worker error:", err);
  const msg = err instanceof Error ? err.message : "Lỗi máy chủ nội bộ";
  return c.json({ error: msg }, 500);
});

app.use(
  "/api/*",
  cors({
    origin: "*",
    allowMethods: ["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
    allowHeaders: ["Content-Type", "Authorization"],
  }),
);

// Helper: broadcast realtime event to a couple's Durable Object room
async function emitToCouple(env: Env, coupleId: string, event: RealtimeEvent): Promise<void> {
  try {
    const id = env.COUPLE_ROOM.idFromName(coupleId);
    const stub = env.COUPLE_ROOM.get(id);
    await stub.fetch("https://couple-room/broadcast", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(event),
    });
  } catch (err) {
    console.error("Failed to broadcast to DO:", err);
  }
}

function formatUser(u: UserRow) {
  return {
    id: u.id,
    email: u.email,
    fullName: u.full_name,
    nickname: u.nickname,
    gender: u.gender || "",
    avatarUrl: u.avatar_url,
    coupleId: u.couple_id,
    createdAt: u.created_at,
  };
}

async function buildCoupleDto(env: Env, couple: CoupleRow) {
  const user1 = await env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(couple.user1_id).first<UserRow>();
  const user2 = couple.user2_id
    ? await env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(couple.user2_id).first<UserRow>()
    : null;
  return {
    id: couple.id,
    inviteCode: couple.invite_code,
    user1Id: couple.user1_id,
    user2Id: couple.user2_id,
    isLocked: couple.is_locked === 1,
    loveStartDate: couple.love_start_date,
    nicknameForUser1: couple.nickname_for_user1,
    nicknameForUser2: couple.nickname_for_user2,
    chatTheme: couple.chat_theme,
    vanishMode: couple.vanish_mode === 1,
    createdAt: couple.created_at,
    user1: user1 ? formatUser(user1) : null,
    user2: user2 ? formatUser(user2) : null,
  };
}

function formatChatMessage(row: Record<string, unknown>) {
  let reactions: Record<string, string> = {};
  try {
    reactions = JSON.parse(String(row.reactions_json || "{}"));
  } catch {
    reactions = {};
  }
  return {
    id: String(row.id),
    coupleId: String(row.couple_id),
    senderId: String(row.sender_id),
    msgType: String(row.msg_type || "text"),
    content: String(row.content || ""),
    mediaKey: String(row.media_key || ""),
    replyToId: row.reply_to_id ? String(row.reply_to_id) : null,
    reactions,
    isPinned: Number(row.is_pinned) === 1,
    isVanish: Number(row.is_vanish) === 1,
    isEdited: Number(row.is_edited) === 1,
    isUnsent: Number(row.is_unsent) === 1,
    seenAt: row.seen_at ? Number(row.seen_at) : null,
    createdAt: Number(row.created_at),
  };
}

function cleanBase64(input: string): string {
  return input.includes(",") ? input.split(",")[1] : input;
}

function base64ToUint8Array(input: string): Uint8Array {
  const cleaned = cleanBase64(input);
  const binary = atob(cleaned);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function putMedia(env: Env, key: string, rawBase64: string, contentType: string): Promise<void> {
  if (env.MEDIA) {
    const bytes = base64ToUint8Array(rawBase64);
    await env.MEDIA.put(key, bytes, { httpMetadata: { contentType } });
    return;
  }
  await env.DB.prepare(
    `INSERT OR REPLACE INTO media_blobs (key, content_type, data_base64, created_at) VALUES (?, ?, ?, ?)`,
  )
    .bind(key, contentType, cleanBase64(rawBase64), Date.now())
    .run();
}

async function getMedia(env: Env, key: string): Promise<Response | null> {
  if (env.MEDIA) {
    const obj = await env.MEDIA.get(key);
    if (!obj) return null;
    const headers = new Headers();
    obj.writeHttpMetadata(headers);
    headers.set("etag", obj.httpEtag);
    headers.set("cache-control", "public, max-age=31536000, immutable");
    return new Response(obj.body, { headers });
  }
  const row = await env.DB.prepare("SELECT content_type, data_base64 FROM media_blobs WHERE key = ?")
    .bind(key)
    .first<{ content_type: string; data_base64: string }>();
  if (!row) return null;
  const bytes = base64ToUint8Array(row.data_base64);
  return new Response(bytes, {
    headers: {
      "content-type": row.content_type || "image/png",
      "cache-control": "public, max-age=31536000, immutable",
    },
  });
}

function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

// ---------- Public Compliance Pages (Google Play Store) ----------
app.get("/privacy", (c) =>
  c.html(`<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Chính sách bảo mật — HIEULY</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; line-height: 1.65; color: #1f1635; background: linear-gradient(160deg, #f3eeff 0%, #fff0f7 100%); margin: 0; padding: 24px 16px; }
    .card { max-width: 760px; margin: 0 auto; background: rgba(255,255,255,0.88); backdrop-filter: blur(16px); border: 1px solid rgba(123,108,203,0.22); border-radius: 24px; padding: 28px; box-shadow: 0 12px 36px rgba(76,58,122,0.12); }
    h1 { margin-top: 0; color: #5b4bb7; font-size: 26px; }
    h2 { color: #5b4bb7; font-size: 18px; margin-top: 22px; }
    .en { border-top: 1px solid rgba(123,108,203,0.2); margin-top: 28px; padding-top: 16px; color: #433c59; }
    a { color: #c02678; }
    .meta { color: #665e7d; font-size: 13px; }
  </style>
</head>
<body>
  <div class="card">
    <h1>Chính sách bảo mật — HIEULY</h1>
    <p class="meta">Ứng dụng: <strong>HIEULY</strong> (<code>com.vn.hieuly</code>) • Cập nhật lần cuối: 21/12/2026</p>

    <h2>1. Dữ liệu chúng tôi thu thập</h2>
    <ul>
      <li><strong>Thông tin tài khoản Google:</strong> Khi bạn đăng nhập bằng Google Sign-In, chúng tôi chỉ thu thập địa chỉ email, họ tên, mã định danh Google (sub) và ảnh đại diện để tạo duy nhất một tài khoản cho mỗi người dùng.</li>
      <li><strong>Dữ liệu cặp đôi riêng tư:</strong> Phòng cặp đôi được khóa cứng cho tối đa 2 người bằng mã liên kết 6 ký tự. Dữ liệu gồm ngày bắt đầu yêu, biệt danh, hũ tâm trạng, wishlist (chủ đề, ảnh, ghi chú), tin nhắn &amp; sticker vẽ, lịch theo dõi chu kỳ (chỉ tài khoản nữ chỉnh sửa) và lời nhắc vẽ màn hình.</li>
    </ul>

    <h2>2. Mục đích sử dụng &amp; chia sẻ</h2>
    <p>Dữ liệu chỉ được dùng để đồng bộ hóa tính năng thời gian thực giữa bạn và người yêu đã ghép đôi. Chúng tôi <strong>không bán</strong>, <strong>không cho thuê</strong> và <strong>không chia sẻ</strong> dữ liệu cá nhân của bạn cho bên thứ ba hoặc mục đích quảng cáo.</p>

    <h2>3. Lưu trữ &amp; bảo mật</h2>
    <ul>
      <li>Toàn bộ giao tiếp giữa ứng dụng Android và máy chủ Cloudflare Workers đều được mã hóa qua <strong>HTTPS/TLS</strong> và <strong>WSS</strong>.</li>
      <li>Phiên đăng nhập được bảo vệ bằng mã <strong>JWT</strong> ký số; mỗi phòng cặp đôi chỉ cho phép đúng 2 thành viên đã liên kết truy cập.</li>
      <li>Dữ liệu và hình ảnh được lưu trữ an toàn trên cơ sở hạ tầng <strong>Cloudflare D1 / Durable Objects</strong>.</li>
    </ul>

    <h2>4. Quyền xóa tài khoản &amp; dữ liệu</h2>
    <p>Bạn có thể yêu cầu xóa toàn bộ tài khoản và dữ liệu cá nhân bất cứ lúc nào tại <a href="/delete-account">trang hướng dẫn xóa tài khoản</a> hoặc gửi email tới <a href="mailto:hieupx53648321@gmail.com">hieupx53648321@gmail.com</a>.</p>

    <div class="en">
      <h1>Privacy Policy — HIEULY</h1>
      <p class="meta">Package: <code>com.vn.hieuly</code> • Last updated: December 21, 2026</p>
      <p><strong>HIEULY</strong> is a private couple app strictly limited to two linked users via a 6-character invite code. When you sign in with Google, we collect only your Google account ID (sub), email, display name, and avatar URL to prevent duplicate accounts and identify your profile.</p>
      <p>Couple data (love start date, nicknames, mood entries, wishlist items, chat messages &amp; drawings, cycle tracking data, and screen notes) is synced solely between you and your linked partner over encrypted HTTPS/WSS connections using JWT authentication on Cloudflare Workers &amp; D1. We never sell or share your personal data with third parties or advertisers.</p>
      <p>You may permanently delete your account and personal data at any time via <a href="/delete-account">Account Deletion</a> or by contacting <a href="mailto:hieupx53648321@gmail.com">hieupx53648321@gmail.com</a>.</p>
    </div>
  </div>
</body>
</html>`),
);

app.get("/delete-account", (c) =>
  c.html(`<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Xóa tài khoản — HIEULY</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; line-height: 1.65; color: #1f1635; background: linear-gradient(160deg, #f3eeff 0%, #fff0f7 100%); margin: 0; padding: 24px 16px; }
    .card { max-width: 720px; margin: 0 auto; background: rgba(255,255,255,0.9); border: 1px solid rgba(123,108,203,0.22); border-radius: 24px; padding: 28px; box-shadow: 0 12px 36px rgba(76,58,122,0.12); }
    h1 { margin-top: 0; color: #5b4bb7; }
    h2 { color: #5b4bb7; font-size: 18px; }
    code { background: #f3eeff; padding: 2px 6px; border-radius: 6px; }
    a { color: #c02678; }
  </style>
</head>
<body>
  <div class="card">
    <h1>Yêu cầu xóa tài khoản &amp; dữ liệu — HIEULY</h1>
    <p>Người dùng ứng dụng <strong>HIEULY</strong> (<code>com.vn.hieuly</code>) có quyền xóa vĩnh viễn tài khoản và toàn bộ dữ liệu cá nhân bất cứ lúc nào.</p>
    <h2>Cách 1: Xóa qua API đã xác thực</h2>
    <p>Gửi yêu cầu <code>DELETE https://hieuly-api.hieuly-api.workers.dev/api/me</code> kèm header <code>Authorization: Bearer &lt;JWT&gt;</code>. Hệ thống sẽ xóa ngay lập tức tài khoản và toàn bộ dữ liệu cá nhân liên quan.</p>
    <h2>Cách 2: Gửi yêu cầu qua email</h2>
    <p>Gửi email từ địa chỉ Google đã đăng ký tới <a href="mailto:hieupx53648321@gmail.com?subject=Yeu%20cau%20xoa%20tai%20khoan%20HIEULY">hieupx53648321@gmail.com</a> với tiêu đề <em>"Yêu cầu xóa tài khoản HIEULY"</em>. Chúng tôi sẽ xác minh và xóa vĩnh viễn toàn bộ dữ liệu trong vòng 48 giờ.</p>
    <h2>Dữ liệu bị xóa</h2>
    <ul>
      <li>Thông tin hồ sơ người dùng (email, họ tên, biệt danh, ảnh đại diện).</li>
      <li>Hũ tâm trạng, mục wishlist, tin nhắn, sticker vẽ và lời nhắc vẽ màn hình do bạn tạo.</li>
      <li>Hồ sơ &amp; nhật ký chu kỳ nếu bạn là người theo dõi chu kỳ.</li>
      <li>Liên kết phòng cặp đôi (phòng sẽ tự động bị xóa nếu cả hai thành viên đều rời/xóa tài khoản).</li>
    </ul>
    <p><a href="/privacy">← Xem Chính sách bảo mật</a></p>
  </div>
</body>
</html>`),
);

// ---------- Public Health ----------
app.get("/api/health", (c) =>
  c.json({
    ok: true,
    service: "hieuly-api",
    stack: "Cloudflare Workers + D1 + R2 + Durable Objects",
    timestamp: Date.now(),
  }),
);

// ---------- Public App Update Check (GitHub Releases proxy + fallback vars) ----------
app.get("/api/app-version", async (c) => {
  const repo = (c.env.GITHUB_REPO || "maihieupx/HIEULY").trim();
  const headers: Record<string, string> = {
    Accept: "application/vnd.github+json",
    "User-Agent": "HIEULY-Worker-Updater/1.0",
  };
  if (c.env.GITHUB_TOKEN) {
    headers.Authorization = `Bearer ${c.env.GITHUB_TOKEN}`;
  }

  try {
    const res = await fetch(`https://api.github.com/repos/${repo}/releases/latest`, {
      headers,
      signal: AbortSignal.timeout(4000),
      cf: { cacheTtl: 120, cacheEverything: true } as any,
    });
    if (res.ok) {
      const rel = (await res.json()) as {
        tag_name?: string;
        name?: string;
        body?: string;
        html_url?: string;
        assets?: Array<{ id: number; name: string; size: number; browser_download_url: string }>;
      };
      const tag = (rel.tag_name || "").trim();
      const version = tag.replace(/^v/i, "");
      const apkAsset = rel.assets?.find((a) => a.name.toLowerCase().endsWith(".apk"));
      if (version && apkAsset) {
        const origin = new URL(c.req.url).origin;
        const downloadUrl = c.env.GITHUB_TOKEN
          ? `${origin}/api/app-update/download?assetId=${apkAsset.id}`
          : apkAsset.browser_download_url;
        return c.json({
          version,
          tagName: tag,
          title: rel.name || `HIEULY ${tag}`,
          releaseNotes: rel.body || "",
          assetName: apkAsset.name,
          sizeBytes: apkAsset.size || 0,
          downloadUrl,
          htmlUrl: rel.html_url || `https://github.com/${repo}/releases/tag/${tag}`,
          source: "github",
        });
      }
    }
  } catch {
    // Fall through to redirect lookup
  }

  // Rate-limit-free fallback: inspect GitHub's /releases/latest 302 Location header
  try {
    const redir = await fetch(`https://github.com/${repo}/releases/latest`, {
      method: "HEAD",
      redirect: "manual",
      headers: { "User-Agent": "HIEULY-Worker-Updater/1.0" },
      signal: AbortSignal.timeout(4000),
    });
    const loc = redir.headers.get("location") || "";
    const m = loc.match(/\/releases\/tag\/([^/?#]+)/);
    if (m && m[1]) {
      const tag = decodeURIComponent(m[1]).trim();
      const version = tag.replace(/^v/i, "");
      if (version) {
        const assetName = `HIEULY-${tag}-release.apk`;
        return c.json({
          version,
          tagName: tag,
          title: `HIEULY ${tag}`,
          releaseNotes: `Phiên bản mới ${tag} đã sẵn sàng trên GitHub Releases.`,
          assetName,
          sizeBytes: 0,
          downloadUrl: `https://github.com/${repo}/releases/download/${tag}/${assetName}`,
          htmlUrl: `https://github.com/${repo}/releases/tag/${tag}`,
          source: "github-redirect",
        });
      }
    }
  } catch {
    // Fall through to env fallback
  }

  const fallbackVersion = (c.env.LATEST_VERSION || "").trim().replace(/^v/i, "");
  const fallbackUrl = (c.env.LATEST_APK_URL || "").trim();
  if (fallbackVersion && fallbackUrl) {
    return c.json({
      version: fallbackVersion,
      tagName: `v${fallbackVersion}`,
      title: `HIEULY v${fallbackVersion}`,
      releaseNotes: c.env.LATEST_RELEASE_NOTES || "",
      assetName: `HIEULY-v${fallbackVersion}-release.apk`,
      sizeBytes: 0,
      downloadUrl: fallbackUrl,
      htmlUrl: `https://github.com/${repo}/releases/tag/v${fallbackVersion}`,
      source: "config",
    });
  }

  return c.json({ error: "Không lấy được thông tin phiên bản mới" }, 404);
});

app.get("/api/app-update/download", async (c) => {
  const assetId = (c.req.query("assetId") || "").replace(/[^0-9]/g, "");
  if (!assetId || !c.env.GITHUB_TOKEN) {
    return c.json({ error: "Thiếu assetId hoặc cấu hình tải" }, 400);
  }
  const repo = (c.env.GITHUB_REPO || "maihieupx/HIEULY").trim();
  const res = await fetch(`https://api.github.com/repos/${repo}/releases/assets/${assetId}`, {
    headers: {
      Accept: "application/octet-stream",
      Authorization: `Bearer ${c.env.GITHUB_TOKEN}`,
      "User-Agent": "HIEULY-Worker-Updater/1.0",
    },
    redirect: "follow",
  });
  if (!res.ok || !res.body) {
    return c.json({ error: `Không tải được APK (${res.status})` }, 502);
  }
  return new Response(res.body, {
    headers: {
      "Content-Type": "application/vnd.android.package-archive",
      "Content-Disposition": `attachment; filename="HIEULY-latest.apk"`,
      "Cache-Control": "no-store",
    },
  });
});

// ---------- Public Auth ----------
app.post("/api/auth/google", async (c) => {
  const body = (await c.req.json().catch(() => ({}))) as { idToken?: string };
  if (!body.idToken) {
    return c.json({ error: "Thiếu idToken từ Google" }, 400);
  }

  const info = await verifyGoogleIdToken(body.idToken, c.env.GOOGLE_CLIENT_ID);
  if (!info) {
    return c.json({ error: "Xác thực Google không hợp lệ" }, 401);
  }

  let user = await c.env.DB.prepare("SELECT * FROM users WHERE google_sub = ?").bind(info.sub).first<UserRow>();
  if (!user) {
    const id = generateId();
    const now = Date.now();
    await c.env.DB.prepare(
      `INSERT INTO users (id, google_sub, email, full_name, nickname, avatar_url, couple_id, created_at)
       VALUES (?, ?, ?, ?, ?, ?, NULL, ?)`,
    )
      .bind(id, info.sub, info.email, info.name, "", info.picture, now)
      .run();
    user = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(id).first<UserRow>();
  } else if (info.picture && !user.avatar_url) {
    await c.env.DB.prepare("UPDATE users SET avatar_url = ? WHERE id = ?").bind(info.picture, user.id).run();
    user.avatar_url = info.picture;
  }

  if (!user) return c.json({ error: "Không thể tạo tài khoản" }, 500);

  const token = await signJwt(user.id, user.email, c.env);
  const couple = user.couple_id
    ? await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>()
    : null;

  return c.json({
    token,
    user: formatUser(user),
    couple: couple ? await buildCoupleDto(c.env, couple) : null,
  });
});

app.post("/api/auth/demo", async (c) => {
  if (c.env.ALLOW_DEMO_AUTH !== "true") {
    return c.json({ error: "Demo auth đã tắt trên môi trường production" }, 403);
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    email?: string;
    fullName?: string;
    nickname?: string;
  };
  const email = (body.email || "hieu@hieuly.app").trim().toLowerCase();
  const fullName = (body.fullName || "Nguyễn Minh Hiếu").trim();
  const nickname = (body.nickname || "").trim();
  const googleSub = `demo:${email}`;

  let user = await c.env.DB.prepare("SELECT * FROM users WHERE google_sub = ?").bind(googleSub).first<UserRow>();
  if (!user) {
    const id = generateId();
    const now = Date.now();
    await c.env.DB.prepare(
      `INSERT INTO users (id, google_sub, email, full_name, nickname, avatar_url, couple_id, created_at)
       VALUES (?, ?, ?, ?, ?, '', NULL, ?)`,
    )
      .bind(id, googleSub, email, fullName, nickname, now)
      .run();
    user = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(id).first<UserRow>();
  }

  if (!user) return c.json({ error: "Không thể tạo tài khoản demo" }, 500);

  const token = await signJwt(user.id, user.email, c.env);
  const couple = user.couple_id
    ? await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>()
    : null;

  return c.json({
    token,
    user: formatUser(user),
    couple: couple ? await buildCoupleDto(c.env, couple) : null,
  });
});

// ---------- Public Media Read (R2 when enabled, else D1 media_blobs with zero egress fees) ----------
app.get("/api/media/:key", async (c) => {
  const key = c.req.param("key");
  const resp = await getMedia(c.env, key);
  if (!resp) return c.json({ error: "Không tìm thấy tệp" }, 404);
  return resp;
});

// ---------- WebSocket Upgrade (token via query string) ----------
app.get("/api/ws", async (c) => {
  const token = c.req.query("token") || "";
  if (!token) return c.json({ error: "Thiếu token" }, 401);

  const payload = await verifyJwt(token, c.env);
  if (!payload) return c.json({ error: "Token không hợp lệ" }, 401);

  const user = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(payload.sub).first<UserRow>();
  if (!user || !user.couple_id) {
    return c.json({ error: "Tài khoản chưa liên kết cặp đôi" }, 403);
  }

  const id = c.env.COUPLE_ROOM.idFromName(user.couple_id);
  const stub = c.env.COUPLE_ROOM.get(id);

  const newReq = new Request(c.req.raw);
  const headers = new Headers(newReq.headers);
  headers.set("X-User-Id", user.id);

  return stub.fetch(new Request(newReq.url, { headers, method: "GET" }));
});

// ---------- Auth Middleware for Protected API Routes ----------
app.use("/api/*", async (c, next) => {
  const path = c.req.path;
  if (
    path === "/api/health" ||
    path === "/api/app-version" ||
    path === "/api/app-update/download" ||
    path === "/api/auth/google" ||
    path === "/api/auth/demo" ||
    path === "/api/ws" ||
    (c.req.method === "GET" && path.startsWith("/api/media/"))
  ) {
    return next();
  }

  const authHeader = c.req.header("Authorization") || "";
  const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
  if (!token) return c.json({ error: "Chưa đăng nhập" }, 401);

  const payload = await verifyJwt(token, c.env);
  if (!payload) return c.json({ error: "Phiên đăng nhập hết hạn" }, 401);

  const user = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(payload.sub).first<UserRow>();
  if (!user) return c.json({ error: "Người dùng không tồn tại" }, 401);

  c.set("user", user);
  return next();
});

// ---------- Profile ----------
app.get("/api/me", async (c) => {
  const user = c.get("user");
  const couple = user.couple_id
    ? await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>()
    : null;
  return c.json({
    user: formatUser(user),
    couple: couple ? await buildCoupleDto(c.env, couple) : null,
  });
});

// ---------- Per-User Appearance Settings (Cloud Sync across Reinstalls) ----------
app.get("/api/me/settings", async (c) => {
  const user = c.get("user");
  const row = await c.env.DB.prepare(
    "SELECT appearance_json, wallpaper_key, widget_bg_key, updated_at FROM user_settings WHERE user_id = ?"
  )
    .bind(user.id)
    .first<{
      appearance_json: string;
      wallpaper_key: string;
      widget_bg_key: string;
      updated_at: number;
    }>();

  if (!row) {
    return c.json({
      exists: false,
      appearance: {},
      wallpaperKey: "",
      wallpaperUrl: "",
      widgetBgKey: "",
      widgetBgUrl: "",
      updatedAt: 0,
    });
  }

  let appearance: Record<string, unknown> = {};
  try {
    appearance = JSON.parse(row.appearance_json || "{}");
  } catch {
    appearance = {};
  }

  return c.json({
    exists: true,
    appearance,
    wallpaperKey: row.wallpaper_key || "",
    wallpaperUrl: row.wallpaper_key ? `/api/media/${row.wallpaper_key}` : "",
    widgetBgKey: row.widget_bg_key || "",
    widgetBgUrl: row.widget_bg_key ? `/api/media/${row.widget_bg_key}` : "",
    updatedAt: row.updated_at || 0,
  });
});

app.put("/api/me/settings", async (c) => {
  const user = c.get("user");
  const body = (await c.req.json().catch(() => ({}))) as {
    appearance?: Record<string, unknown>;
    wallpaperKey?: string;
    widgetBgKey?: string;
  };

  const existing = await c.env.DB.prepare(
    "SELECT appearance_json, wallpaper_key, widget_bg_key FROM user_settings WHERE user_id = ?"
  )
    .bind(user.id)
    .first<{ appearance_json: string; wallpaper_key: string; widget_bg_key: string }>();

  const appearanceJson =
    body.appearance !== undefined
      ? JSON.stringify(body.appearance)
      : existing?.appearance_json || "{}";
  const wallpaperKey =
    body.wallpaperKey !== undefined
      ? body.wallpaperKey.trim()
      : existing?.wallpaper_key || "";
  const widgetBgKey =
    body.widgetBgKey !== undefined
      ? body.widgetBgKey.trim()
      : existing?.widget_bg_key || "";
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO user_settings (user_id, appearance_json, wallpaper_key, widget_bg_key, updated_at)
     VALUES (?, ?, ?, ?, ?)
     ON CONFLICT(user_id) DO UPDATE SET
       appearance_json = excluded.appearance_json,
       wallpaper_key = excluded.wallpaper_key,
       widget_bg_key = excluded.widget_bg_key,
       updated_at = excluded.updated_at`
  )
    .bind(user.id, appearanceJson, wallpaperKey, widgetBgKey, now)
    .run();

  let parsed: Record<string, unknown> = {};
  try {
    parsed = JSON.parse(appearanceJson);
  } catch {
    parsed = {};
  }

  return c.json({
    exists: true,
    appearance: parsed,
    wallpaperKey,
    wallpaperUrl: wallpaperKey ? `/api/media/${wallpaperKey}` : "",
    widgetBgKey,
    widgetBgUrl: widgetBgKey ? `/api/media/${widgetBgKey}` : "",
    updatedAt: now,
  });
});

app.delete("/api/me", async (c) => {
  const user = c.get("user");
  const coupleId = user.couple_id;

  // Delete personal records owned by the user
  await c.env.DB.prepare("DELETE FROM mood_entries WHERE user_id = ?").bind(user.id).run();
  await c.env.DB.prepare("DELETE FROM wishlist_items WHERE owner_id = ?").bind(user.id).run();
  await c.env.DB.prepare("DELETE FROM chat_messages WHERE sender_id = ?").bind(user.id).run();
  await c.env.DB.prepare("DELETE FROM screen_notes WHERE author_id = ?").bind(user.id).run();

  if (coupleId) {
    const cycleProfile = await c.env.DB.prepare(
      "SELECT tracker_user_id FROM cycle_profiles WHERE couple_id = ?",
    )
      .bind(coupleId)
      .first<{ tracker_user_id: string }>();
    if (cycleProfile && cycleProfile.tracker_user_id === user.id) {
      await c.env.DB.prepare("DELETE FROM cycle_logs WHERE couple_id = ?").bind(coupleId).run();
      await c.env.DB.prepare("DELETE FROM cycle_profiles WHERE couple_id = ?").bind(coupleId).run();
    }

    const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?")
      .bind(coupleId)
      .first<CoupleRow>();
    if (couple) {
      const remainingUser1 = couple.user1_id === user.id ? null : couple.user1_id;
      const remainingUser2 = couple.user2_id === user.id ? null : couple.user2_id;
      if (!remainingUser1 && !remainingUser2) {
        await c.env.DB.prepare("DELETE FROM mood_entries WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM wishlist_items WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM chat_messages WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM cycle_logs WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM cycle_profiles WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM screen_notes WHERE couple_id = ?").bind(coupleId).run();
        await c.env.DB.prepare("DELETE FROM couples WHERE id = ?").bind(coupleId).run();
      } else {
        const newUser1 = remainingUser1 || remainingUser2!;
        const newUser2 = remainingUser1 && remainingUser2 ? remainingUser2 : null;
        await c.env.DB.prepare(
          "UPDATE couples SET user1_id = ?, user2_id = ?, is_locked = 0 WHERE id = ?",
        )
          .bind(newUser1, newUser2, coupleId)
          .run();
      }
    }
  }

  await c.env.DB.prepare("DELETE FROM users WHERE id = ?").bind(user.id).run();
  return c.json({ ok: true, deletedUserId: user.id });
});

app.patch("/api/me", async (c) => {
  const user = c.get("user");
  const body = (await c.req.json().catch(() => ({}))) as {
    fullName?: string;
    nickname?: string;
    gender?: string;
    avatarUrl?: string;
  };

  const fullName = body.fullName !== undefined ? body.fullName.trim() : user.full_name;
  const nickname = body.nickname !== undefined ? body.nickname.trim() : user.nickname;
  const avatarUrl = body.avatarUrl !== undefined ? body.avatarUrl.trim() : user.avatar_url;
  const rawGender = body.gender !== undefined ? body.gender.trim().toLowerCase() : (user.gender || "");
  const gender = rawGender === "female" || rawGender === "male" ? rawGender : "";

  if (!fullName) return c.json({ error: "Họ và tên không được để trống" }, 400);

  await c.env.DB.prepare("UPDATE users SET full_name = ?, nickname = ?, avatar_url = ?, gender = ? WHERE id = ?")
    .bind(fullName, nickname, avatarUrl, gender, user.id)
    .run();

  const updated = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(user.id).first<UserRow>();
  if (user.couple_id) {
    const coupleId = user.couple_id;
    const senderId = user.id;
    c.executionCtx.waitUntil(
      (async () => {
        const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(coupleId).first<CoupleRow>();
        if (couple) {
          await emitToCouple(c.env, couple.id, {
            type: "couple_updated",
            senderId,
            timestamp: Date.now(),
            payload: await buildCoupleDto(c.env, couple),
          });
        }
      })(),
    );
  }
  return c.json({ user: updated ? formatUser(updated) : formatUser(user) });
});

// ---------- Couple Pairing (strictly 2 people, 6-char code) ----------
app.post("/api/couple/create", async (c) => {
  const user = c.get("user");
  if (user.couple_id) {
    const existing = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>();
    if (existing) return c.json({ couple: await buildCoupleDto(c.env, existing) });
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    loveStartDate?: string;
    myCoupleNickname?: string;
  };

  let code = generateInviteCode(6);
  for (let i = 0; i < 6; i++) {
    const clash = await c.env.DB.prepare("SELECT id FROM couples WHERE invite_code = ?").bind(code).first();
    if (!clash) break;
    code = generateInviteCode(6);
  }

  const coupleId = generateId();
  const loveStartDate = (body.loveStartDate || todayIso()).slice(0, 10);
  const nick1 = (body.myCoupleNickname || user.nickname || user.full_name).trim();
  const now = Date.now();

  await c.env.DB.batch([
    c.env.DB.prepare(
      `INSERT INTO couples (id, invite_code, user1_id, user2_id, is_locked, love_start_date, nickname_for_user1, nickname_for_user2, chat_theme, vanish_mode, created_at)
       VALUES (?, ?, ?, NULL, 0, ?, ?, '', 'lavender_cloud', 0, ?)`,
    ).bind(coupleId, code, user.id, loveStartDate, nick1, now),
    c.env.DB.prepare("UPDATE users SET couple_id = ? WHERE id = ?").bind(coupleId, user.id),
  ]);

  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(coupleId).first<CoupleRow>();
  return c.json({ couple: couple ? await buildCoupleDto(c.env, couple) : null }, 201);
});

app.post("/api/couple/join", async (c) => {
  const user = c.get("user");
  if (user.couple_id) {
    return c.json({ error: "Tài khoản của bạn đã liên kết với một cặp đôi khác" }, 409);
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    inviteCode?: string;
    myCoupleNickname?: string;
  };
  const code = (body.inviteCode || "").trim().toUpperCase().replace(/[^A-Z0-9]/g, "");
  if (code.length !== 6) {
    return c.json({ error: "Mã liên kết phải gồm đúng 6 chữ cái/số" }, 400);
  }

  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE invite_code = ?").bind(code).first<CoupleRow>();
  if (!couple) {
    return c.json({ error: "Không tìm thấy mã liên kết này" }, 404);
  }
  if (couple.user1_id === user.id) {
    return c.json({ error: "Bạn không thể tự liên kết với chính mình" }, 400);
  }
  if (couple.is_locked === 1 || couple.user2_id) {
    return c.json({ error: "Cặp đôi này đã đủ 2 người và đã khóa liên kết" }, 403);
  }

  const nick2 = (body.myCoupleNickname || user.nickname || user.full_name).trim();

  // Atomic lock: only succeeds if room is still unlocked and user2_id is NULL
  const lockRes = await c.env.DB.prepare(
    `UPDATE couples SET user2_id = ?, is_locked = 1, nickname_for_user2 = ?
     WHERE id = ? AND user2_id IS NULL AND is_locked = 0`,
  )
    .bind(user.id, nick2, couple.id)
    .run();

  if (!lockRes.meta.changes || lockRes.meta.changes === 0) {
    return c.json({ error: "Phòng vừa được người khác liên kết và đã khóa" }, 403);
  }

  await c.env.DB.prepare("UPDATE users SET couple_id = ? WHERE id = ?").bind(couple.id, user.id).run();
  const updated = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(couple.id).first<CoupleRow>();
  const dto = updated ? await buildCoupleDto(c.env, updated) : null;

  if (dto) {
    // Non-blocking broadcast so a cold Durable Object never delays or times out /api/couple/join
    c.executionCtx.waitUntil(
      emitToCouple(c.env, couple.id, {
        type: "couple_updated",
        senderId: user.id,
        timestamp: Date.now(),
        payload: dto,
      }),
    );
  }
  return c.json({ couple: dto });
});

app.get("/api/couple", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ couple: null });
  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>();
  return c.json({ couple: couple ? await buildCoupleDto(c.env, couple) : null });
});

app.patch("/api/couple", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>();
  if (!couple) return c.json({ error: "Không tìm thấy cặp đôi" }, 404);

  const body = (await c.req.json().catch(() => ({}))) as {
    loveStartDate?: string;
    nicknameForUser1?: string;
    nicknameForUser2?: string;
    chatTheme?: string;
    vanishMode?: boolean;
  };

  const loveStartDate = body.loveStartDate ? body.loveStartDate.slice(0, 10) : couple.love_start_date;
  const nick1 = body.nicknameForUser1 !== undefined ? body.nicknameForUser1.trim() : couple.nickname_for_user1;
  const nick2 = body.nicknameForUser2 !== undefined ? body.nicknameForUser2.trim() : couple.nickname_for_user2;
  const chatTheme = body.chatTheme !== undefined ? body.chatTheme.trim() : couple.chat_theme;
  const vanishMode = body.vanishMode !== undefined ? (body.vanishMode ? 1 : 0) : couple.vanish_mode;

  await c.env.DB.prepare(
    `UPDATE couples SET love_start_date = ?, nickname_for_user1 = ?, nickname_for_user2 = ?, chat_theme = ?, vanish_mode = ?
     WHERE id = ?`,
  )
    .bind(loveStartDate, nick1, nick2, chatTheme, vanishMode, couple.id)
    .run();

  const updated = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(couple.id).first<CoupleRow>();
  const dto = updated ? await buildCoupleDto(c.env, updated) : null;

  if (dto) {
    if (body.vanishMode !== undefined) {
      c.executionCtx.waitUntil(
        emitToCouple(c.env, couple.id, {
          type: "vanish_mode",
          senderId: user.id,
          timestamp: Date.now(),
          payload: { enabled: body.vanishMode },
        }),
      );
    }
    c.executionCtx.waitUntil(
      emitToCouple(c.env, couple.id, {
        type: "couple_updated",
        senderId: user.id,
        timestamp: Date.now(),
        payload: dto,
      }),
    );
  }
  return c.json({ couple: dto });
});

// ---------- Mood Jar ----------
app.get("/api/moods", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const month = (c.req.query("month") || todayIso().slice(0, 7)).slice(0, 7);

  const { results } = await c.env.DB.prepare(
    `SELECT * FROM mood_entries WHERE couple_id = ? AND month_key = ? ORDER BY created_at ASC`,
  )
    .bind(user.couple_id, month)
    .all();

  const items = (results || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    coupleId: String(r.couple_id),
    userId: String(r.user_id),
    moodType: String(r.mood_type),
    slot: String(r.slot || "morning"),
    note: String(r.note || ""),
    entryDate: String(r.entry_date),
    monthKey: String(r.month_key),
    posX: Number(r.pos_x),
    rotation: Number(r.rotation),
    createdAt: Number(r.created_at),
  }));

  return c.json({ items, month });
});

app.post("/api/moods", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const body = (await c.req.json().catch(() => ({}))) as {
    moodType?: string;
    slot?: string;
    note?: string;
    entryDate?: string;
  };
  const moodType = (body.moodType || "great").trim();
  const validMoods = [
    "great", "kiss", "normal", "tired", "angry",
    "happy", "loving", "excited", "shy", "chill",
    "missing", "sad", "worried", "sleepy", "hungry", "sulky",
  ];
  if (!validMoods.includes(moodType)) {
    return c.json({ error: "Tâm trạng không hợp lệ" }, 400);
  }

  const slot = (body.slot || "morning").trim().toLowerCase();
  const slotLabels: Record<string, string> = {
    morning: "Sáng",
    noon: "Trưa",
    evening: "Tối",
  };
  if (!slotLabels[slot]) {
    return c.json({ error: "Buổi thả không hợp lệ (morning / noon / evening)" }, 400);
  }

  const entryDate = (body.entryDate || todayIso()).slice(0, 10);
  // Enforce Vietnam timezone (UTC+7) mood-drop opening times: morning >= 10h, noon >= 14h, evening >= 21h
  const vnNow = new Date(Date.now() + 7 * 3600 * 1000);
  const vnTodayIso = vnNow.toISOString().slice(0, 10);
  const vnHour = vnNow.getUTCHours();
  const minHours: Record<string, number> = { morning: 10, noon: 14, evening: 21 };
  if (entryDate === vnTodayIso && vnHour < minHours[slot]) {
    return c.json({ error: `Buổi ${slotLabels[slot]} chỉ được thả sau ${minHours[slot]}:00!` }, 403);
  }
  const { results: todayRows } = await c.env.DB.prepare(
    `SELECT id, slot FROM mood_entries WHERE couple_id = ? AND user_id = ? AND entry_date = ?`,
  )
    .bind(user.couple_id, user.id, entryDate)
    .all();

  const existing = (todayRows || []) as Array<{ id: string; slot?: string }>;
  if (existing.length >= 3) {
    return c.json({ error: "Hôm nay bạn đã thả đủ 3 lần (Sáng, Trưa, Tối) rồi!" }, 429);
  }
  if (existing.some((r) => (r.slot || "morning") === slot)) {
    return c.json({ error: `Bạn đã thả tâm trạng buổi ${slotLabels[slot]} hôm nay rồi!` }, 409);
  }

  const monthKey = entryDate.slice(0, 7);
  const id = generateId();
  const posX = 0.26 + Math.random() * 0.48;
  const rotation = -24 + Math.random() * 48;
  const now = Date.now();
  const note = (body.note || "").trim().slice(0, 200);

  await c.env.DB.prepare(
    `INSERT INTO mood_entries (id, couple_id, user_id, mood_type, slot, note, entry_date, month_key, pos_x, rotation, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
  )
    .bind(id, user.couple_id, user.id, moodType, slot, note, entryDate, monthKey, posX, rotation, now)
    .run();

  const item = {
    id,
    coupleId: user.couple_id,
    userId: user.id,
    moodType,
    slot,
    note,
    entryDate,
    monthKey,
    posX,
    rotation,
    createdAt: now,
  };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "mood_dropped",
      senderId: user.id,
      timestamp: now,
      payload: item,
    }),
  );

  return c.json({ item }, 201);
});

// ---------- Wishlist ----------
app.get("/api/wishlist", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const { results } = await c.env.DB.prepare(
    `SELECT * FROM wishlist_items WHERE couple_id = ? ORDER BY created_at DESC`,
  )
    .bind(user.couple_id)
    .all();

  const items = (results || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    coupleId: String(r.couple_id),
    ownerId: String(r.owner_id),
    tabType: String(r.tab_type),
    title: String(r.title),
    priceText: String(r.price_text || ""),
    productUrl: String(r.product_url || ""),
    imageUrl: String(r.image_url || ""),
    note: String(r.note || ""),
    isFulfilled: Number(r.is_fulfilled) === 1,
    createdAt: Number(r.created_at),
  }));

  return c.json({ items });
});

app.post("/api/wishlist", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const body = (await c.req.json().catch(() => ({}))) as {
    tabType?: string;
    title?: string;
    priceText?: string;
    productUrl?: string;
    imageUrl?: string;
    note?: string;
  };
  const title = (body.title || "").trim();
  if (!title) return c.json({ error: "Tên món đồ không được để trống" }, 400);

  const tabType = body.tabType === "cycle" ? "cycle" : "like";
  const id = generateId();
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO wishlist_items (id, couple_id, owner_id, tab_type, title, price_text, product_url, image_url, note, is_fulfilled, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)`,
  )
    .bind(
      id,
      user.couple_id,
      user.id,
      tabType,
      title,
      (body.priceText || "").trim(),
      (body.productUrl || "").trim(),
      (body.imageUrl || "").trim(),
      (body.note || "").trim(),
      now,
    )
    .run();

  const item = {
    id,
    coupleId: user.couple_id,
    ownerId: user.id,
    tabType,
    title,
    priceText: (body.priceText || "").trim(),
    productUrl: (body.productUrl || "").trim(),
    imageUrl: (body.imageUrl || "").trim(),
    note: (body.note || "").trim(),
    isFulfilled: false,
    createdAt: now,
  };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "wishlist_updated",
      senderId: user.id,
      timestamp: now,
      payload: item,
    }),
  );
  return c.json({ item }, 201);
});

app.patch("/api/wishlist/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  const body = (await c.req.json().catch(() => ({}))) as {
    title?: string;
    priceText?: string;
    productUrl?: string;
    note?: string;
    isFulfilled?: boolean;
  };

  const existing = await c.env.DB.prepare("SELECT * FROM wishlist_items WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .first<Record<string, unknown>>();
  if (!existing) return c.json({ error: "Không tìm thấy món đồ" }, 404);

  const title = body.title !== undefined ? body.title.trim() : String(existing.title);
  const priceText = body.priceText !== undefined ? body.priceText.trim() : String(existing.price_text || "");
  const productUrl = body.productUrl !== undefined ? body.productUrl.trim() : String(existing.product_url || "");
  const note = body.note !== undefined ? body.note.trim() : String(existing.note || "");
  const isFulfilled =
    body.isFulfilled !== undefined ? (body.isFulfilled ? 1 : 0) : Number(existing.is_fulfilled);

  await c.env.DB.prepare(
    `UPDATE wishlist_items SET title = ?, price_text = ?, product_url = ?, note = ?, is_fulfilled = ?
     WHERE id = ? AND couple_id = ?`,
  )
    .bind(title, priceText, productUrl, note, isFulfilled, id, user.couple_id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "wishlist_updated",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id },
    }),
  );
  return c.json({ ok: true });
});

app.delete("/api/wishlist/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  await c.env.DB.prepare("DELETE FROM wishlist_items WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "wishlist_updated",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, deleted: true },
    }),
  );
  return c.json({ ok: true });
});

app.post("/api/wishlist/remind", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as { message?: string };
  const message = (body.message || "Nhớ lưu món đồ bạn thích vào Wishlist nha!").trim();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "wishlist_reminder",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { message, fromName: user.nickname || user.full_name },
    }),
  );
  return c.json({ ok: true });
});

// ---------- Chat (Instagram DM features) ----------
app.get("/api/chat/messages", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const { results } = await c.env.DB.prepare(
    `SELECT * FROM chat_messages WHERE couple_id = ? ORDER BY created_at DESC LIMIT 200`,
  )
    .bind(user.couple_id)
    .all();

  const items = (results || []).reverse().map((r) => formatChatMessage(r as Record<string, unknown>));
  return c.json({ items });
});

app.post("/api/chat/messages", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const body = (await c.req.json().catch(() => ({}))) as {
    msgType?: string;
    content?: string;
    mediaKey?: string;
    replyToId?: string | null;
    isVanish?: boolean;
  };
  const msgType = ["text", "drawing", "image", "system"].includes(body.msgType || "text")
    ? body.msgType || "text"
    : "text";
  const content = (body.content || "").trim();
  const mediaKey = (body.mediaKey || "").trim();
  if (!content && !mediaKey) {
    return c.json({ error: "Tin nhắn trống" }, 400);
  }

  const id = generateId();
  const now = Date.now();
  const isVanish = body.isVanish ? 1 : 0;

  await c.env.DB.prepare(
    `INSERT INTO chat_messages (id, couple_id, sender_id, msg_type, content, media_key, reply_to_id, reactions_json, is_pinned, is_vanish, is_edited, is_unsent, seen_at, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, '{}', 0, ?, 0, 0, NULL, ?)`,
  )
    .bind(id, user.couple_id, user.id, msgType, content, mediaKey, body.replyToId || null, isVanish, now)
    .run();

  const message = {
    id,
    coupleId: user.couple_id,
    senderId: user.id,
    msgType,
    content,
    mediaKey,
    replyToId: body.replyToId || null,
    reactions: {},
    isPinned: false,
    isVanish: isVanish === 1,
    isEdited: false,
    isUnsent: false,
    seenAt: null,
    createdAt: now,
  };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_message",
      senderId: user.id,
      timestamp: now,
      payload: message,
    }),
  );

  return c.json({ item: message }, 201);
});

app.post("/api/chat/messages/:id/react", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  const body = (await c.req.json().catch(() => ({}))) as { emoji?: string };
  const emoji = (body.emoji || "").trim();

  const row = await c.env.DB.prepare("SELECT * FROM chat_messages WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .first<Record<string, unknown>>();
  if (!row) return c.json({ error: "Không tìm thấy tin nhắn" }, 404);

  let reactions: Record<string, string> = {};
  try {
    reactions = JSON.parse(String(row.reactions_json || "{}"));
  } catch {
    reactions = {};
  }

  if (!emoji || reactions[user.id] === emoji) {
    delete reactions[user.id];
  } else {
    reactions[user.id] = emoji;
  }

  await c.env.DB.prepare("UPDATE chat_messages SET reactions_json = ? WHERE id = ?")
    .bind(JSON.stringify(reactions), id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_reaction",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, reactions },
    }),
  );

  return c.json({ reactions });
});

app.patch("/api/chat/messages/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  const body = (await c.req.json().catch(() => ({}))) as { content?: string };
  const content = (body.content || "").trim();
  if (!content) return c.json({ error: "Nội dung trống" }, 400);

  const row = await c.env.DB.prepare("SELECT * FROM chat_messages WHERE id = ? AND couple_id = ? AND sender_id = ?")
    .bind(id, user.couple_id, user.id)
    .first();
  if (!row) return c.json({ error: "Không thể sửa tin nhắn này" }, 403);

  await c.env.DB.prepare("UPDATE chat_messages SET content = ?, is_edited = 1 WHERE id = ?")
    .bind(content, id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_edit",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, content },
    }),
  );
  return c.json({ ok: true });
});

app.delete("/api/chat/messages/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");

  const row = await c.env.DB.prepare("SELECT * FROM chat_messages WHERE id = ? AND couple_id = ? AND sender_id = ?")
    .bind(id, user.couple_id, user.id)
    .first();
  if (!row) return c.json({ error: "Không thể thu hồi tin nhắn này" }, 403);

  await c.env.DB.prepare("UPDATE chat_messages SET is_unsent = 1, content = '', media_key = '', is_pinned = 0 WHERE id = ?")
    .bind(id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_unsend",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id },
    }),
  );
  return c.json({ ok: true });
});

app.post("/api/chat/messages/:id/pin", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");

  const row = await c.env.DB.prepare("SELECT is_pinned FROM chat_messages WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .first<{ is_pinned: number }>();
  if (!row) return c.json({ error: "Không tìm thấy tin nhắn" }, 404);

  const nextPin = row.is_pinned === 1 ? 0 : 1;
  await c.env.DB.prepare("UPDATE chat_messages SET is_pinned = ? WHERE id = ?").bind(nextPin, id).run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_pin",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, isPinned: nextPin === 1 },
    }),
  );
  return c.json({ isPinned: nextPin === 1 });
});

app.post("/api/chat/seen", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const now = Date.now();

  await c.env.DB.prepare(
    `UPDATE chat_messages SET seen_at = ? WHERE couple_id = ? AND sender_id != ? AND seen_at IS NULL`,
  )
    .bind(now, user.couple_id, user.id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "chat_seen",
      senderId: user.id,
      timestamp: now,
      payload: { seenAt: now },
    }),
  );
  return c.json({ ok: true, seenAt: now });
});

app.post("/api/chat/vanish/clear", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  await c.env.DB.prepare("DELETE FROM chat_messages WHERE couple_id = ? AND is_vanish = 1")
    .bind(user.couple_id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "vanish_cleared",
      senderId: user.id,
      timestamp: Date.now(),
    }),
  );
  return c.json({ ok: true });
});

// ---------- Cycle Tracker ----------
app.get("/api/cycle", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const profile = await c.env.DB.prepare("SELECT * FROM cycle_profiles WHERE couple_id = ?")
    .bind(user.couple_id)
    .first<Record<string, unknown>>();

  const shareSymptoms = profile ? Number(profile.share_symptoms ?? 1) === 1 : true;
  const isTrackerOrFemale =
    (user.gender || "").toLowerCase() === "female" ||
    (profile && String(profile.tracker_user_id) === user.id);

  let logs: Array<Record<string, unknown>> = [];
  if (shareSymptoms || isTrackerOrFemale) {
    const { results: logRows } = await c.env.DB.prepare(
      `SELECT * FROM cycle_logs WHERE couple_id = ? ORDER BY log_date DESC LIMIT 120`,
    )
      .bind(user.couple_id)
      .all();

    logs = (logRows || []).map((r: Record<string, unknown>) => {
      let symptoms: string[] = [];
      try {
        symptoms = JSON.parse(String(r.symptoms_json || "[]"));
      } catch {
        symptoms = [];
      }
      return {
        id: String(r.id),
        coupleId: String(r.couple_id),
        logDate: String(r.log_date),
        flowLevel: Number(r.flow_level || 0),
        symptoms,
        note: String(r.note || ""),
        createdAt: Number(r.created_at),
      };
    });
  }

  return c.json({
    profile: profile
      ? {
          coupleId: String(profile.couple_id),
          trackerUserId: String(profile.tracker_user_id),
          lastPeriodStart: String(profile.last_period_start),
          cycleLength: Number(profile.cycle_length),
          periodLength: Number(profile.period_length),
          lutealLength: Number(profile.luteal_length),
          partnerReminders: Number(profile.partner_reminders) === 1,
          shareSymptoms,
          updatedAt: Number(profile.updated_at),
        }
      : null,
    logs,
  });
});

app.put("/api/cycle", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  if ((user.gender || "").toLowerCase() !== "female") {
    return c.json({ error: "Chỉ bạn nữ mới có thể nhập dữ liệu ngày đến tháng và triệu chứng" }, 403);
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    lastPeriodStart?: string;
    cycleLength?: number;
    periodLength?: number;
    lutealLength?: number;
    partnerReminders?: boolean;
    shareSymptoms?: boolean;
  };
  const lastPeriodStart = (body.lastPeriodStart || todayIso()).slice(0, 10);
  const cycleLength = Math.min(45, Math.max(21, Number(body.cycleLength || 28)));
  const periodLength = Math.min(10, Math.max(2, Number(body.periodLength || 5)));
  const lutealLength = Math.min(18, Math.max(10, Number(body.lutealLength || 14)));
  const partnerReminders = body.partnerReminders === false ? 0 : 1;
  const shareSymptoms = body.shareSymptoms === false ? 0 : 1;
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO cycle_profiles (couple_id, tracker_user_id, last_period_start, cycle_length, period_length, luteal_length, partner_reminders, share_symptoms, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(couple_id) DO UPDATE SET
       last_period_start = excluded.last_period_start,
       cycle_length = excluded.cycle_length,
       period_length = excluded.period_length,
       luteal_length = excluded.luteal_length,
       partner_reminders = excluded.partner_reminders,
       share_symptoms = excluded.share_symptoms,
       updated_at = excluded.updated_at`,
  )
    .bind(user.couple_id, user.id, lastPeriodStart, cycleLength, periodLength, lutealLength, partnerReminders, shareSymptoms, now)
    .run();

  const profile = {
    coupleId: user.couple_id,
    trackerUserId: user.id,
    lastPeriodStart,
    cycleLength,
    periodLength,
    lutealLength,
    partnerReminders: partnerReminders === 1,
    shareSymptoms: shareSymptoms === 1,
    updatedAt: now,
  };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "cycle_updated",
      senderId: user.id,
      timestamp: now,
      payload: profile,
    }),
  );

  return c.json({ profile });
});

app.post("/api/cycle/care", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as { action?: string; message?: string };
  const action = (body.action || "hug").trim();
  const message = (body.message || "Hôm nay em thấy thế nào? Anh luôn ở đây thương em ❤️").trim().slice(0, 200);
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "cycle_care",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { action, message },
    }),
  );
  return c.json({ ok: true });
});

// Male-only AI Cycle Care Assistant (analyzes partner's real cycle data + logs)
app.post("/api/cycle/ai-assist", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  if ((user.gender || "").toLowerCase() !== "male") {
    return c.json({ error: "Tính năng Trợ lý AI Cẩm nang chăm sóc chỉ dành cho bạn nam" }, 403);
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    question?: string;
    history?: Array<{ role?: string; text?: string }>;
  };
  const question = (body.question || "Phân tích chu kỳ hiện tại và gợi ý cách chăm sóc người yêu tốt nhất").trim().slice(0, 500);

  const profile = await c.env.DB.prepare("SELECT * FROM cycle_profiles WHERE couple_id = ?")
    .bind(user.couple_id)
    .first<Record<string, unknown>>();

  const todayStr = getVnToday();
  const lastPeriodStart = profile ? String(profile.last_period_start || todayStr) : todayStr;
  const cycleLength = profile ? Number(profile.cycle_length || 28) : 28;
  const periodLength = profile ? Number(profile.period_length || 5) : 5;
  const lutealLength = profile ? Number(profile.luteal_length || 14) : 14;
  const shareSymptoms = profile ? Number(profile.share_symptoms ?? 1) === 1 : true;

  let logsText = "Chưa có triệu chứng nào được ghi nhận gần đây.";
  const recentSymptoms: string[] = [];
  if (shareSymptoms) {
    const { results: logRows } = await c.env.DB.prepare(
      `SELECT log_date, flow_level, symptoms_json, note FROM cycle_logs WHERE couple_id = ? ORDER BY log_date DESC LIMIT 7`,
    )
      .bind(user.couple_id)
      .all();
    const lines: string[] = [];
    for (const r of (logRows || []) as Array<Record<string, unknown>>) {
      let syms: string[] = [];
      try { syms = JSON.parse(String(r.symptoms_json || "[]")); } catch { syms = []; }
      syms.forEach((s) => { if (!recentSymptoms.includes(s)) recentSymptoms.push(s); });
      const parts = [String(r.log_date)];
      if (Number(r.flow_level || 0) > 0) parts.push(`mức ${r.flow_level}/4`);
      if (syms.length > 0) parts.push(syms.join(", "));
      if (String(r.note || "").trim()) parts.push(`"${String(r.note).trim()}"`);
      lines.push("- " + parts.join(" | "));
    }
    if (lines.length > 0) logsText = lines.join("\n");
  }

  // Compute cycle day & phase accurately (Vietnam UTC+7)
  const startMs = Date.parse(lastPeriodStart + "T00:00:00Z");
  const todayMs = Date.parse(todayStr + "T00:00:00Z");
  const diffDays = Math.max(0, Math.floor((todayMs - startMs) / (24 * 3600 * 1000)));
  const cycleDay = (diffDays % cycleLength) + 1;
  const ovulationDay = Math.max(periodLength + 2, cycleLength - lutealLength);
  const daysUntilNext = Math.max(0, cycleLength - cycleDay + 1);

  const phase =
    cycleDay <= periodLength
      ? "Kỳ hành kinh"
      : cycleDay < ovulationDay - 2
        ? "Giai đoạn nang trứng"
        : cycleDay <= ovulationDay + 1
          ? "Cửa sổ rụng trứng"
          : "Giai đoạn hoàng thể (PMS)";

  const summary = `Ngày ${cycleDay}/${cycleLength} • ${phase} • Còn ~${daysUntilNext} ngày tới kỳ tiếp theo`;

  // Optional live Gemini call if GEMINI_API_KEY is configured in Worker secrets
  const geminiKey = (c.env as unknown as Record<string, string | undefined>).GEMINI_API_KEY;
  if (geminiKey) {
    try {
      const prompt = [
        "Bạn là trợ lý AI tâm lý & y khoa nhẹ nhàng dành cho bạn nam chăm sóc người yêu trong ứng dụng cặp đôi HIEULY.",
        "Trả lời bằng tiếng Việt ngắn gọn, ấm áp, thực tế (gạch đầu dòng rõ ràng, dễ làm theo ngay).",
        "Không chẩn đoán bệnh thay bác sĩ; nhắc đi khám nếu có dấu hiệu bất thường.",
        `Dữ liệu chu kỳ hiện tại: ${summary}. Kỳ gần nhất: ${lastPeriodStart}, độ dài kỳ kinh: ${periodLength} ngày.`,
        `Nhật ký gần đây:\n${logsText}`,
        `Câu hỏi của bạn nam: ${question}`,
      ].join("\n\n");
      const resp = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${geminiKey}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] }),
          signal: AbortSignal.timeout(12000),
        },
      );
      if (resp.ok) {
        const data = (await resp.json()) as {
          candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
        };
        const aiText = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
        if (aiText) {
          return c.json({ reply: aiText, summary, phase, source: "gemini" });
        }
      }
    } catch {
      // Fallback smoothly to smart context-aware analyzer below
    }
  }

  // Smart context-aware Vietnamese Cycle Care Analyzer (always fast & accurate!)
  const q = question.toLowerCase();
  const symsNote = recentSymptoms.length > 0 ? `Triệu chứng ghi nhận gần đây: ${recentSymptoms.join(", ")}.` : "Hiện chưa có triệu chứng đặc biệt nào được ghi nhận.";
  const advice: string[] = [];

  if (q.includes("ăn") || q.includes("uống") || q.includes("nấu") || q.includes("món")) {
    if (phase === "Kỳ hành kinh") {
      advice.push("• Ưu tiên món ấm & giàu sắt: cháo gà hạt sen, canh bí đỏ thịt băm, thịt bò xào mềm, trứng luộc.");
      advice.push("• Đồ uống ấm: trà gừng mật ong, nước ấm, sữa hạt ấm.");
      advice.push("• Tránh đồ lạnh, trà sữa nhiều đá, cà phê đậm và đồ cay nóng vì dễ tăng co bóp bụng.");
    } else if (phase.includes("hoàng thể")) {
      advice.push("• Giai đoạn PMS hay thèm ngọt & dễ giữ nước: socola đen 70%, chuối, yến mạch, hạt óc chó, trà hoa cúc.");
      advice.push("• Giảm đồ quá mặn & nhiều đường tinh luyện để em ấy đỡ chướng bụng, nổi mụn.");
    } else {
      advice.push("• Bổ sung rau xanh, trái cây tươi giàu vitamin C, cá hồi/trứng và uống đủ 1.5–2 lít nước/ngày.");
    }
  } else if (q.includes("nói") || q.includes("an ủi") || q.includes("tâm trạng") || q.includes("dỗ") || q.includes("nhắn")) {
    advice.push("• Ưu tiên lắng nghe trước khi khuyên: \"Hôm nay em có mệt không? Kể anh nghe với nhé, anh luôn ở đây.\"");
    advice.push("• Hỏi cụ thể thay vì chung chung: \"Em muốn anh mua đồ ấm qua hay ôm em ngủ một lát?\"");
    if (phase.includes("hoàng thể") || phase === "Kỳ hành kinh") {
      advice.push("• Tránh câu \"em nhạy cảm quá rồi\" — thay bằng sự kiên nhẫn, một cái ôm dài và hành động nhỏ.");
    }
  } else if (q.includes("chuẩn bị") || q.includes("sắp") || q.includes("khi nào")) {
    advice.push(`• Dự kiến kỳ tiếp theo còn khoảng ${daysUntilNext} ngày (${summary}).`);
    advice.push("• Nên chuẩn bị sẵn túi chườm ấm, trà gừng/mật ong, băng vệ sinh loại em ấy quen dùng và một món snack yêu thích.");
    advice.push("• Sắp xếp lịch rảnh nhẹ nhàng hơn trong 2 ngày đầu kỳ để em ấy có thể nghỉ ngơi thoải mái.");
  } else if (q.includes("đau") || q.includes("mệt") || q.includes("bụng") || q.includes("lưng")) {
    advice.push("• Chườm ấm vùng bụng dưới hoặc thắt lưng khoảng 15–20 phút giúp giãn cơ, dịu cơn đau.");
    advice.push("• Pha nước ấm/trà gừng và nhắc em ấy nghỉ ngơi ở tư thế thoải mái, tránh mang vác nặng.");
    advice.push("• Nếu đau dữ dội bất thường, kéo dài hoặc kèm sốt/chóng mặt thì nên đưa em ấy đi khám bác sĩ.");
  } else {
    advice.push(`• Phân tích nhanh: ${summary}. ${symsNote}`);
    if (phase === "Kỳ hành kinh") {
      advice.push("• Trọng tâm hôm nay: GIỮ ẤM & NGHỈ NGƠI. Chủ động hỏi thăm nhẹ nhàng, mang đồ ấm, không hối thúc.");
      advice.push("• Gợi ý hành động: chuẩn bị túi chườm ấm, nấu/mua canh nóng và gửi một lời chúc ngọt ngào.");
    } else if (phase.includes("hoàng thể")) {
      advice.push("• Trọng tâm hôm nay: KIÊN NHẪN & TINH TẾ. Hormon dao động khiến em ấy dễ mệt, ngủ kém hoặc nhạy cảm hơn bình thường.");
      advice.push("• Gợi ý hành động: hạn chế tranh luận chuyện nhỏ, rủ đi dạo nhẹ buổi tối, tặng món ăn vặt lành mạnh.");
    } else if (phase.includes("rụng trứng")) {
      advice.push("• Trọng tâm hôm nay: KẾT NỐI & HẸN HÒ. Năng lượng và tâm trạng thường tích cực nhất chu kỳ!");
      advice.push("• Gợi ý hành động: lên kèo đi ăn hoặc dạo phố buổi tối, chụp vài tấm ảnh kỷ niệm hai đứa.");
    } else {
      advice.push("• Trọng tâm hôm nay: ĐỒNG HÀNH NĂNG ĐỘNG. Em ấy đang hồi phục năng lượng tốt, rất hợp cùng tập nhẹ hoặc thử quán ăn mới.");
    }
  }

  return c.json({
    reply: advice.join("\n"),
    summary,
    phase,
    source: "hieuly-ai",
  });
});

app.post("/api/cycle/logs", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  if ((user.gender || "").toLowerCase() !== "female") {
    return c.json({ error: "Chỉ bạn nữ mới có thể nhập dữ liệu ngày đến tháng và triệu chứng" }, 403);
  }

  const body = (await c.req.json().catch(() => ({}))) as {
    logDate?: string;
    flowLevel?: number;
    symptoms?: string[];
    note?: string;
  };
  const logDate = (body.logDate || todayIso()).slice(0, 10);
  const flowLevel = Math.min(4, Math.max(0, Number(body.flowLevel || 0)));
  const symptoms = Array.isArray(body.symptoms) ? body.symptoms.map(String) : [];
  const note = (body.note || "").trim();
  const id = generateId();
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO cycle_logs (id, couple_id, log_date, flow_level, symptoms_json, note, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?)`,
  )
    .bind(id, user.couple_id, logDate, flowLevel, JSON.stringify(symptoms), note, now)
    .run();

  const log = { id, coupleId: user.couple_id, logDate, flowLevel, symptoms, note, createdAt: now };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "cycle_updated",
      senderId: user.id,
      timestamp: now,
      payload: log,
    }),
  );

  return c.json({ item: log }, 201);
});

// ---------- Screen Notes (Draw on Partner's Screen / Lock Screen Widget) ----------
app.get("/api/screen-notes/latest", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const row = await c.env.DB.prepare(
    `SELECT * FROM screen_notes WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1`,
  )
    .bind(user.couple_id)
    .first<Record<string, unknown>>();

  return c.json({
    item: row
      ? {
          id: String(row.id),
          coupleId: String(row.couple_id),
          authorId: String(row.author_id),
          imageKey: String(row.image_key),
          caption: String(row.caption || ""),
          bgStyle: String(row.bg_style || "lavender"),
          createdAt: Number(row.created_at),
        }
      : null,
  });
});

app.get("/api/screen-notes", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const { results } = await c.env.DB.prepare(
    `SELECT * FROM screen_notes WHERE couple_id = ? ORDER BY created_at DESC LIMIT 30`,
  )
    .bind(user.couple_id)
    .all();

  const items = (results || []).map((row: Record<string, unknown>) => ({
    id: String(row.id),
    coupleId: String(row.couple_id),
    authorId: String(row.author_id),
    imageKey: String(row.image_key),
    caption: String(row.caption || ""),
    bgStyle: String(row.bg_style || "lavender"),
    createdAt: Number(row.created_at),
  }));

  return c.json({ items });
});

app.post("/api/screen-notes", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const body = (await c.req.json().catch(() => ({}))) as {
    imageBase64?: string;
    strokesJson?: string;
    caption?: string;
    bgStyle?: string;
  };
  if (!body.imageBase64) {
    return c.json({ error: "Thiếu dữ liệu ảnh vẽ" }, 400);
  }

  const id = generateId();
  const imageKey = `note_${user.couple_id}_${Date.now()}.png`;
  await putMedia(c.env, imageKey, body.imageBase64, "image/png");

  const caption = (body.caption || "").trim().slice(0, 140);
  const bgStyle = (body.bgStyle || "lavender").trim();
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO screen_notes (id, couple_id, author_id, image_key, strokes_json, caption, bg_style, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
  )
    .bind(id, user.couple_id, user.id, imageKey, body.strokesJson || "[]", caption, bgStyle, now)
    .run();

  const note = {
    id,
    coupleId: user.couple_id,
    authorId: user.id,
    imageKey,
    caption,
    bgStyle,
    createdAt: now,
  };

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "screen_note_updated",
      senderId: user.id,
      timestamp: now,
      payload: note,
    }),
  );

  return c.json({ item: note }, 201);
});

app.delete("/api/screen-notes/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);

  const id = c.req.param("id");
  const row = await c.env.DB.prepare(
    `SELECT id, author_id, image_key FROM screen_notes WHERE id = ? AND couple_id = ?`,
  )
    .bind(id, user.couple_id)
    .first<{ id: string; author_id: string; image_key: string }>();

  if (!row) return c.json({ error: "Không tìm thấy Note" }, 404);
  if (row.author_id !== user.id) {
    return c.json({ error: "Bạn chỉ có thể xóa Note do chính mình viết" }, 403);
  }

  await c.env.DB.prepare(`DELETE FROM screen_notes WHERE id = ? AND couple_id = ?`)
    .bind(id, user.couple_id)
    .run();

  if (row.image_key) {
    c.executionCtx.waitUntil(
      c.env.DB.prepare(`DELETE FROM media_blobs WHERE key = ?`).bind(row.image_key).run().catch(() => {}),
    );
  }

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "screen_note_deleted",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id },
    }),
  );

  return c.json({ deleted: true, id });
});

// ---------- Generic Media Upload to R2 (for Chat drawings / photos) ----------
app.post("/api/media/upload", async (c) => {
  const user = c.get("user");
  const body = (await c.req.json().catch(() => ({}))) as {
    base64?: string;
    contentType?: string;
    prefix?: string;
  };
  const prefix = (body.prefix || "chat").replace(/[^a-z0-9_-]/gi, "") || "chat";
  const isPersonalSetting = prefix === "wallpaper" || prefix === "widget_bg" || prefix === "avatar";
  if (!user.couple_id && !isPersonalSetting) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  if (!body.base64) {
    return c.json({ error: "Thiếu dữ liệu tệp" }, 400);
  }

  const contentType = body.contentType || "image/png";
  const ext = contentType.includes("jpeg") || contentType.includes("jpg") ? "jpg" : "png";
  const ownerScope = isPersonalSetting ? user.id : user.couple_id!;
  const key = `${prefix}_${ownerScope}_${Date.now()}_${Math.floor(Math.random() * 1000)}.${ext}`;
  await putMedia(c.env, key, body.base64, contentType);

  return c.json({ key, url: `/api/media/${key}` }, 201);
});

// ---------- Daily Question (SumOne style) ----------
const DAILY_QUESTIONS: string[] = [
  "Khoảnh khắc nào khiến bạn mỉm cười đầu tiên hôm nay?",
  "Điều nhỏ bé nào ở đối phương khiến bạn thấy được yêu nhất?",
  "Nếu cuối tuần này được đi đâu đó bất kỳ, bạn muốn cùng nhau đi đâu?",
  "Món ăn nào bạn muốn cả hai cùng nấu hoặc đi ăn ngay tuần này?",
  "Bài hát nào khiến bạn lập tức nghĩ đến người ấy?",
  "Lần đầu tiên bạn nhận ra mình thích người ấy là khi nào?",
  "Một thói quen dễ thương của đối phương mà bạn cực kỳ thích?",
  "Hôm nay bạn cảm thấy năng lượng của mình đang ở mức mấy/10?",
  "Kỷ niệm đáng nhớ nhất của hai đứa trong tháng vừa qua là gì?",
  "Nếu được gửi một lời cảm ơn ngắn hôm nay, bạn muốn cảm ơn điều gì?",
  "Bộ phim hoặc series nào bạn muốn hai đứa cùng cày lại?",
  "Khi bạn mệt mỏi, điều gì từ người ấy giúp bạn nạp năng lượng nhanh nhất?",
  "Một mục tiêu nhỏ hai đứa muốn hoàn thành trong tháng tới là gì?",
  "Bức ảnh chụp chung nào bạn thích nhất và vì sao?",
  "Nếu có một ngày hoàn toàn rảnh không điện thoại, hai đứa sẽ làm gì?",
  "Món quà tinh thần nào khiến bạn vui hơn cả quà vật chất?",
  "Điều gì ở bản thân mà bạn thấy mình đã tốt hơn từ khi yêu người ấy?",
  "Hôm nay có chuyện gì hơi khó chịu muốn kể cho người ấy nghe không?",
  "Nơi nào hai đứa từng đi mà bạn muốn quay lại thêm lần nữa?",
  "Một điều bất ngờ nho nhỏ bạn đang ấp ủ cho người yêu?",
  "Mùi hương nào gợi bạn nhớ đến người ấy nhất?",
  "Sáng nay lúc thức dậy bạn nghĩ đến điều gì đầu tiên?",
  "Buổi hẹn hò lý tưởng trong mơ của bạn trông như thế nào?",
  "Một lời hứa dễ thương bạn muốn hai đứa giữ trong năm nay?",
  "Nếu đổi vai cho nhau một ngày, bạn sẽ làm gì đầu tiên?",
  "Điều gì giúp bạn cảm thấy an toàn nhất khi ở cạnh đối phương?",
  "Tháng này bạn muốn hai đứa chụp thêm ảnh ở đâu?",
  "Một câu nói của người ấy mà bạn nhớ mãi đến tận bây giờ?",
  "Tối nay bạn muốn ôm, trò chuyện hay cùng chơi một trò nhỏ?",
  "Nếu đặt tên cho câu chuyện tình yêu của hai đứa, bạn sẽ đặt là gì?",
];

function getVnToday(): string {
  return new Date(Date.now() + 7 * 3600 * 1000).toISOString().slice(0, 10);
}

function questionForDate(dateIso: string): string {
  const num = Number(dateIso.replace(/-/g, "")) || 0;
  return DAILY_QUESTIONS[num % DAILY_QUESTIONS.length];
}

async function buildDailyQuestionPayload(env: Env, couple: CoupleRow, userId: string) {
  const today = getVnToday();
  const qText = questionForDate(today);
  const isUser1 = couple.user1_id === userId;

  let row = await env.DB.prepare(
    `SELECT * FROM daily_questions WHERE couple_id = ? AND question_date = ?`,
  )
    .bind(couple.id, today)
    .first<Record<string, unknown>>();

  if (!row) {
    const id = generateId();
    const now = Date.now();
    await env.DB.prepare(
      `INSERT OR IGNORE INTO daily_questions (id, couple_id, question_date, question_text, user1_answer, user2_answer, updated_at)
       VALUES (?, ?, ?, ?, '', '', ?)`,
    )
      .bind(id, couple.id, today, qText, now)
      .run();
    row = await env.DB.prepare(
      `SELECT * FROM daily_questions WHERE couple_id = ? AND question_date = ?`,
    )
      .bind(couple.id, today)
      .first<Record<string, unknown>>();
  }

  const u1Ans = String(row?.user1_answer || "");
  const u2Ans = String(row?.user2_answer || "");
  const myAnswer = isUser1 ? u1Ans : u2Ans;
  const rawPartnerAnswer = isUser1 ? u2Ans : u1Ans;
  const partnerAnswered = rawPartnerAnswer.trim().length > 0;
  const bothAnswered = myAnswer.trim().length > 0 && partnerAnswered;

  const { results: histRows } = await env.DB.prepare(
    `SELECT * FROM daily_questions WHERE couple_id = ? AND question_date != ? AND user1_answer != '' AND user2_answer != '' ORDER BY question_date DESC LIMIT 30`,
  )
    .bind(couple.id, today)
    .all();

  const history = (histRows || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    questionDate: String(r.question_date),
    questionText: String(r.question_text),
    myAnswer: isUser1 ? String(r.user1_answer || "") : String(r.user2_answer || ""),
    partnerAnswer: isUser1 ? String(r.user2_answer || "") : String(r.user1_answer || ""),
  }));

  const streak = history.length + (bothAnswered ? 1 : 0);

  return {
    today: {
      date: today,
      questionText: String(row?.question_text || qText),
      myAnswer,
      partnerAnswer: bothAnswered ? rawPartnerAnswer : "",
      partnerAnswered,
      bothAnswered,
    },
    streak,
    history,
  };
}

app.get("/api/daily-question", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>();
  if (!couple) return c.json({ error: "Không tìm thấy cặp đôi" }, 404);
  return c.json(await buildDailyQuestionPayload(c.env, couple, user.id));
});

app.post("/api/daily-question/answer", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const couple = await c.env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(user.couple_id).first<CoupleRow>();
  if (!couple) return c.json({ error: "Không tìm thấy cặp đôi" }, 404);

  const body = (await c.req.json().catch(() => ({}))) as { answer?: string };
  const answer = (body.answer || "").trim().slice(0, 600);
  if (!answer) return c.json({ error: "Câu trả lời không được để trống" }, 400);

  const today = getVnToday();
  const qText = questionForDate(today);
  const isUser1 = couple.user1_id === user.id;
  const now = Date.now();
  const col = isUser1 ? "user1_answer" : "user2_answer";

  await c.env.DB.prepare(
    `INSERT OR IGNORE INTO daily_questions (id, couple_id, question_date, question_text, user1_answer, user2_answer, updated_at)
     VALUES (?, ?, ?, ?, '', '', ?)`,
  )
    .bind(generateId(), couple.id, today, qText, now)
    .run();

  await c.env.DB.prepare(
    `UPDATE daily_questions SET ${col} = ?, updated_at = ? WHERE couple_id = ? AND question_date = ?`,
  )
    .bind(answer, now, couple.id, today)
    .run();

  const payload = await buildDailyQuestionPayload(c.env, couple, user.id);

  c.executionCtx.waitUntil(
    emitToCouple(c.env, couple.id, {
      type: "daily_question_updated",
      senderId: user.id,
      timestamp: now,
      payload: {
        questionDate: today,
        bothAnswered: payload.today.bothAnswered,
      },
    }),
  );

  return c.json(payload);
});

// ---------- Locket Photos ----------
function formatLocketPhoto(r: Record<string, unknown>) {
  let reactions: Record<string, string> = {};
  try {
    reactions = JSON.parse(String(r.reactions_json || "{}"));
  } catch {
    reactions = {};
  }
  return {
    id: String(r.id),
    coupleId: String(r.couple_id),
    senderId: String(r.sender_id),
    imageKey: String(r.image_key),
    caption: String(r.caption || ""),
    reactions,
    createdAt: Number(r.created_at),
  };
}

app.get("/api/locket", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const { results } = await c.env.DB.prepare(
    `SELECT * FROM locket_photos WHERE couple_id = ? ORDER BY created_at DESC LIMIT 30`,
  )
    .bind(user.couple_id)
    .all();
  return c.json({ items: (results || []).map((r) => formatLocketPhoto(r as Record<string, unknown>)) });
});

app.post("/api/locket", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as { imageBase64?: string; caption?: string };
  if (!body.imageBase64) return c.json({ error: "Thiếu dữ liệu ảnh" }, 400);

  const id = generateId();
  const now = Date.now();
  const imageKey = `locket_${user.couple_id}_${now}.jpg`;
  await putMedia(c.env, imageKey, body.imageBase64, "image/jpeg");
  const caption = (body.caption || "").trim().slice(0, 140);

  await c.env.DB.prepare(
    `INSERT INTO locket_photos (id, couple_id, sender_id, image_key, caption, reactions_json, created_at)
     VALUES (?, ?, ?, ?, ?, '{}', ?)`,
  )
    .bind(id, user.couple_id, user.id, imageKey, caption, now)
    .run();

  const item = { id, coupleId: user.couple_id, senderId: user.id, imageKey, caption, reactions: {}, createdAt: now };
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "locket_photo",
      senderId: user.id,
      timestamp: now,
      payload: item,
    }),
  );
  return c.json({ item }, 201);
});

app.post("/api/locket/:id/react", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  const body = (await c.req.json().catch(() => ({}))) as { emoji?: string };
  const emoji = (body.emoji || "").trim();

  const row = await c.env.DB.prepare("SELECT * FROM locket_photos WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .first<Record<string, unknown>>();
  if (!row) return c.json({ error: "Không tìm thấy ảnh" }, 404);

  let reactions: Record<string, string> = {};
  try {
    reactions = JSON.parse(String(row.reactions_json || "{}"));
  } catch {
    reactions = {};
  }
  if (!emoji || reactions[user.id] === emoji) delete reactions[user.id];
  else reactions[user.id] = emoji;

  await c.env.DB.prepare("UPDATE locket_photos SET reactions_json = ? WHERE id = ?")
    .bind(JSON.stringify(reactions), id)
    .run();

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "locket_reaction",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, emoji: reactions[user.id] || "", reactions },
    }),
  );
  return c.json({ reactions });
});

// ---------- Shared Memory Album & Timeline ----------
app.get("/api/memories", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const { results } = await c.env.DB.prepare(
    `SELECT * FROM memories WHERE couple_id = ? ORDER BY memory_date DESC, created_at DESC LIMIT 100`,
  )
    .bind(user.couple_id)
    .all();
  const items = (results || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    coupleId: String(r.couple_id),
    authorId: String(r.author_id),
    title: String(r.title),
    memoryDate: String(r.memory_date),
    imageKey: String(r.image_key || ""),
    note: String(r.note || ""),
    createdAt: Number(r.created_at),
  }));
  return c.json({ items });
});

app.post("/api/memories", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as {
    title?: string;
    memoryDate?: string;
    note?: string;
    imageBase64?: string;
  };
  const title = (body.title || "").trim().slice(0, 120);
  if (!title) return c.json({ error: "Tiêu đề kỷ niệm không được để trống" }, 400);

  const id = generateId();
  const now = Date.now();
  const memoryDate = (body.memoryDate || getVnToday()).slice(0, 10);
  const note = (body.note || "").trim().slice(0, 600);
  let imageKey = "";
  if (body.imageBase64) {
    imageKey = `mem_${user.couple_id}_${now}.jpg`;
    await putMedia(c.env, imageKey, body.imageBase64, "image/jpeg");
  }

  await c.env.DB.prepare(
    `INSERT INTO memories (id, couple_id, author_id, title, memory_date, image_key, note, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
  )
    .bind(id, user.couple_id, user.id, title, memoryDate, imageKey, note, now)
    .run();

  const item = { id, coupleId: user.couple_id, authorId: user.id, title, memoryDate, imageKey, note, createdAt: now };
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "memory_updated",
      senderId: user.id,
      timestamp: now,
      payload: item,
    }),
  );
  return c.json({ item }, 201);
});

app.delete("/api/memories/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  await c.env.DB.prepare("DELETE FROM memories WHERE id = ? AND couple_id = ?").bind(id, user.couple_id).run();
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "memory_updated",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, deleted: true },
    }),
  );
  return c.json({ ok: true });
});

// ---------- Shared Events & Countdown ----------
app.get("/api/events", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const { results } = await c.env.DB.prepare(
    `SELECT * FROM couple_events WHERE couple_id = ? ORDER BY event_date ASC LIMIT 100`,
  )
    .bind(user.couple_id)
    .all();
  const items = (results || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    coupleId: String(r.couple_id),
    authorId: String(r.author_id),
    title: String(r.title),
    eventDate: String(r.event_date),
    eventType: String(r.event_type || "date"),
    note: String(r.note || ""),
    createdAt: Number(r.created_at),
  }));
  return c.json({ items });
});

app.post("/api/events", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as {
    title?: string;
    eventDate?: string;
    eventType?: string;
    note?: string;
  };
  const title = (body.title || "").trim().slice(0, 120);
  if (!title) return c.json({ error: "Tên sự kiện không được để trống" }, 400);

  const id = generateId();
  const now = Date.now();
  const eventDate = (body.eventDate || getVnToday()).slice(0, 10);
  const eventType = ["birthday", "anniversary", "trip", "date"].includes(body.eventType || "")
    ? String(body.eventType)
    : "date";
  const note = (body.note || "").trim().slice(0, 300);

  await c.env.DB.prepare(
    `INSERT INTO couple_events (id, couple_id, author_id, title, event_date, event_type, note, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
  )
    .bind(id, user.couple_id, user.id, title, eventDate, eventType, note, now)
    .run();

  const item = { id, coupleId: user.couple_id, authorId: user.id, title, eventDate, eventType, note, createdAt: now };
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "event_updated",
      senderId: user.id,
      timestamp: now,
      payload: item,
    }),
  );
  return c.json({ item }, 201);
});

app.delete("/api/events/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  await c.env.DB.prepare("DELETE FROM couple_events WHERE id = ? AND couple_id = ?").bind(id, user.couple_id).run();
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "event_updated",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, deleted: true },
    }),
  );
  return c.json({ ok: true });
});

// ---------- Couple Virtual Pet: My Talking Tom Edition ----------
const TOM_FUR_PRICES: Record<string, number> = {
  tom_grey: 0,
  snow_white: 40,
  ginger: 60,
  siamese: 80,
  midnight: 110,
  pastel_pink: 130,
  golden: 200,
  galaxy: 260,
};

const TOM_EYE_PRICES: Record<string, number> = {
  tom_green: 0,
  amber: 30,
  sky_blue: 45,
  violet: 75,
  heart_pink: 120,
  star_gold: 160,
};

const TOM_ACCESSORY_PRICES: Record<string, number> = {
  none: 0,
  ribbon: 0,
  flower: 35,
  birthday_hat: 45,
  sunglasses: 65,
  chef_hat: 75,
  gaming_headset: 95,
  wizard_hat: 120,
  astronaut: 170,
  crown: 220,
};

const TOM_OUTFIT_PRICES: Record<string, number> = {
  none: 0,
  striped_sweater: 55,
  pink_hoodie: 80,
  star_pajama: 90,
  doctor_coat: 120,
  royal_suit: 165,
  superhero: 210,
};

const TOM_ROOM_PRICES: Record<string, number> = {
  cozy: 0,
  lavender: 0,
  sakura: 70,
  beach: 110,
  gaming: 150,
  starry: 190,
};

const TOM_FOOD_CATALOG: Record<
  string,
  { price: number; hunger: number; happiness: number; xp: number; label: string }
> = {
  milk: { price: 8, hunger: 16, happiness: 6, xp: 10, label: "Sữa ấm" },
  strawberry: { price: 10, hunger: 14, happiness: 10, xp: 12, label: "Dâu tây" },
  cheese: { price: 14, hunger: 22, happiness: 8, xp: 15, label: "Phô mai" },
  salmon: { price: 22, hunger: 32, happiness: 14, xp: 24, label: "Cá hồi" },
  boba: { price: 18, hunger: 14, happiness: 22, xp: 20, label: "Trà sữa" },
  burger: { price: 28, hunger: 42, happiness: 16, xp: 30, label: "Burger" },
  sushi: { price: 36, hunger: 38, happiness: 24, xp: 40, label: "Sushi" },
  cake: { price: 50, hunger: 35, happiness: 40, xp: 65, label: "Bánh kem sinh nhật" },
};

const TOM_BIRTHDAYS: Array<{
  key: string;
  label: string;
  kind: "age" | "streak";
  target: number;
  rewardCoins: number;
}> = [
  { key: "age_1", label: "Sinh nhật 1 tuổi", kind: "age", target: 1, rewardCoins: 80 },
  { key: "age_2", label: "Sinh nhật 2 tuổi", kind: "age", target: 2, rewardCoins: 120 },
  { key: "age_3", label: "Sinh nhật 3 tuổi", kind: "age", target: 3, rewardCoins: 180 },
  { key: "age_5", label: "Sinh nhật 5 tuổi", kind: "age", target: 5, rewardCoins: 300 },
  { key: "streak_7", label: "7 ngày chăm Tom", kind: "streak", target: 7, rewardCoins: 100 },
  { key: "streak_30", label: "30 ngày chăm Tom", kind: "streak", target: 30, rewardCoins: 250 },
];

function computeTomAge(xp: number): {
  age: number;
  ageStage: string;
  xpInAge: number;
  xpForNextAge: number;
} {
  let remaining = Math.max(0, xp);
  let age = 0;
  while (true) {
    const needed =
      age === 0 ? 300 : age === 1 ? 500 : age === 2 ? 700 : age === 3 ? 1000 : age <= 6 ? 1400 : 2000;
    if (remaining < needed) {
      const ageStage =
        age === 0
          ? "Sơ sinh"
          : age === 1
            ? "Mèo con"
            : age <= 3
              ? "Thiếu niên"
              : age <= 6
                ? "Trưởng thành"
                : "Huyền thoại";
      return { age, ageStage, xpInAge: remaining, xpForNextAge: needed };
    }
    remaining -= needed;
    age += 1;
  }
}

function parseJsonObject<T>(raw: unknown, fallback: T): T {
  try {
    const parsed = JSON.parse(String(raw ?? ""));
    return parsed && typeof parsed === "object" ? (parsed as T) : fallback;
  } catch {
    return fallback;
  }
}

function formatPet(r: Record<string, unknown>) {
  const xp = Number(r.xp || 0);
  const { age, ageStage, xpInAge, xpForNextAge } = computeTomAge(xp);
  const birthAt = Number(r.birth_at || 0) || Number(r.updated_at || Date.now());
  const ageDays = Math.max(1, Math.floor((Date.now() - birthAt) / (24 * 3600 * 1000)) + 1);
  const pantry = parseJsonObject<Record<string, number>>(r.pantry_json, {
    milk: 2,
    salmon: 1,
    strawberry: 2,
  });
  const claimedRaw = parseJsonObject<string[]>(r.claimed_birthdays_json, []);
  const claimedBirthdays = Array.isArray(claimedRaw) ? claimedRaw.map(String) : [];
  const unlockedRaw = parseJsonObject<string[]>(r.unlocked_items_json, [
    "none",
    "ribbon",
    "lavender",
    "cozy",
    "tom_grey",
    "tom_green",
  ]);
  const unlockedItems = Array.isArray(unlockedRaw)
    ? Array.from(new Set([...unlockedRaw.map(String), "none", "ribbon", "lavender", "cozy", "tom_grey", "tom_green"]))
    : ["none", "ribbon", "lavender", "cozy", "tom_grey", "tom_green"];

  return {
    coupleId: String(r.couple_id),
    petName: String(r.pet_name || "Tom"),
    petType: "talking_tom",
    xp,
    level: age + 1,
    age,
    ageStage,
    ageDays,
    xpInAge,
    xpForNextAge,
    happiness: Number(r.happiness ?? 80),
    hunger: Number(r.hunger ?? 75),
    hygiene: Number(r.hygiene ?? 85),
    energy: Number(r.energy ?? 85),
    coins: Number(r.coins ?? 50),
    furColor: String(r.fur_color || "tom_grey"),
    eyeColor: String(r.eye_color || "tom_green"),
    accessory: String(r.accessory || "none"),
    outfit: String(r.outfit || "none"),
    roomTheme: String(r.room_theme || "cozy"),
    isSleeping: Number(r.is_sleeping || 0) === 1,
    sleepStartedAt: Number(r.sleep_started_at || 0),
    birthAt,
    lastDecayAt: Number(r.last_decay_at || 0),
    pantry,
    claimedBirthdays,
    unlockedItems,
    lastFedBy: String(r.last_fed_by || ""),
    lastFedAt: Number(r.last_fed_at || 0),
    streakDays: Number(r.streak_days || 1),
    updatedAt: Number(r.updated_at || 0),
  };
}

function applyRealtimeDecay(row: Record<string, unknown>, now: number) {
  let hunger = Number(row.hunger ?? 75);
  let hygiene = Number(row.hygiene ?? 85);
  let energy = Number(row.energy ?? 85);
  let happiness = Number(row.happiness ?? 80);
  const isSleeping = Number(row.is_sleeping || 0) === 1;
  const lastDecayAt = Number(row.last_decay_at || 0) || now;
  const elapsedHours = Math.max(0, (now - lastDecayAt) / (3600 * 1000));

  let changed = !row.last_decay_at || !row.birth_at;
  if (elapsedHours >= 0.15) {
    if (isSleeping) {
      energy = Math.min(100, Math.round(energy + elapsedHours * 14));
      hunger = Math.max(0, Math.round(hunger - elapsedHours * 2));
      hygiene = Math.max(0, Math.round(hygiene - elapsedHours * 1));
    } else {
      hunger = Math.max(0, Math.round(hunger - elapsedHours * 4));
      hygiene = Math.max(0, Math.round(hygiene - elapsedHours * 3));
      energy = Math.max(0, Math.round(energy - elapsedHours * 3));
      const wellBeing = (hunger + hygiene + energy) / 3;
      if (happiness > wellBeing) {
        happiness = Math.max(0, Math.round(happiness - elapsedHours * 2.5));
      }
    }
    changed = true;
  }

  return {
    hunger,
    hygiene,
    energy,
    happiness,
    changed,
    birthAt: Number(row.birth_at || 0) || now,
    lastDecayAt: changed ? now : lastDecayAt,
  };
}

async function getPetLogs(env: Env, coupleId: string) {
  const { results } = await env.DB.prepare(
    `SELECT * FROM pet_logs WHERE couple_id = ? ORDER BY created_at DESC LIMIT 30`,
  )
    .bind(coupleId)
    .all();
  return (results || []).map((r: Record<string, unknown>) => ({
    id: String(r.id),
    userId: String(r.user_id),
    userName: String(r.user_name || "Bạn"),
    action: String(r.action),
    detail: String(r.detail || ""),
    createdAt: Number(r.created_at || 0),
  }));
}

async function getOrCreatePet(env: Env, coupleId: string) {
  const now = Date.now();
  let row = await env.DB.prepare("SELECT * FROM couple_pet WHERE couple_id = ?")
    .bind(coupleId)
    .first<Record<string, unknown>>();
  if (!row) {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO couple_pet (
        couple_id, pet_name, pet_type, xp, level, happiness, hunger, hygiene, energy, coins,
        fur_color, eye_color, accessory, outfit, room_theme, is_sleeping, sleep_started_at,
        birth_at, last_decay_at, pantry_json, claimed_birthdays_json, unlocked_items_json,
        last_fed_by, last_fed_at, streak_days, updated_at
      ) VALUES (
        ?, 'Tom', 'talking_tom', 0, 1, 80, 72, 82, 85, 60,
        'tom_grey', 'tom_green', 'none', 'none', 'cozy', 0, 0,
        ?, ?, '{"milk":2,"salmon":1,"strawberry":2}', '[]', '["none","ribbon","lavender","cozy","tom_grey","tom_green"]',
        '', 0, 1, ?
      )`,
    )
      .bind(coupleId, now, now, now)
      .run();
    row = await env.DB.prepare("SELECT * FROM couple_pet WHERE couple_id = ?")
      .bind(coupleId)
      .first<Record<string, unknown>>();
  }

  if (row) {
    const decayed = applyRealtimeDecay(row, now);
    if (decayed.changed) {
      await env.DB.prepare(
        `UPDATE couple_pet SET hunger = ?, hygiene = ?, energy = ?, happiness = ?, birth_at = ?, last_decay_at = ? WHERE couple_id = ?`,
      )
        .bind(decayed.hunger, decayed.hygiene, decayed.energy, decayed.happiness, decayed.birthAt, decayed.lastDecayAt, coupleId)
        .run();
      row = {
        ...row,
        hunger: decayed.hunger,
        hygiene: decayed.hygiene,
        energy: decayed.energy,
        happiness: decayed.happiness,
        birth_at: decayed.birthAt,
        last_decay_at: decayed.lastDecayAt,
      };
    }
  }
  return formatPet(row || { couple_id: coupleId });
}

app.get("/api/pet", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const [pet, logs] = await Promise.all([
    getOrCreatePet(c.env, user.couple_id),
    getPetLogs(c.env, user.couple_id),
  ]);
  return c.json({ pet, logs });
});

app.post("/api/pet/interact", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as {
    action?: string;
    petName?: string;
    petType?: string;
    furColor?: string;
    eyeColor?: string;
    accessory?: string;
    outfit?: string;
    roomTheme?: string;
    itemKey?: string;
    score?: number;
  };
  const current = await getOrCreatePet(c.env, user.couple_id);
  const action = (body.action || "pet").trim().toLowerCase();
  const now = Date.now();
  const actorName = (user.nickname || user.full_name || "Bạn").trim();

  let xp = current.xp;
  let happiness = current.happiness;
  let hunger = current.hunger;
  let hygiene = current.hygiene;
  let energy = current.energy;
  let coins = current.coins;
  let furColor = current.furColor;
  let eyeColor = current.eyeColor;
  let accessory = current.accessory;
  let outfit = current.outfit;
  let roomTheme = current.roomTheme;
  let isSleeping = current.isSleeping;
  let sleepStartedAt = current.sleepStartedAt;
  const pantry: Record<string, number> = { ...current.pantry };
  const claimedSet = new Set<string>(current.claimedBirthdays);
  const unlockedSet = new Set<string>(current.unlockedItems);
  let petName = current.petName;
  let streakDays = current.streakDays;
  let lastFedBy = current.lastFedBy;
  let lastFedAt = current.lastFedAt;
  let logDetail = "";

  if (action === "rename") {
    if (body.petName && body.petName.trim()) petName = body.petName.trim().slice(0, 20);
    logDetail = `đã đổi tên bé thành ${petName}`;
  } else if (action === "sleep_toggle") {
    isSleeping = !isSleeping;
    if (isSleeping) {
      sleepStartedAt = now;
      logDetail = `đã tắt đèn ru ${petName} ngủ 😴`;
    } else {
      const sleptMins = sleepStartedAt > 0 ? Math.max(1, Math.floor((now - sleepStartedAt) / 60000)) : 1;
      const gain = Math.min(25, Math.max(8, Math.round(sleptMins * 0.6)));
      energy = Math.min(100, energy + gain);
      sleepStartedAt = 0;
      logDetail = `đã bật đèn gọi ${petName} dậy (+${gain} năng lượng)`;
    }
  } else if (action === "equip") {
    if (body.furColor && body.furColor in TOM_FUR_PRICES) {
      const price = TOM_FUR_PRICES[body.furColor];
      if (price > 0 && !unlockedSet.has(body.furColor)) {
        if (coins < price) return c.json({ error: `Cần ${price} xu để mở màu lông này!` }, 400);
        coins -= price;
        unlockedSet.add(body.furColor);
      }
      furColor = body.furColor;
      logDetail = `đã đổi màu lông mới cho ${petName}`;
    }
    if (body.eyeColor && body.eyeColor in TOM_EYE_PRICES) {
      const price = TOM_EYE_PRICES[body.eyeColor];
      if (price > 0 && !unlockedSet.has(body.eyeColor)) {
        if (coins < price) return c.json({ error: `Cần ${price} xu để mở màu mắt này!` }, 400);
        coins -= price;
        unlockedSet.add(body.eyeColor);
      }
      eyeColor = body.eyeColor;
      logDetail = `đã đổi đôi mắt mới cho ${petName}`;
    }
    if (body.accessory && body.accessory in TOM_ACCESSORY_PRICES) {
      const price = TOM_ACCESSORY_PRICES[body.accessory];
      if (price > 0 && !unlockedSet.has(body.accessory)) {
        if (coins < price) return c.json({ error: `Cần ${price} xu để mua phụ kiện này!` }, 400);
        coins -= price;
        unlockedSet.add(body.accessory);
      }
      accessory = body.accessory;
      logDetail = `đã đội phụ kiện mới cho ${petName}`;
    }
    if (body.outfit && body.outfit in TOM_OUTFIT_PRICES) {
      const price = TOM_OUTFIT_PRICES[body.outfit];
      if (price > 0 && !unlockedSet.has(body.outfit)) {
        if (coins < price) return c.json({ error: `Cần ${price} xu để mua trang phục này!` }, 400);
        coins -= price;
        unlockedSet.add(body.outfit);
      }
      outfit = body.outfit;
      logDetail = `đã mặc trang phục mới cho ${petName}`;
    }
    if (body.roomTheme && body.roomTheme in TOM_ROOM_PRICES) {
      const price = TOM_ROOM_PRICES[body.roomTheme];
      if (price > 0 && !unlockedSet.has(body.roomTheme)) {
        if (coins < price) return c.json({ error: `Cần ${price} xu để mở khóa chủ đề phòng này!` }, 400);
        coins -= price;
        unlockedSet.add(body.roomTheme);
      }
      roomTheme = body.roomTheme;
      logDetail = `đã trang trí phòng mới cho ${petName}`;
    }
  } else if (action === "buy_food") {
    const key = (body.itemKey || "milk").trim();
    const food = TOM_FOOD_CATALOG[key];
    if (!food) return c.json({ error: "Món ăn không hợp lệ" }, 400);
    if (coins < food.price) return c.json({ error: `Cần ${food.price} xu để mua ${food.label}!` }, 400);
    coins -= food.price;
    pantry[key] = (pantry[key] || 0) + 1;
    logDetail = `đã mua ${food.label} vào tủ lạnh cho ${petName}`;
  } else if (action === "claim_birthday") {
    const key = (body.itemKey || "").trim();
    const milestone = TOM_BIRTHDAYS.find((m) => m.key === key);
    if (!milestone) return c.json({ error: "Mốc sinh nhật không hợp lệ" }, 400);
    if (claimedSet.has(key)) return c.json({ error: "Bạn đã nhận quà mốc này rồi!" }, 400);
    const qualified =
      milestone.kind === "age" ? current.age >= milestone.target : current.streakDays >= milestone.target;
    if (!qualified) return c.json({ error: "Chưa đủ điều kiện để nhận quà sinh nhật này!" }, 400);
    claimedSet.add(key);
    coins += milestone.rewardCoins;
    happiness = Math.min(100, happiness + 25);
    logDetail = `đã nhận quà ${milestone.label} (+${milestone.rewardCoins} xu 🎂)`;
  } else {
    // Wake Tom gently if interacting in other rooms while sleeping
    if (isSleeping && action !== "sleep") {
      isSleeping = false;
      sleepStartedAt = 0;
    }

    if (action === "feed") {
      if (hunger >= 96) {
        return c.json({ error: `${petName} đang no căng rồi, lát nữa hãy cho ăn nhé!` }, 400);
      }
      const key = (body.itemKey || "milk").trim();
      const food = TOM_FOOD_CATALOG[key] || TOM_FOOD_CATALOG.milk;
      const qty = pantry[key] || 0;
      if (qty <= 0) {
        if (coins < food.price) {
          return c.json({ error: `Hết ${food.label} rồi! Cần ${food.price} xu hoặc chơi mini-game kiếm thêm xu nhé.` }, 400);
        }
        coins -= food.price;
      } else {
        pantry[key] = qty - 1;
      }
      hunger = Math.min(100, hunger + food.hunger);
      happiness = Math.min(100, happiness + food.happiness);
      hygiene = Math.max(0, hygiene - 3);
      xp += food.xp;
      logDetail = `đã cho ${petName} ăn ${food.label} (+${food.xp} XP)`;
    } else if (action === "bath") {
      if (hygiene >= 96) {
        return c.json({ error: `${petName} đang sạch bóng rồi!` }, 400);
      }
      hygiene = Math.min(100, hygiene + 38);
      happiness = Math.min(100, happiness + 10);
      xp += 22;
      coins += 8;
      logDetail = `đã tắm bọt sạch sẽ cho ${petName} (+22 XP, +8 xu)`;
    } else if (action === "rinse") {
      hygiene = Math.min(100, hygiene + 18);
      happiness = Math.min(100, happiness + 4);
      xp += 10;
      coins += 3;
      logDetail = `đã rửa mặt nhanh cho ${petName} (+10 XP)`;
    } else if (action === "play" || action === "minigame_reward") {
      if (energy < 15) {
        return c.json({ error: `${petName} đang mệt lử rồi! Sang Phòng ngủ tắt đèn cho bé nghỉ nhé.` }, 400);
      }
      if (hunger < 12) {
        return c.json({ error: `${petName} đói bụng quá không chơi nổi đâu!` }, 400);
      }
      const rawScore = Math.max(0, Math.min(100, Number(body.score || 10)));
      const earnedCoins = action === "minigame_reward" ? Math.min(40, Math.max(6, Math.round(rawScore * 1.8))) : 10;
      const earnedXp = action === "minigame_reward" ? Math.min(45, Math.max(10, Math.round(rawScore * 2.1))) : 18;
      happiness = Math.min(100, happiness + 20);
      energy = Math.max(0, energy - 12);
      hunger = Math.max(0, hunger - 7);
      hygiene = Math.max(0, hygiene - 8);
      xp += earnedXp;
      coins += earnedCoins;
      logDetail =
        action === "minigame_reward"
          ? `chơi Bắt cá đạt ${rawScore} điểm (+${earnedCoins} xu, +${earnedXp} XP)`
          : `đã chơi cùng ${petName} (+${earnedCoins} xu, +${earnedXp} XP)`;
    } else if (action === "tickle") {
      if (energy < 8) return c.json({ error: `${petName} buồn ngủ quá rồi!` }, 400);
      happiness = Math.min(100, happiness + 10);
      energy = Math.max(0, energy - 2);
      xp += 8;
      coins += 4;
      logDetail = `đã cù lét ${petName} cười nắc nẻ (+8 XP, +4 xu)`;
    } else if (action === "treat") {
      const food = TOM_FOOD_CATALOG.cake;
      if (coins < food.price) return c.json({ error: `Cần ${food.price} xu để mua bánh kem!` }, 400);
      coins -= food.price;
      xp += food.xp;
      happiness = Math.min(100, happiness + food.happiness);
      hunger = Math.min(100, hunger + food.hunger);
      logDetail = `đã tặng bánh kem sinh nhật cho ${petName} (+${food.xp} XP!)`;
    } else {
      // pet
      if (energy < 8) return c.json({ error: `${petName} buồn ngủ rồi, sang Phòng ngủ tắt đèn nhé!` }, 400);
      happiness = Math.min(100, happiness + 8);
      xp += 6;
      coins += 3;
      logDetail = `đã vuốt ve ${petName} (+6 XP, +3 xu)`;
    }

    if (current.lastFedAt > 0) {
      const prevDay = new Date(current.lastFedAt + 7 * 3600 * 1000).toISOString().slice(0, 10);
      const todayVn = getVnToday();
      if (prevDay !== todayVn) streakDays += 1;
    }
    lastFedBy = user.id;
    lastFedAt = now;
  }

  const prevAge = current.age;
  const { age } = computeTomAge(xp);
  const level = age + 1;
  const unlockedItems = Array.from(unlockedSet);
  const claimedBirthdays = Array.from(claimedSet);

  await c.env.DB.prepare(
    `UPDATE couple_pet
     SET pet_name = ?, pet_type = 'talking_tom', xp = ?, level = ?, happiness = ?, hunger = ?, hygiene = ?, energy = ?, coins = ?,
         fur_color = ?, eye_color = ?, accessory = ?, outfit = ?, room_theme = ?, is_sleeping = ?, sleep_started_at = ?,
         pantry_json = ?, claimed_birthdays_json = ?, unlocked_items_json = ?, last_fed_by = ?, last_fed_at = ?, streak_days = ?,
         last_decay_at = ?, updated_at = ?
     WHERE couple_id = ?`,
  )
    .bind(
      petName, xp, level, happiness, hunger, hygiene, energy, coins,
      furColor, eyeColor, accessory, outfit, roomTheme, isSleeping ? 1 : 0, sleepStartedAt,
      JSON.stringify(pantry), JSON.stringify(claimedBirthdays), JSON.stringify(unlockedItems),
      lastFedBy, lastFedAt, streakDays, now, now, user.couple_id,
    )
    .run();

  if (age > prevAge) {
    await c.env.DB.prepare(
      `INSERT INTO pet_logs (id, couple_id, user_id, user_name, action, detail, created_at)
       VALUES (?, ?, ?, ?, 'birthday', ?, ?)`,
    )
      .bind(generateId(), user.couple_id, user.id, "Hệ thống", `🎉 Chúc mừng sinh nhật ${petName} lên ${age} tuổi!`, now)
      .run();
  }

  if (logDetail) {
    await c.env.DB.prepare(
      `INSERT INTO pet_logs (id, couple_id, user_id, user_name, action, detail, created_at)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
    )
      .bind(generateId(), user.couple_id, user.id, actorName, action, logDetail, now)
      .run();
  }

  const pet = formatPet({
    couple_id: user.couple_id,
    pet_name: petName,
    pet_type: "talking_tom",
    xp,
    level,
    happiness,
    hunger,
    hygiene,
    energy,
    coins,
    fur_color: furColor,
    eye_color: eyeColor,
    accessory,
    outfit,
    room_theme: roomTheme,
    is_sleeping: isSleeping ? 1 : 0,
    sleep_started_at: sleepStartedAt,
    birth_at: current.birthAt,
    last_decay_at: now,
    pantry_json: JSON.stringify(pantry),
    claimed_birthdays_json: JSON.stringify(claimedBirthdays),
    unlocked_items_json: JSON.stringify(unlockedItems),
    last_fed_by: lastFedBy,
    last_fed_at: lastFedAt,
    streak_days: streakDays,
    updated_at: now,
  });
  const logs = await getPetLogs(c.env, user.couple_id);

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "pet_updated",
      senderId: user.id,
      timestamp: now,
      payload: { ...pet, action, birthdayUp: age > prevAge },
    }),
  );
  return c.json({ pet, logs });
});

// ---------- Love Coupons ----------
function formatCoupon(r: Record<string, unknown>) {
  return {
    id: String(r.id),
    coupleId: String(r.couple_id),
    creatorId: String(r.creator_id),
    title: String(r.title),
    description: String(r.description || ""),
    emoji: String(r.emoji || "🎟️"),
    isRedeemed: Number(r.is_redeemed) === 1,
    redeemedBy: String(r.redeemed_by || ""),
    redeemedAt: Number(r.redeemed_at || 0),
    createdAt: Number(r.created_at || 0),
  };
}

app.get("/api/coupons", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const { results } = await c.env.DB.prepare(
    `SELECT * FROM love_coupons WHERE couple_id = ? ORDER BY is_redeemed ASC, created_at DESC LIMIT 80`,
  )
    .bind(user.couple_id)
    .all();
  return c.json({ items: (results || []).map((r) => formatCoupon(r as Record<string, unknown>)) });
});

app.post("/api/coupons", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as {
    title?: string;
    description?: string;
    emoji?: string;
  };
  const title = (body.title || "").trim().slice(0, 80);
  if (!title) return c.json({ error: "Tên phiếu không được để trống" }, 400);
  const id = generateId();
  const now = Date.now();
  const description = (body.description || "").trim().slice(0, 240);
  const emoji = (body.emoji || "🎟️").trim().slice(0, 8);

  await c.env.DB.prepare(
    `INSERT INTO love_coupons (id, couple_id, creator_id, title, description, emoji, is_redeemed, redeemed_by, redeemed_at, created_at)
     VALUES (?, ?, ?, ?, ?, ?, 0, '', 0, ?)`,
  )
    .bind(id, user.couple_id, user.id, title, description, emoji, now)
    .run();

  const item = {
    id,
    coupleId: user.couple_id,
    creatorId: user.id,
    title,
    description,
    emoji,
    isRedeemed: false,
    redeemedBy: "",
    redeemedAt: 0,
    createdAt: now,
  };
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "coupon_updated",
      senderId: user.id,
      timestamp: now,
      payload: { ...item, action: "created" },
    }),
  );
  return c.json({ item }, 201);
});

app.post("/api/coupons/:id/redeem", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  const row = await c.env.DB.prepare("SELECT * FROM love_coupons WHERE id = ? AND couple_id = ?")
    .bind(id, user.couple_id)
    .first<Record<string, unknown>>();
  if (!row) return c.json({ error: "Không tìm thấy phiếu" }, 404);
  if (Number(row.is_redeemed) === 1) return c.json({ error: "Phiếu này đã được sử dụng rồi" }, 409);

  const now = Date.now();
  await c.env.DB.prepare("UPDATE love_coupons SET is_redeemed = 1, redeemed_by = ?, redeemed_at = ? WHERE id = ?")
    .bind(user.id, now, id)
    .run();

  const item = formatCoupon({ ...row, is_redeemed: 1, redeemed_by: user.id, redeemed_at: now });
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "coupon_updated",
      senderId: user.id,
      timestamp: now,
      payload: { ...item, action: "redeemed" },
    }),
  );
  return c.json({ item });
});

app.delete("/api/coupons/:id", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const id = c.req.param("id");
  await c.env.DB.prepare("DELETE FROM love_coupons WHERE id = ? AND couple_id = ?").bind(id, user.couple_id).run();
  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "coupon_updated",
      senderId: user.id,
      timestamp: Date.now(),
      payload: { id, deleted: true },
    }),
  );
  return c.json({ ok: true });
});

// ---------- Wellness: Screen Time, Steps & Sleep (shared between couple) ----------
function formatWellness(r: Record<string, unknown> | null, userId: string, statDate: string) {
  if (!r) {
    return {
      userId,
      statDate,
      screenTimeMinutes: 0,
      topApps: [] as Array<{ appName: string; packageName: string; minutes: number }>,
      steps: 0,
      sleepMinutes: 0,
      healthSource: "",
      updatedAt: 0,
    };
  }
  let topApps: Array<{ appName: string; packageName: string; minutes: number }> = [];
  try {
    const parsed = JSON.parse(String(r.top_apps_json || "[]"));
    if (Array.isArray(parsed)) {
      topApps = parsed.slice(0, 8).map((a: Record<string, unknown>) => ({
        appName: String(a.appName || a.packageName || "App"),
        packageName: String(a.packageName || ""),
        minutes: Math.max(0, Number(a.minutes || 0)),
      }));
    }
  } catch {
    topApps = [];
  }
  return {
    userId: String(r.user_id),
    statDate: String(r.stat_date),
    screenTimeMinutes: Math.max(0, Number(r.screen_time_minutes || 0)),
    topApps,
    steps: Math.max(0, Number(r.steps || 0)),
    sleepMinutes: Math.max(0, Number(r.sleep_minutes || 0)),
    healthSource: String(r.health_source || ""),
    updatedAt: Number(r.updated_at || 0),
  };
}

app.get("/api/wellness", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const date = (c.req.query("date") || getVnToday()).slice(0, 10);
  const { results } = await c.env.DB.prepare(
    `SELECT * FROM wellness_daily WHERE couple_id = ? AND stat_date = ?`,
  )
    .bind(user.couple_id, date)
    .all();

  const rows = (results || []) as Array<Record<string, unknown>>;
  const mineRow = rows.find((r) => String(r.user_id) === user.id) || null;
  const partnerRow = rows.find((r) => String(r.user_id) !== user.id) || null;

  return c.json({
    date,
    mine: formatWellness(mineRow, user.id, date),
    partner: formatWellness(partnerRow, partnerRow ? String(partnerRow.user_id) : "", date),
  });
});

app.post("/api/wellness/sync", async (c) => {
  const user = c.get("user");
  if (!user.couple_id) return c.json({ error: "Chưa liên kết cặp đôi" }, 400);
  const body = (await c.req.json().catch(() => ({}))) as {
    statDate?: string;
    screenTimeMinutes?: number;
    topApps?: Array<{ appName?: string; packageName?: string; minutes?: number }>;
    steps?: number;
    sleepMinutes?: number;
    healthSource?: string;
  };
  const date = (body.statDate || getVnToday()).slice(0, 10);
  const screenTimeMinutes = Math.min(1440, Math.max(0, Math.round(Number(body.screenTimeMinutes || 0))));
  const steps = Math.min(200000, Math.max(0, Math.round(Number(body.steps || 0))));
  const sleepMinutes = Math.min(1200, Math.max(0, Math.round(Number(body.sleepMinutes || 0))));
  const healthSource = String(body.healthSource || "").trim().slice(0, 48);
  const topApps = Array.isArray(body.topApps)
    ? body.topApps.slice(0, 8).map((a) => ({
        appName: String(a.appName || a.packageName || "App").slice(0, 48),
        packageName: String(a.packageName || "").slice(0, 80),
        minutes: Math.min(1440, Math.max(0, Math.round(Number(a.minutes || 0)))),
      }))
    : [];
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO wellness_daily (couple_id, user_id, stat_date, screen_time_minutes, top_apps_json, steps, sleep_minutes, health_source, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(couple_id, user_id, stat_date) DO UPDATE SET
       screen_time_minutes = excluded.screen_time_minutes,
       top_apps_json = excluded.top_apps_json,
       steps = CASE WHEN excluded.steps > 0 THEN excluded.steps ELSE wellness_daily.steps END,
       sleep_minutes = CASE WHEN excluded.sleep_minutes > 0 THEN excluded.sleep_minutes ELSE wellness_daily.sleep_minutes END,
       health_source = CASE WHEN excluded.health_source != '' THEN excluded.health_source ELSE wellness_daily.health_source END,
       updated_at = excluded.updated_at`,
  )
    .bind(user.couple_id, user.id, date, screenTimeMinutes, JSON.stringify(topApps), steps, sleepMinutes, healthSource, now)
    .run();

  const mine = formatWellness(
    {
      user_id: user.id,
      stat_date: date,
      screen_time_minutes: screenTimeMinutes,
      top_apps_json: JSON.stringify(topApps),
      steps,
      sleep_minutes: sleepMinutes,
      health_source: healthSource,
      updated_at: now,
    },
    user.id,
    date,
  );

  c.executionCtx.waitUntil(
    emitToCouple(c.env, user.couple_id, {
      type: "wellness_updated",
      senderId: user.id,
      timestamp: now,
      payload: mine,
    }),
  );

  return c.json({ ok: true, mine });
});

export default app;
