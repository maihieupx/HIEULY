import { DurableObject } from "cloudflare:workers";
import type { Env, RealtimeEvent } from "./types";

interface SocketAttachment {
  userId: string;
}

export class CoupleRoomDO extends DurableObject<Env> {
  constructor(ctx: DurableObjectState, env: Env) {
    super(ctx, env);
  }

  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    // Internal broadcast endpoint invoked by Worker routes
    if (url.pathname === "/broadcast" && request.method === "POST") {
      const event = (await request.json()) as RealtimeEvent;
      this.broadcast(event);
      return Response.json({ ok: true });
    }

    // WebSocket upgrade from authenticated client
    const upgradeHeader = request.headers.get("Upgrade");
    if (upgradeHeader !== "websocket") {
      return new Response("Expected Upgrade: websocket", { status: 426 });
    }

    const userId = request.headers.get("X-User-Id") || "";
    if (!userId) {
      return new Response("Missing user identity", { status: 401 });
    }

    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);

    this.ctx.acceptWebSocket(server);
    const attachment: SocketAttachment = { userId };
    server.serializeAttachment(attachment);

    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer): Promise<void> {
    if (typeof message !== "string") return;
    const attachment = ws.deserializeAttachment() as SocketAttachment | null;
    const userId = attachment?.userId || "";

    try {
      const parsed = JSON.parse(message) as { type?: string; payload?: unknown };
      if (parsed.type === "ping") {
        ws.send(JSON.stringify({ type: "pong", timestamp: Date.now() }));
        return;
      }
      if (parsed.type === "chat_typing") {
        this.broadcast(
          {
            type: "chat_typing",
            senderId: userId,
            timestamp: Date.now(),
            payload: parsed.payload ?? { isTyping: true },
          },
          userId,
        );
      }
    } catch {
      // Ignore malformed client frames
    }
  }

  async webSocketClose(ws: WebSocket, code: number, reason: string): Promise<void> {
    try {
      ws.close(code, reason);
    } catch {
      // Socket may already be closed
    }
  }

  async webSocketError(ws: WebSocket): Promise<void> {
    try {
      ws.close(1011, "WebSocket error");
    } catch {
      // Ignore
    }
  }

  private broadcast(event: RealtimeEvent, excludeUserId?: string): void {
    const serialized = JSON.stringify(event);
    for (const socket of this.ctx.getWebSockets()) {
      try {
        if (excludeUserId) {
          const att = socket.deserializeAttachment() as SocketAttachment | null;
          if (att?.userId === excludeUserId) continue;
        }
        socket.send(serialized);
      } catch {
        // Stale socket; runtime will clean up
      }
    }
  }
}
