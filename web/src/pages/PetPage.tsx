import { useState } from 'react';
import { Bath, Coins, Gamepad2, Moon, RefreshCw, Sun, Utensils } from 'lucide-react';
import { api } from '../lib/api';
import type { CouplePet, PetLog } from '../lib/types';

function StatBar({ label, value, color }: { label: string; value: number; color: string }) {
  return (
    <div className="space-y-1">
      <div className="flex justify-between text-[11px] font-bold">
        <span>{label}</span>
        <span>{value}%</span>
      </div>
      <div className="h-2.5 rounded-full bg-white/40 dark:bg-white/10 overflow-hidden">
        <div
          className="h-full rounded-l-full transition-all duration-300"
          style={{ width: `${Math.max(4, Math.min(100, value))}%`, backgroundColor: color }}
        />
      </div>
    </div>
  );
}

export function PetPage({
  pet,
  logs,
  onReload,
}: {
  pet: CouplePet | null;
  logs: PetLog[];
  onReload: () => void;
}) {
  const [msg, setMsg] = useState('');
  const [busy, setBusy] = useState(false);

  async function act(action: string, label: string, requireAwake = true) {
    if (!pet) return;
    if (requireAwake && pet.isSleeping) {
      setMsg('😴 Bé đang ngủ! Hãy bật đèn đánh thức bé trước khi ăn, tắm hoặc chơi nhé.');
      return;
    }
    setBusy(true);
    setMsg('');
    try {
      await api.interactPet(action);
      setMsg(`Đã ${label} cho ${pet.petName} ✨`);
      onReload();
    } catch (e) {
      setMsg(e instanceof Error ? e.message : 'Lỗi tương tác');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center justify-between">
        <h2 className="font-extrabold text-lg">Thú cưng • {pet?.petName || 'Tom'}</h2>
        <button onClick={onReload} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
          <RefreshCw className="w-4 h-4" />
        </button>
      </div>

      {!pet ? (
        <div className="hly-glass rounded-[24px] p-8 text-center text-sm opacity-70">Đang tải thú cưng...</div>
      ) : (
        <>
          <div className="hly-glass rounded-[28px] p-5 text-center space-y-4">
            <div className="flex items-center justify-between text-xs font-bold">
              <span className="px-3 py-1 rounded-full bg-amber-500/20 text-amber-700 dark:text-amber-300">
                🔥 {pet.streakDays} ngày
              </span>
              <span className="px-3 py-1 rounded-full bg-violet-500/15">
                {pet.age} tuổi • {pet.ageStage}
              </span>
              <span className="px-3 py-1 rounded-full bg-yellow-400/25 flex items-center gap-1">
                <Coins className="w-3.5 h-3.5 text-amber-600" /> {pet.coins}
              </span>
            </div>

            <div
              className={`mx-auto w-36 h-36 rounded-full flex items-center justify-center text-7xl shadow-inner transition ${
                pet.isSleeping ? 'bg-indigo-950/70' : 'bg-gradient-to-b from-amber-100 to-rose-100 dark:from-violet-900/50 dark:to-pink-900/50'
              }`}
            >
              {pet.isSleeping ? '😴' : '🐱'}
            </div>

            <div className="grid grid-cols-2 gap-3 text-left">
              <StatBar label="No bụng" value={pet.hunger} color="#F59E0B" />
              <StatBar label="Vui vẻ" value={pet.happiness} color="#EC4899" />
              <StatBar label="Sạch sẽ" value={pet.hygiene} color="#06B6D4" />
              <StatBar label="Năng lượng" value={pet.energy} color="#10B981" />
            </div>

            <div className="grid grid-cols-4 gap-2 pt-1">
              <button
                disabled={busy}
                onClick={() => act('feed', 'cho ăn')}
                className="rounded-2xl py-3 bg-amber-500/20 text-amber-800 dark:text-amber-200 flex flex-col items-center gap-1 text-[11px] font-bold"
              >
                <Utensils className="w-4 h-4" /> Ăn
              </button>
              <button
                disabled={busy}
                onClick={() => act('bath', 'tắm')}
                className="rounded-2xl py-3 bg-cyan-500/20 text-cyan-800 dark:text-cyan-200 flex flex-col items-center gap-1 text-[11px] font-bold"
              >
                <Bath className="w-4 h-4" /> Tắm
              </button>
              <button
                disabled={busy}
                onClick={() => act('play', 'chơi')}
                className="rounded-2xl py-3 bg-pink-500/20 text-pink-800 dark:text-pink-200 flex flex-col items-center gap-1 text-[11px] font-bold"
              >
                <Gamepad2 className="w-4 h-4" /> Chơi
              </button>
              <button
                disabled={busy}
                onClick={() => act('sleep', pet.isSleeping ? 'bật đèn' : 'tắt đèn đi ngủ', false)}
                className="rounded-2xl py-3 bg-indigo-500/20 text-indigo-800 dark:text-indigo-200 flex flex-col items-center gap-1 text-[11px] font-bold"
              >
                {pet.isSleeping ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                {pet.isSleeping ? 'Bật đèn' : 'Ngủ'}
              </button>
            </div>
            {msg && <p className="text-xs font-semibold text-violet-700 dark:text-violet-300">{msg}</p>}
          </div>

          <div className="hly-glass rounded-[24px] p-4 space-y-2">
            <h3 className="font-bold text-sm">Nhật ký chăm sóc gần đây</h3>
            {logs.length === 0 ? (
              <p className="text-xs opacity-65">Chưa có hoạt động nào.</p>
            ) : (
              logs.slice(0, 8).map((l) => (
                <div key={l.id} className="text-xs flex justify-between gap-2 bg-white/35 dark:bg-white/10 rounded-xl px-3 py-2">
                  <span className="font-semibold truncate">{l.userName}: {l.detail || l.action}</span>
                </div>
              ))
            )}
          </div>
        </>
      )}
    </div>
  );
}
