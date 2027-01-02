import { useEffect, useRef, useState } from 'react';
import { Heart, Sparkles } from 'lucide-react';
import { api, GOOGLE_WEB_CLIENT_ID, setToken } from '../lib/api';
import type { CoupleInfo, UserProfile } from '../lib/types';

declare global {
  interface Window {
    google?: {
      accounts?: {
        id?: {
          initialize: (cfg: { client_id: string; callback: (r: { credential: string }) => void }) => void;
          renderButton: (el: HTMLElement, opts: Record<string, unknown>) => void;
        };
      };
    };
  }
}

export function AuthPage({
  onAuth,
}: {
  onAuth: (user: UserProfile, couple: CoupleInfo | null, token: string) => void;
}) {
  const googleBtnRef = useRef<HTMLDivElement>(null);
  const [email, setEmail] = useState('');
  const [name, setName] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    const tryInit = () => {
      const g = window.google?.accounts?.id;
      if (!g || !googleBtnRef.current) return false;
      g.initialize({
        client_id: GOOGLE_WEB_CLIENT_ID,
        callback: async ({ credential }) => {
          setBusy(true);
          setError('');
          try {
            const res = await api.loginGoogle(credential);
            setToken(res.token);
            onAuth(res.user, res.couple, res.token);
          } catch (e) {
            setError(e instanceof Error ? e.message : 'Đăng nhập Google thất bại');
          } finally {
            setBusy(false);
          }
        },
      });
      g.renderButton(googleBtnRef.current, {
        theme: 'outline',
        size: 'large',
        shape: 'pill',
        text: 'signin_with',
        width: 280,
      });
      return true;
    };
    if (!tryInit()) {
      const id = window.setInterval(() => {
        if (tryInit()) window.clearInterval(id);
      }, 400);
      return () => window.clearInterval(id);
    }
  }, [onAuth]);

  async function handleDemoLogin(e: React.FormEvent) {
    e.preventDefault();
    if (!email.trim()) return;
    setBusy(true);
    setError('');
    try {
      const res = await api.loginDemo(email.trim(), name.trim() || email.split('@')[0], name.trim());
      setToken(res.token);
      onAuth(res.user, res.couple, res.token);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Đăng nhập thất bại');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-5">
      <div className="hly-glass rounded-[32px] p-8 w-full max-w-[400px] text-center space-y-6">
        <div className="mx-auto w-20 h-20 rounded-full bg-gradient-to-br from-violet-500 to-pink-500 flex items-center justify-center shadow-lg">
          <Heart className="w-10 h-10 text-white fill-white" />
        </div>
        <div className="space-y-1.5">
          <h1 className="text-3xl font-extrabold tracking-wider text-violet-950 dark:text-white">
            HIEULY
          </h1>
          <p className="text-sm text-violet-900/70 dark:text-violet-100/75">
            Không gian riêng tư 2 người — đồng bộ tức thì giữa Web &amp; App Android
          </p>
        </div>

        <div className="flex flex-col items-center gap-3">
          <div ref={googleBtnRef} className="min-h-[44px] flex items-center justify-center" />
          <p className="text-[11px] text-violet-900/55 dark:text-violet-200/55 leading-relaxed">
            Nếu nút Google báo lỗi domain mới, hãy thêm link web này vào Google Cloud OAuth Authorized JavaScript Origins hoặc dùng đăng nhập email bên dưới.
          </p>
        </div>

        <div className="flex items-center gap-3 text-xs text-violet-900/50 dark:text-violet-200/50">
          <div className="flex-1 h-px bg-violet-900/15 dark:bg-white/15" />
          <span className="flex items-center gap-1"><Sparkles className="w-3.5 h-3.5" /> Đăng nhập nhanh</span>
          <div className="flex-1 h-px bg-violet-900/15 dark:bg-white/15" />
        </div>

        <form onSubmit={handleDemoLogin} className="space-y-3 text-left">
          <input
            type="email"
            required
            placeholder="Email (ví dụ: hieu@hieuly.app)"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="w-full rounded-2xl px-4 py-3 text-sm bg-white/70 dark:bg-white/10 border border-white/80 dark:border-white/15 outline-none focus:ring-2 focus:ring-violet-500"
          />
          <input
            type="text"
            placeholder="Tên / biệt danh (tùy chọn)"
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="w-full rounded-2xl px-4 py-3 text-sm bg-white/70 dark:bg-white/10 border border-white/80 dark:border-white/15 outline-none focus:ring-2 focus:ring-violet-500"
          />
          <button
            type="submit"
            disabled={busy}
            className="w-full rounded-2xl py-3 text-sm font-bold text-white bg-gradient-to-r from-violet-600 to-pink-500 shadow-lg hover:opacity-95 active:scale-[0.98] transition disabled:opacity-50"
          >
            {busy ? 'Đang kết nối...' : 'Vào HIEULY Web'}
          </button>
        </form>

        {error && (
          <p className="text-xs font-semibold text-rose-600 dark:text-rose-300 bg-rose-500/10 rounded-xl px-3 py-2">
            {error}
          </p>
        )}
      </div>
    </div>
  );
}
