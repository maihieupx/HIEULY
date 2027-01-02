import {
  Bell,
  BellOff,
  Brush,
  CalendarDays,
  ChevronRight,
  Heart,
  Settings,
  Trash2,
} from 'lucide-react';
import { mediaUrl } from '../lib/api';
import { daysDiff, fmtShort, PHASE_META, predictCycle, todayVnIso } from '../lib/cycle';
import {
  myNickname,
  partnerNickname,
  partnerUser,
  type CoupleInfo,
  type CycleProfile,
  type NoticeItem,
  type RouteKey,
  type ScreenNote,
  type UserProfile,
} from '../lib/types';

function Avatar({ name, url, color }: { name: string; url?: string; color: string }) {
  const src = url ? mediaUrl(url) : '';
  return src ? (
    <img
      src={src}
      alt={name}
      className="w-15 h-15 rounded-full object-cover ring-2 ring-white/80 shadow-md"
    />
  ) : (
    <div
      className="w-15 h-15 rounded-full flex items-center justify-center text-white text-xl font-extrabold ring-2 ring-white/80 shadow-md"
      style={{ backgroundColor: color }}
    >
      {(name || 'H').charAt(0).toUpperCase()}
    </div>
  );
}

export function HomePage({
  user,
  couple,
  wsConnected,
  cycleProfile,
  latestPartnerNote,
  notices,
  onClearNotices,
  onDismissNotice,
  onNavigate,
}: {
  user: UserProfile;
  couple: CoupleInfo;
  wsConnected: boolean;
  cycleProfile: CycleProfile | null;
  latestPartnerNote: ScreenNote | null;
  notices: NoticeItem[];
  onClearNotices: () => void;
  onDismissNotice: (id: string) => void;
  onNavigate: (r: RouteKey) => void;
}) {
  const today = todayVnIso();
  const startIso = couple.loveStartDate.slice(0, 10);
  const totalDays = Math.max(1, daysDiff(startIso, today) + 1);
  const nextMilestone =
    [100, 200, 300, 365, 500, 730, 1000, 1095, 1500, 2000].find((m) => m > totalDays) ??
    (Math.floor(totalDays / 100) + 1) * 100;

  const myNick = myNickname(couple, user.id);
  const pNick = partnerNickname(couple, user.id);
  const pUser = partnerUser(couple, user.id);
  const pred = cycleProfile ? predictCycle(cycleProfile, today) : null;
  const phaseMeta = pred ? PHASE_META[pred.phase] : PHASE_META.MENSTRUAL;

  return (
    <div className="space-y-3.5">
      {/* Floating Liquid Glass Header */}
      <header className="hly-glass rounded-[26px] px-4 py-3 flex items-center justify-between">
        <div>
          <h1 className="text-[22px] font-extrabold tracking-[0.12em] leading-tight">HIEULY</h1>
          <div className="flex items-center gap-1.5 text-xs opacity-75">
            <span
              className={`w-2 h-2 rounded-full ${wsConnected ? 'bg-emerald-500' : 'bg-amber-400'}`}
            />
            <span>{couple.isLocked ? 'Đã khóa 2 người' : 'Chờ ghép đôi'}</span>
          </div>
        </div>
        <button
          onClick={() => onNavigate('settings')}
          className="hly-glass w-10 h-10 rounded-full flex items-center justify-center hover:scale-105 active:scale-95 transition"
          aria-label="Cài đặt"
        >
          <Settings className="w-[18px] h-[18px]" />
        </button>
      </header>

      {/* Hero Love Days + Merged Unread Notices */}
      <section className="hly-glass rounded-[28px] p-5 text-center space-y-4">
        <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-2">
          <div className="flex flex-col items-center gap-1.5">
            <Avatar name={myNick} url={user.avatarUrl} color="#7B6CCB" />
            <span className="text-xs font-bold leading-snug line-clamp-2">{myNick}</span>
          </div>
          <div className="w-11 h-11 rounded-full bg-gradient-to-br from-rose-400 to-pink-500 flex items-center justify-center shadow-md">
            <Heart className="w-5 h-5 text-white fill-white" />
          </div>
          <div className="flex flex-col items-center gap-1.5">
            <Avatar name={pNick} url={pUser?.avatarUrl} color="#F472B6" />
            <span className="text-xs font-bold leading-snug line-clamp-2">{pNick}</span>
          </div>
        </div>

        <div>
          <p className="text-xs font-medium opacity-70">Đã bên nhau</p>
          <div className="text-[42px] font-extrabold leading-tight text-violet-700 dark:text-violet-300">
            {totalDays} ngày
          </div>
          <div className="mt-2 inline-flex px-3.5 py-1 rounded-full bg-white/40 dark:bg-white/10 text-xs font-semibold text-violet-700 dark:text-violet-200">
            Còn {nextMilestone - totalDays} ngày đến mốc {nextMilestone} ngày yêu
          </div>
        </div>

        <div className="h-px bg-white/50 dark:bg-white/15" />

        <div className="text-left space-y-2.5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 font-bold text-[15px]">
              {notices.length > 0 ? (
                <Bell className="w-[18px] h-[18px] text-violet-600 dark:text-violet-300" />
              ) : (
                <BellOff className="w-[18px] h-[18px] opacity-60" />
              )}
              <span>Thông báo chưa xem</span>
              {notices.length > 0 && (
                <span className="px-2 py-0.5 text-[10px] font-bold rounded-full bg-pink-500 text-white">
                  {notices.length}
                </span>
              )}
            </div>
            {notices.length > 0 && (
              <button
                onClick={onClearNotices}
                className="text-[11px] font-bold text-rose-600 bg-rose-500/15 px-2.5 py-1 rounded-full"
              >
                Xóa tất cả
              </button>
            )}
          </div>

          {notices.length === 0 ? (
            <div className="rounded-2xl bg-white/30 dark:bg-white/10 py-3.5 text-center text-xs opacity-70">
              Bạn đã xem và hoàn thành hết thông báo rồi
            </div>
          ) : (
            <div className="space-y-2">
              {notices.slice(0, 5).map((n) => (
                <div
                  key={n.id}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/45 dark:bg-white/10 px-3 py-2.5"
                >
                  <button
                    onClick={() => {
                      onDismissNotice(n.id);
                      onNavigate(n.route);
                    }}
                    className="flex-1 text-left min-w-0"
                  >
                    <p className="text-xs font-bold truncate">{n.title}</p>
                    <p className="text-[11px] opacity-75 truncate">{n.body}</p>
                  </button>
                  <button
                    onClick={() => onDismissNotice(n.id)}
                    className="p-1.5 rounded-xl bg-rose-500/15 text-rose-600"
                    aria-label="Xóa thông báo"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 2. Separate Cycle Summary Card */}
      <button
        onClick={() => onNavigate('cycle')}
        className="w-full hly-glass rounded-[24px] p-4 flex items-center gap-3.5 text-left hover:scale-[1.01] active:scale-[0.99] transition"
      >
        <div
          className="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
          style={{ backgroundColor: `${phaseMeta.color}28`, color: phaseMeta.color }}
        >
          <CalendarDays className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="font-bold text-sm truncate">
            {!pred
              ? 'Chưa thiết lập lịch chu kỳ'
              : pred.hasManualPhase
                ? `Ngày ${pred.currentDay} • ${phaseMeta.title} (tự cập nhật)`
                : pred.isBleedingNow
                  ? `Ngày thứ ${pred.currentPeriodDay} kỳ kinh • ${phaseMeta.title}`
                  : pred.isDueToday
                    ? `Ngày ${pred.currentDay} • Dự kiến đến kỳ hôm nay`
                    : pred.isLate
                      ? `Ngày ${pred.currentDay} • Chậm dự kiến ${pred.lateDays} ngày`
                      : `Ngày ${pred.currentDay} • ${phaseMeta.title}`}
          </p>
          <p className="text-xs opacity-70 truncate mt-0.5">
            {!pred
              ? 'Chạm để xem chi tiết chu kỳ'
              : pred.isBleedingNow
                ? `Giữ ấm bụng • Kỳ tới dự kiến ${fmtShort(pred.nextPeriod)}`
                : `Còn ~${pred.daysUntilNext} ngày (±${pred.variationDays}n) • Rụng trứng ${fmtShort(pred.ovulationDay)}`}
          </p>
        </div>
        <ChevronRight className="w-4 h-4 opacity-50 shrink-0" />
      </button>

      {/* 3. Separate Note Card (exact v1.9.9 slot right below Cycle card!) */}
      <button
        onClick={() => onNavigate('screen_note')}
        className="w-full hly-glass rounded-[24px] p-4 flex items-center gap-3.5 text-left hover:scale-[1.01] active:scale-[0.99] transition"
      >
        <div className="w-11 h-11 rounded-full bg-blue-600/15 text-blue-600 dark:text-blue-400 flex items-center justify-center shrink-0">
          <Brush className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="font-bold text-sm truncate">
            {latestPartnerNote ? `Note • ${pNick}` : 'Note'}
          </p>
          <p className="text-xs opacity-70 truncate mt-0.5">
            {latestPartnerNote
              ? latestPartnerNote.caption || 'Vừa gửi nét vẽ mới — chạm để xem & vẽ lại'
              : `Vẽ tay gửi lời nhắn lên màn hình ${pNick}`}
          </p>
        </div>
        <ChevronRight className="w-4 h-4 opacity-50 shrink-0" />
      </button>
    </div>
  );
}
