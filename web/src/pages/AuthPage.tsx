import { useEffect, useRef, useState } from 'react';
import { Heart } from 'lucide-react';
import { api, GOOGLE_WEB_CLIENT_ID, setToken } from '../lib/api';
import type { CoupleInfo, UserProfile } from '../lib/types';

const NONCE_KEY = 'hieuly_oauth_nonce';

function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const part = token.split('.')[1];
    if (!part) return null;
    const b64 = part.replace(/-/g, '+').replace(/_/g, '/');
    const json = atob(b64.padEnd(Math.ceil(b64.length / 4) * 4, '='));
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

export function AuthPage({
  onAuth,
}: {
  onAuth: (user: UserProfile, couple: CoupleInfo | null, token: string) => void;
}) {
  const onAuthRef = useRef(onAuth);
  onAuthRef.current = onAuth;
  const handledHashRef = useRef(false);

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Handle Google OAuth redirect return (#id_token=... in URL hash) — works in EVERY browser, PWA & WebView without popups!
  useEffect(() => {
    if (handledHashRef.current) return;
    const rawHash = window.location.hash;
    if (!rawHash || rawHash.length < 2) return;

    const params = new URLSearchParams(rawHash.slice(1));
    const idToken = params.get('id_token');
    const oauthErr = params.get('error');
    if (!idToken && !oauthErr) return;

    handledHashRef.current = true;
    // Clean token out of the address bar immediately
    window.history.replaceState(null, '', window.location.pathname + window.location.search);

    if (oauthErr) {
      setError(
        oauthErr === 'access_denied'
          ? 'Bạn đã hủy đăng nhập Google.'
          : `Lỗi đăng nhập Google: ${oauthErr}`,
      );
      return;
    }

    if (!idToken) return;
    const expectedNonce = sessionStorage.getItem(NONCE_KEY) || '';
    sessionStorage.removeItem(NONCE_KEY);
    if (expectedNonce) {
      const payload = decodeJwtPayload(idToken);
      if (payload && String(payload.nonce || '') !== expectedNonce) {
        setError('Phiên xác thực không khớp. Vui lòng bấm đăng nhập lại.');
        return;
      }
    }

    setBusy(true);
    setError('');
    api
      .loginGoogle(idToken)
      .then((res) => {
        setToken(res.token);
        onAuthRef.current(res.user, res.couple, res.token);
      })
      .catch((e) => {
        setError(e instanceof Error ? e.message : 'Đăng nhập Google thất bại');
      })
      .finally(() => setBusy(false));
  }, []);

  function startGoogleLogin() {
    setBusy(true);
    setError('');
    const nonce = `${Date.now()}_${Math.random().toString(36).slice(2, 12)}`;
    sessionStorage.setItem(NONCE_KEY, nonce);
    const redirectUri = window.location.origin;
    const url = new URL('https://accounts.google.com/o/oauth2/v2/auth');
    url.searchParams.set('client_id', GOOGLE_WEB_CLIENT_ID);
    url.searchParams.set('redirect_uri', redirectUri);
    url.searchParams.set('response_type', 'id_token');
    url.searchParams.set('scope', 'openid email profile');
    url.searchParams.set('nonce', nonce);
    url.searchParams.set('prompt', 'select_account');
    window.location.assign(url.toString());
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
            Không gian riêng tư 2 người
          </p>
        </div>

        <div className="flex flex-col items-center gap-3 pt-1">
          <button
            type="button"
            onClick={startGoogleLogin}
            disabled={busy}
            className="w-full max-w-[280px] h-[46px] rounded-full bg-white hover:bg-neutral-50 active:scale-[0.98] transition text-[#1f1f1f] font-semibold text-sm shadow-md border border-black/10 flex items-center justify-center gap-3 disabled:opacity-60 cursor-pointer"
          >
            <svg viewBox="0 0 24 24" className="w-5 h-5 shrink-0" aria-hidden="true">
              <path
                fill="#4285F4"
                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
              />
              <path
                fill="#34A853"
                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
              />
              <path
                fill="#FBBC05"
                d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z"
              />
              <path
                fill="#EA4335"
                d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
              />
            </svg>
            <span>{busy ? 'Đang chuyển sang Google...' : 'Đăng nhập bằng Google'}</span>
          </button>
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
