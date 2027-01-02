import { useState } from 'react';
import { HeartHandshake, LogOut } from 'lucide-react';
import { api } from '../lib/api';
import { todayVnIso } from '../lib/cycle';
import type { CoupleInfo, UserProfile } from '../lib/types';

export function PairingPage({
  user,
  onPaired,
  onSignOut,
}: {
  user: UserProfile;
  onPaired: (couple: CoupleInfo) => void;
  onSignOut: () => void;
}) {
  const [mode, setMode] = useState<'join' | 'create'>('join');
  const [inviteCode, setInviteCode] = useState('');
  const [loveDate, setLoveDate] = useState(todayVnIso());
  const [nickname, setNickname] = useState(user.nickname || user.fullName);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const res =
        mode === 'join'
          ? await api.joinCouple(inviteCode.trim().toUpperCase(), nickname.trim())
          : await api.createCouple(loveDate, nickname.trim());
      if (res.couple) onPaired(res.couple);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể ghép đôi');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-5">
      <div className="hly-glass rounded-[32px] p-7 w-full max-w-[400px] space-y-5">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-pink-500/20 flex items-center justify-center text-pink-600">
              <HeartHandshake className="w-6 h-6" />
            </div>
            <div>
              <h2 className="font-extrabold text-lg">Ghép đôi 2 người</h2>
              <p className="text-xs opacity-70">Xin chào, {user.nickname || user.fullName}</p>
            </div>
          </div>
          <button
            onClick={onSignOut}
            className="p-2 rounded-full hover:bg-white/40 transition"
            title="Đăng xuất"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2 p-1 rounded-2xl bg-white/40 dark:bg-white/10">
          <button
            onClick={() => setMode('join')}
            className={`py-2 rounded-xl text-sm font-bold transition ${
              mode === 'join' ? 'bg-violet-600 text-white shadow' : 'opacity-70'
            }`}
          >
            Nhập mã ghép đôi
          </button>
          <button
            onClick={() => setMode('create')}
            className={`py-2 rounded-xl text-sm font-bold transition ${
              mode === 'create' ? 'bg-violet-600 text-white shadow' : 'opacity-70'
            }`}
          >
            Tạo phòng mới
          </button>
        </div>

        <form onSubmit={submit} className="space-y-3">
          <input
            type="text"
            placeholder="Biệt danh của bạn"
            value={nickname}
            onChange={(e) => setNickname(e.target.value)}
            required
            className="w-full rounded-2xl px-4 py-3 text-sm bg-white/70 dark:bg-white/10 border border-white/80 dark:border-white/15 outline-none"
          />
          {mode === 'join' ? (
            <input
              type="text"
              placeholder="Mã 6 ký tự (VD: ABC123)"
              maxLength={6}
              value={inviteCode}
              onChange={(e) => setInviteCode(e.target.value.toUpperCase())}
              required
              className="w-full rounded-2xl px-4 py-3 text-sm font-bold tracking-[0.25em] text-center uppercase bg-white/70 dark:bg-white/10 border border-white/80 dark:border-white/15 outline-none"
            />
          ) : (
            <input
              type="date"
              value={loveDate}
              onChange={(e) => setLoveDate(e.target.value)}
              required
              className="w-full rounded-2xl px-4 py-3 text-sm bg-white/70 dark:bg-white/10 border border-white/80 dark:border-white/15 outline-none"
            />
          )}
          <button
            type="submit"
            disabled={busy}
            className="w-full rounded-2xl py-3 text-sm font-bold text-white bg-gradient-to-r from-violet-600 to-pink-500 shadow-lg disabled:opacity-50"
          >
            {busy ? 'Đang xử lý...' : mode === 'join' ? 'Kết nối ngay' : 'Tạo phòng cặp đôi'}
          </button>
        </form>

        {error && <p className="text-xs font-semibold text-rose-600 text-center">{error}</p>}
      </div>
    </div>
  );
}
