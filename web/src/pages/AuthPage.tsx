import { useEffect, useRef, useState } from 'react';
import { Heart } from 'lucide-react';
import { api, GOOGLE_WEB_CLIENT_ID, setToken } from '../lib/api';
import type { CoupleInfo, UserProfile } from '../lib/types';

declare global {
  interface Window {
    google?: {
      accounts?: {
        id?: {
          initialize: (cfg: {
            client_id: string;
            ux_mode?: 'popup' | 'redirect';
            use_fedcm_for_prompt?: boolean;
            auto_select?: boolean;
            callback: (r: { credential: string }) => void;
          }) => void;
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
  const onAuthRef = useRef(onAuth);
  onAuthRef.current = onAuth;

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let initialized = false;
    const tryInit = () => {
      if (initialized) return true;
      const g = window.google?.accounts?.id;
      const container = googleBtnRef.current;
      if (!g || !container) return false;
      initialized = true;
      g.initialize({
        client_id: GOOGLE_WEB_CLIENT_ID,
        ux_mode: 'popup',
        auto_select: false,
        use_fedcm_for_prompt: false,
        callback: async ({ credential }) => {
          setBusy(true);
          setError('');
          try {
            const res = await api.loginGoogle(credential);
            setToken(res.token);
            onAuthRef.current(res.user, res.couple, res.token);
          } catch (e) {
            setError(e instanceof Error ? e.message : 'Đăng nhập Google thất bại');
          } finally {
            setBusy(false);
          }
        },
      });
      container.innerHTML = '';
      g.renderButton(container, {
        theme: 'outline',
        size: 'large',
        shape: 'pill',
        text: 'signin_with',
        locale: 'vi',
        width: 280,
      });
      return true;
    };
    if (!tryInit()) {
      const id = window.setInterval(() => {
        if (tryInit()) window.clearInterval(id);
      }, 250);
      return () => window.clearInterval(id);
    }
  }, []);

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
            Không gian riêng tư 2 người
          </p>
        </div>

        <div className="flex flex-col items-center gap-3 pt-1">
          <div ref={googleBtnRef} className="min-h-[44px] flex items-center justify-center relative z-10" />
          {busy && (
            <p className="text-xs font-semibold text-violet-700 dark:text-violet-300">
              Đang xác thực tài khoản Google...
            </p>
          )}
        </div>

        {error && (
          <p className="text-xs font-semibold text-rose-600 dark:text-rose-300 bg-rose-500/10 rounded-xl px-3 py-2">
            {error}
          </p>
        )}
      </div>
    </div>
  );
}
