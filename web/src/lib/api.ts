import type {
  CoupleEvent,
  CoupleInfo,
  CouplePet,
  CycleLog,
  CyclePhaseOverrides,
  CycleResponse,
  DailyQuestionResponse,
  MemoryItem,
  MoodEntry,
  PetLog,
  ScreenNote,
  UserProfile,
  WishlistItem,
} from './types';

export const API_BASE = 'https://hieuly-api.hieuly-api.workers.dev';
export const GOOGLE_WEB_CLIENT_ID =
  '271742766505-e7alnp4lekpo0hqesma83uea0r7slao0.apps.googleusercontent.com';

const TOKEN_KEY = 'hieuly_web_jwt';

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function setToken(token: string) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export function mediaUrl(key: string): string {
  if (!key) return '';
  if (key.startsWith('http')) return key;
  if (key.startsWith('/')) return `${API_BASE}${key}`;
  return `${API_BASE}/api/media/${key}`;
}

async function req<T>(method: string, path: string, body?: unknown, auth = true): Promise<T> {
  const headers: Record<string, string> = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (auth) {
    const t = getToken();
    if (t) headers.Authorization = `Bearer ${t}`;
  }
  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error((data as { error?: string }).error || `Lỗi máy chủ (${res.status})`);
  }
  return data as T;
}

export const api = {
  loginGoogle: (idToken: string) =>
    req<{ token: string; user: UserProfile; couple: CoupleInfo | null }>('POST', '/api/auth/google', { idToken }, false),

  loginDemo: (email: string, fullName: string, nickname = '') =>
    req<{ token: string; user: UserProfile; couple: CoupleInfo | null }>(
      'POST',
      '/api/auth/demo',
      { email, fullName, nickname },
      false,
    ),

  getMe: () => req<{ user: UserProfile; couple: CoupleInfo | null }>('GET', '/api/me'),

  updateMe: (body: { fullName?: string; nickname?: string; gender?: string }) =>
    req<{ user: UserProfile }>('PATCH', '/api/me', body),

  createCouple: (loveStartDate: string, myCoupleNickname: string) =>
    req<{ couple: CoupleInfo }>('POST', '/api/couple/create', { loveStartDate, myCoupleNickname }),

  joinCouple: (inviteCode: string, myCoupleNickname: string) =>
    req<{ couple: CoupleInfo }>('POST', '/api/couple/join', { inviteCode, myCoupleNickname }),

  updateCouple: (body: { loveStartDate?: string; nicknameForUser1?: string; nicknameForUser2?: string }) =>
    req<{ couple: CoupleInfo }>('PATCH', '/api/couple', body),

  getMoods: (month: string) => req<{ items: MoodEntry[] }>('GET', `/api/moods?month=${encodeURIComponent(month)}`),

  dropMood: (body: { moodType: string; slot: string; note: string; entryDate: string }) =>
    req<{ item: MoodEntry }>('POST', '/api/moods', body),

  getScreenNotes: () => req<{ items: ScreenNote[] }>('GET', '/api/screen-notes'),

  sendScreenNote: (imageBase64: string, caption: string, bgStyle = 'white') =>
    req<{ item: ScreenNote }>('POST', '/api/screen-notes', { imageBase64, caption, bgStyle }),

  deleteScreenNote: (id: string) => req<{ deleted: boolean }>('DELETE', `/api/screen-notes/${id}`),

  getCycle: () => req<CycleResponse>('GET', '/api/cycle'),

  cyclePeriodAction: (body: {
    action: string;
    date?: string;
    expectedDate?: string;
    lastPeriodStart?: string;
    lastPeriodEnd?: string;
    periodIsActive?: boolean;
    factors?: string[];
    irregularMode?: boolean;
    note?: string;
    phaseOverrides?: Partial<CyclePhaseOverrides>;
    resetUpcoming?: boolean;
    todayFlowLevel?: number;
  }) => req<CycleResponse>('POST', '/api/cycle/period-action', body),

  addCycleLog: (body: {
    logDate: string;
    flowLevel: number;
    painLevel: number;
    symptoms: string[];
    moodTags: string[];
    waterCups?: number;
    note?: string;
    autoStartPeriod?: boolean;
  }) => req<{ item: CycleLog; autoStartedPeriod?: boolean }>('POST', '/api/cycle/logs', body),

  sendCycleCare: (action: string, message: string, title = '') =>
    req<{ ok: boolean }>('POST', '/api/cycle/care', { action, message, title }),

  askCycleAi: (question: string) =>
    req<{ reply: string; summary: string; phase: string }>('POST', '/api/cycle/ai-assist', { question }),

  getPet: () => req<{ pet: CouplePet; logs: PetLog[] }>('GET', '/api/pet'),

  interactPet: (action: string, extra?: Record<string, unknown>) =>
    req<{ pet: CouplePet; logs: PetLog[] }>('POST', '/api/pet/interact', { action, ...extra }),

  getWishlist: () => req<{ items: WishlistItem[] }>('GET', '/api/wishlist'),

  addWishlist: (body: { tabType: string; title: string; priceText?: string; productUrl?: string; note?: string }) =>
    req<{ item: WishlistItem }>('POST', '/api/wishlist', body),

  toggleWishlist: (id: string, isFulfilled: boolean) =>
    req<{ ok?: boolean }>('PATCH', `/api/wishlist/${id}`, { isFulfilled }),

  deleteWishlist: (id: string) => req<void>('DELETE', `/api/wishlist/${id}`),

  getDailyQuestion: () => req<DailyQuestionResponse>('GET', '/api/daily-question'),

  answerDailyQuestion: (answer: string) =>
    req<DailyQuestionResponse>('POST', '/api/daily-question/answer', { answer }),

  getMemories: () => req<{ items: MemoryItem[] }>('GET', '/api/memories'),

  addMemory: (body: { title: string; memoryDate: string; note: string }) =>
    req<{ item: MemoryItem }>('POST', '/api/memories', body),

  deleteMemory: (id: string) => req<void>('DELETE', `/api/memories/${id}`),

  getEvents: () => req<{ items: CoupleEvent[] }>('GET', '/api/events'),

  addEvent: (body: { title: string; eventDate: string; eventType: string; note: string }) =>
    req<{ item: CoupleEvent }>('POST', '/api/events', body),

  deleteEvent: (id: string) => req<void>('DELETE', `/api/events/${id}`),
};

export function connectRealtime(
  token: string,
  onEvent: (env: { type: string; senderId?: string; timestamp?: number; payload?: Record<string, unknown> }) => void,
  onStatus: (connected: boolean) => void,
): () => void {
  let closed = false;
  let ws: WebSocket | null = null;
  let timer: number | undefined;

  const open = () => {
    if (closed || !token) return;
    const wsUrl = API_BASE.replace(/^http/, 'ws') + `/api/ws?token=${encodeURIComponent(token)}`;
    ws = new WebSocket(wsUrl);
    ws.onopen = () => onStatus(true);
    ws.onmessage = (e) => {
      try {
        const parsed = JSON.parse(String(e.data));
        onEvent(parsed);
      } catch {
        // ignore invalid json
      }
    };
    ws.onclose = () => {
      onStatus(false);
      if (!closed) {
        timer = window.setTimeout(open, 3500);
      }
    };
    ws.onerror = () => onStatus(false);
  };
  open();

  return () => {
    closed = true;
    if (timer) window.clearTimeout(timer);
    ws?.close();
  };
}
