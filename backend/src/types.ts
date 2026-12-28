import type { CoupleRoomDO } from "./coupleRoom";

export interface Env {
  DB: D1Database;
  MEDIA?: R2Bucket;
  COUPLE_ROOM: DurableObjectNamespace<CoupleRoomDO>;
  JWT_SECRET?: string;
  GOOGLE_CLIENT_ID?: string;
  ALLOW_DEMO_AUTH?: string;
  GITHUB_TOKEN?: string;
  GITHUB_REPO?: string;
  LATEST_VERSION?: string;
  LATEST_RELEASE_NOTES?: string;
  LATEST_APK_URL?: string;
}

export interface UserRow {
  id: string;
  google_sub: string;
  email: string;
  full_name: string;
  nickname: string;
  gender?: string;
  avatar_url: string;
  couple_id: string | null;
  created_at: number;
}

export interface CoupleRow {
  id: string;
  invite_code: string;
  user1_id: string;
  user2_id: string | null;
  is_locked: number;
  love_start_date: string;
  nickname_for_user1: string;
  nickname_for_user2: string;
  chat_theme: string;
  vanish_mode: number;
  created_at: number;
}

export interface JwtPayload {
  sub: string;
  email: string;
  exp: number;
  iat: number;
}

export interface RealtimeEvent {
  type:
    | "chat_message"
    | "chat_reaction"
    | "chat_unsend"
    | "chat_edit"
    | "chat_pin"
    | "chat_typing"
    | "chat_seen"
    | "vanish_mode"
    | "vanish_cleared"
    | "mood_dropped"
    | "wishlist_updated"
    | "wishlist_reminder"
    | "cycle_updated"
    | "cycle_care"
    | "screen_note_updated"
    | "screen_note_deleted"
    | "couple_updated"
    | "daily_question_updated"
    | "locket_photo"
    | "locket_reaction"
    | "memory_updated"
    | "event_updated"
    | "pet_updated"
    | "coupon_updated"
    | "wellness_updated"
    | "pong";
  senderId?: string;
  timestamp: number;
  payload?: unknown;
}

export interface AppVariables {
  user: UserRow;
}
