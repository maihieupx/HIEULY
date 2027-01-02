import { useState } from 'react';
import { ArrowLeft, LogOut, Moon, Sun } from 'lucide-react';
import { api } from '../lib/api';
import type { AppearancePrefs, CoupleInfo, UserProfile } from '../lib/types';

export function SettingsPage({
  user,
  couple,
  prefs,
  onChangePrefs,
  onProfileSaved,
  onSignOut,
  onBack,
}: {
  user: UserProfile;
  couple: CoupleInfo;
  prefs: AppearancePrefs;
  onChangePrefs: (next: AppearancePrefs) => void;
  onProfileSaved: () => void;
  onSignOut: () => void;
  onBack: () => void;
}) {
  const [nickname, setNickname] = useState(user.nickname);
  const [gender, setGender] = useState(user.gender);
  const [loveDate, setLoveDate] = useState(couple.loveStartDate.slice(0, 10));
  const [msg, setMsg] = useState('');

  async function save() {
    try {
      await api.updateMe({ fullName: user.fullName, nickname, gender });
      await api.updateCouple({ loveStartDate: loveDate });
      setMsg('Đã lưu cài đặt hồ sơ ✨');
      onProfileSaved();
    } catch (e) {
      setMsg(e instanceof Error ? e.message : 'Lỗi lưu');
    }
  }

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center gap-2.5">
        <button onClick={onBack} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
          <ArrowLeft className="w-4 h-4" />
        </button>
        <h2 className="font-extrabold text-lg">Cài đặt</h2>
      </div>

      {/* Liquid Glass Live Controls */}
      <div className="hly-glass rounded-[24px] p-4 space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="font-bold text-sm">Kính lỏng &amp; Giao diện</h3>
          <button
            onClick={() => onChangePrefs({ ...prefs, dark: !prefs.dark })}
            className="px-3 py-1.5 rounded-xl bg-white/55 dark:bg-white/10 text-xs font-bold flex items-center gap-1.5"
          >
            {prefs.dark ? <Sun className="w-3.5 h-3.5" /> : <Moon className="w-3.5 h-3.5" />}
            {prefs.dark ? 'Sáng' : 'Tối'}
          </button>
        </div>
        <label className="block text-xs space-y-1">
          <span>Độ phủ màu kính ({Math.round(prefs.glassOpacity * 100)}%)</span>
          <input
            type="range"
            min={0}
            max={0.8}
            step={0.02}
            value={prefs.glassOpacity}
            onChange={(e) => onChangePrefs({ ...prefs, glassOpacity: Number(e.target.value) })}
            className="w-full accent-violet-600"
          />
        </label>
        <label className="block text-xs space-y-1">
          <span>Độ mờ kính ({prefs.glassBlur}px)</span>
          <input
            type="range"
            min={0}
            max={30}
            step={1}
            value={prefs.glassBlur}
            onChange={(e) => onChangePrefs({ ...prefs, glassBlur: Number(e.target.value) })}
            className="w-full accent-violet-600"
          />
        </label>
      </div>

      {/* Profile */}
      <div className="hly-glass rounded-[24px] p-4 space-y-3">
        <h3 className="font-bold text-sm">Hồ sơ &amp; Ngày yêu</h3>
        <input
          value={nickname}
          onChange={(e) => setNickname(e.target.value)}
          placeholder="Biệt danh của bạn"
          className="w-full rounded-xl px-3 py-2.5 text-sm bg-white/65 dark:bg-white/10 outline-none"
        />
        <select
          value={gender}
          onChange={(e) => setGender(e.target.value)}
          className="w-full rounded-xl px-3 py-2.5 text-sm bg-white/65 dark:bg-white/10 outline-none"
        >
          <option value="male">Nam</option>
          <option value="female">Nữ</option>
        </select>
        <input
          type="date"
          value={loveDate}
          onChange={(e) => setLoveDate(e.target.value)}
          className="w-full rounded-xl px-3 py-2.5 text-sm bg-white/65 dark:bg-white/10 outline-none"
        />
        <button onClick={save} className="w-full py-2.5 rounded-2xl bg-violet-600 text-white text-sm font-bold">
          Lưu thay đổi
        </button>
        {msg && <p className="text-xs font-semibold text-emerald-600 text-center">{msg}</p>}
      </div>

      <button
        onClick={onSignOut}
        className="w-full hly-glass rounded-2xl py-3 text-sm font-bold text-rose-600 flex items-center justify-center gap-2"
      >
        <LogOut className="w-4 h-4" /> Đăng xuất
      </button>
    </div>
  );
}
