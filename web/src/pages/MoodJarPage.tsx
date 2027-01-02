import { useEffect, useState } from 'react';
import { RefreshCw, Send } from 'lucide-react';
import { api } from '../lib/api';
import { todayVnIso } from '../lib/cycle';
import { MOOD_LIST, MOOD_MAP, type CoupleInfo, type MoodEntry, type UserProfile } from '../lib/types';

const SLOTS = [
  { key: 'morning', label: 'Sáng' },
  { key: 'noon', label: 'Trưa' },
  { key: 'evening', label: 'Tối' },
] as const;

export function MoodJarPage({
  user,
  couple,
  moods,
  onReload,
}: {
  user: UserProfile;
  couple: CoupleInfo;
  moods: MoodEntry[];
  onReload: () => void;
}) {
  const today = todayVnIso();
  const [viewMode, setViewMode] = useState<'day' | 'month'>('day');
  const [selectedDate, setSelectedDate] = useState(today);
  const [slot, setSlot] = useState<string>('morning');
  const [selectedMood, setSelectedMood] = useState('happy');
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState('');
  const [bounceKey, setBounceKey] = useState(0);

  useEffect(() => {
    const h = new Date().getHours();
    setSlot(h >= 21 ? 'evening' : h >= 14 ? 'noon' : 'morning');
  }, []);

  const isMale = user.gender?.toLowerCase() === 'male';
  const myLabel = isMale ? 'Hiếu' : user.gender?.toLowerCase() === 'female' ? 'Ly' : 'Bạn';
  const partnerLabel = isMale ? 'Ly' : user.gender?.toLowerCase() === 'female' ? 'Hiếu' : 'Người yêu';

  const dayEntries = moods.filter((m) => m.entryDate === selectedDate);
  const jarEntries = viewMode === 'day' ? dayEntries : moods;

  async function handleDrop() {
    setBusy(true);
    setStatus('');
    try {
      await api.dropMood({ moodType: selectedMood, slot, note: note.trim(), entryDate: selectedDate });
      setNote('');
      setStatus('Đã thả tâm trạng vào hũ chung ✨');
      setBounceKey((k) => k + 1);
      onReload();
    } catch (e) {
      setStatus(e instanceof Error ? e.message : 'Không thể thả tâm trạng');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center justify-between">
        <h2 className="font-extrabold text-lg">Hũ tâm trạng</h2>
        <div className="flex items-center gap-2">
          <input
            type="date"
            value={selectedDate}
            onChange={(e) => setSelectedDate(e.target.value)}
            className="text-xs font-semibold rounded-xl px-2 py-1.5 bg-white/55 dark:bg-white/10 outline-none"
          />
          <button
            onClick={onReload}
            className="p-2 rounded-full bg-white/50 dark:bg-white/10"
            aria-label="Làm mới"
          >
            <RefreshCw className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Shared Day / Month Jar */}
      <div className="hly-glass rounded-[28px] p-4 space-y-3">
        <div className="flex justify-center">
          <div className="inline-flex p-1 rounded-2xl bg-white/45 dark:bg-white/10 gap-1">
            <button
              onClick={() => setViewMode('day')}
              className={`px-4 py-1.5 rounded-xl text-xs font-bold transition ${
                viewMode === 'day' ? 'bg-violet-600 text-white shadow' : 'opacity-70'
              }`}
            >
              Hũ ngày ({dayEntries.length})
            </button>
            <button
              onClick={() => setViewMode('month')}
              className={`px-4 py-1.5 rounded-xl text-xs font-bold transition ${
                viewMode === 'month' ? 'bg-violet-600 text-white shadow' : 'opacity-70'
              }`}
            >
              Hũ tháng ({moods.length})
            </button>
          </div>
        </div>

        <button
          onClick={() => setBounceKey((k) => k + 1)}
          className="w-full min-h-[190px] rounded-[30px] border-2 border-white/80 dark:border-white/25 bg-white/35 dark:bg-white/5 p-4 flex flex-wrap content-end justify-center gap-2 transition active:scale-[0.99]"
          title="Chạm để lắc hũ"
        >
          {jarEntries.length === 0 ? (
            <p className="text-xs opacity-60 my-auto">Chưa có tâm trạng nào trong hũ</p>
          ) : (
            jarEntries.slice(0, 186).map((m, idx) => {
              const meta = MOOD_MAP[m.moodType] || MOOD_MAP.great;
              const sizeCls =
                viewMode === 'day'
                  ? 'w-11 h-11 text-xl'
                  : jarEntries.length > 80
                    ? 'w-6 h-6 text-[11px]'
                    : jarEntries.length > 30
                      ? 'w-7 h-7 text-xs'
                      : 'w-9 h-9 text-base';
              return (
                <span
                  key={`${m.id}-${bounceKey}`}
                  title={`${meta.label}${m.note ? `: ${m.note}` : ''}`}
                  className={`${sizeCls} rounded-full flex items-center justify-center shadow-sm transition-transform duration-300`}
                  style={{
                    backgroundColor: meta.color,
                    transform: `rotate(${((idx * 19) % 24) - 12}deg)`,
                  }}
                >
                  {meta.emoji}
                </span>
              );
            })
          )}
        </button>

        {/* Hiếu / Ly 3-slot bars */}
        <div className="space-y-2">
          {[
            { label: myLabel, list: dayEntries.filter((e) => e.userId === user.id) },
            { label: partnerLabel, list: dayEntries.filter((e) => e.userId !== user.id) },
          ].map((row) => (
            <div
              key={row.label}
              className="flex items-center gap-3 rounded-2xl bg-white/45 dark:bg-white/10 px-3.5 py-2"
            >
              <span className="w-16 text-center text-xs font-extrabold">{row.label}</span>
              <div className="flex-1 flex justify-center gap-4">
                {SLOTS.map((s) => {
                  const found = row.list.find((e) => e.slot === s.key);
                  const meta = found ? MOOD_MAP[found.moodType] || MOOD_MAP.great : null;
                  return (
                    <div
                      key={s.key}
                      className="w-9 h-9 rounded-full flex items-center justify-center text-base border border-violet-900/15 dark:border-white/25"
                      style={{ backgroundColor: meta ? meta.color : 'rgba(255,255,255,0.28)' }}
                      title={meta ? `${s.label}: ${meta.label}` : s.label}
                    >
                      {meta ? meta.emoji : <span className="text-[10px] opacity-40">{s.label[0]}</span>}
                    </div>
                  );
                })}
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Drop Mood Picker */}
      <div className="hly-glass rounded-[24px] p-4 space-y-3">
        <div className="flex items-center gap-2">
          {SLOTS.map((s) => (
            <button
              key={s.key}
              onClick={() => setSlot(s.key)}
              className={`flex-1 py-2 rounded-xl text-xs font-bold transition ${
                slot === s.key ? 'bg-violet-600 text-white' : 'bg-white/40 dark:bg-white/10'
              }`}
            >
              {s.label}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-4 gap-2">
          {MOOD_LIST.map((m) => {
            const active = selectedMood === m.key;
            return (
              <button
                key={m.key}
                onClick={() => setSelectedMood(m.key)}
                className={`rounded-2xl p-2 flex flex-col items-center gap-1 transition border ${
                  active
                    ? 'ring-2 ring-violet-600 scale-[1.03] border-white'
                    : 'border-transparent bg-white/35 dark:bg-white/10'
                }`}
                style={{ backgroundColor: active ? m.color : undefined }}
              >
                <span className="text-xl">{m.emoji}</span>
                <span className="text-[10px] font-bold leading-tight text-center">{m.label}</span>
              </button>
            );
          })}
        </div>

        <div className="flex gap-2">
          <input
            type="text"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder="Ghi chú nhỏ (tùy chọn)..."
            className="flex-1 rounded-2xl px-3.5 py-2.5 text-sm bg-white/65 dark:bg-white/10 outline-none"
          />
          <button
            onClick={handleDrop}
            disabled={busy}
            className="px-4 py-2.5 rounded-2xl bg-gradient-to-r from-violet-600 to-pink-500 text-white font-bold text-sm flex items-center gap-1.5 shadow disabled:opacity-50"
          >
            <Send className="w-4 h-4" /> Thả
          </button>
        </div>
        {status && <p className="text-xs font-semibold text-violet-700 dark:text-violet-300 text-center">{status}</p>}
        <p className="text-[10px] opacity-55 text-center">Phòng cặp đôi: {couple.isLocked ? '2 thành viên' : couple.inviteCode}</p>
      </div>
    </div>
  );
}
