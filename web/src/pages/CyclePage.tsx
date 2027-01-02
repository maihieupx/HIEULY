import { useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, RefreshCw, Send, Sparkles } from 'lucide-react';
import { api } from '../lib/api';
import {
  addDays,
  classifyDay,
  EXTERNAL_FACTORS,
  fmtShort,
  MENSTRUAL_STAGES,
  OVULATION_SIGNALS,
  PHASE_META,
  predictCycle,
  todayVnIso,
  type CyclePhaseKey,
} from '../lib/cycle';
import { partnerNickname, type CoupleInfo, type CycleLog, type CyclePeriod, type CycleProfile, type UserProfile } from '../lib/types';

export function CyclePage({
  user,
  couple,
  profile,
  periods,
  logs,
  onReload,
}: {
  user: UserProfile;
  couple: CoupleInfo;
  profile: CycleProfile | null;
  periods: CyclePeriod[];
  logs: CycleLog[];
  onReload: () => void;
}) {
  const isFemale = user.gender?.toLowerCase() === 'female';
  const pNick = partnerNickname(couple, user.id);
  const today = todayVnIso();
  const [monthOffset, setMonthOffset] = useState(0);
  const [showPhasesModal, setShowPhasesModal] = useState(false);
  const [status, setStatus] = useState('');
  const [aiInput, setAiInput] = useState('');
  const [aiBusy, setAiBusy] = useState(false);
  const [aiMsgs, setAiMsgs] = useState<Array<{ me: boolean; text: string }>>([]);

  // Modal state for multi-phase editing
  const [editCurrentPhase, setEditCurrentPhase] = useState('');
  const [editPeriodStart, setEditPeriodStart] = useState('');
  const [editPeriodEnd, setEditPeriodEnd] = useState('');
  const [editBleeding, setEditBleeding] = useState(false);
  const [editMenstrualStage, setEditMenstrualStage] = useState('');
  const [editFollicular, setEditFollicular] = useState('');
  const [editFertileStart, setEditFertileStart] = useState('');
  const [editFertileEnd, setEditFertileEnd] = useState('');
  const [editOvulation, setEditOvulation] = useState('');
  const [editOvSignal, setEditOvSignal] = useState('');
  const [editLuteal, setEditLuteal] = useState('');
  const [editPms, setEditPms] = useState('');
  const [editUpcoming, setEditUpcoming] = useState('');

  const effProfile: CycleProfile = profile || {
    coupleId: couple.id,
    trackerUserId: user.id,
    lastPeriodStart: addDays(today, -12),
    lastPeriodEnd: '',
    periodIsActive: false,
    expectedNextOverride: '',
    cycleLength: 28,
    periodLength: 5,
    lutealLength: 14,
    partnerReminders: true,
    shareSymptoms: true,
    irregularMode: true,
    cycleVariationDays: 3,
    cycleFactors: [],
    updatedAt: Date.now(),
  };

  const pred = useMemo(() => predictCycle(effProfile, today), [effProfile, today]);
  const meta = PHASE_META[pred.phase];

  const activeMonth = useMemo(() => {
    const base = new Date();
    base.setDate(1);
    base.setMonth(base.getMonth() + monthOffset);
    return { year: base.getFullYear(), month: base.getMonth() + 1 };
  }, [monthOffset]);

  const calendarCells = useMemo(() => {
    const first = new Date(activeMonth.year, activeMonth.month - 1, 1);
    const offset = (first.getDay() + 6) % 7; // Monday = 0
    const totalDays = new Date(activeMonth.year, activeMonth.month, 0).getDate();
    const cells: Array<{ day: number; iso: string; kind: ReturnType<typeof classifyDay> } | null> = [];
    for (let i = 0; i < offset; i++) cells.push(null);
    for (let d = 1; d <= totalDays; d++) {
      const iso = `${activeMonth.year}-${String(activeMonth.month).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
      cells.push({ day: d, iso, kind: classifyDay(iso, effProfile, periods, logs, today) });
    }
    return cells;
  }, [activeMonth, effProfile, periods, logs, today]);

  function openPhasesEditor() {
    const ov = effProfile.phaseOverrides;
    setEditCurrentPhase(ov?.currentPhase || '');
    setEditPeriodStart(effProfile.lastPeriodStart.slice(0, 10));
    setEditPeriodEnd(effProfile.lastPeriodEnd?.slice(0, 10) || '');
    setEditBleeding(pred.isBleedingNow);
    setEditMenstrualStage(ov?.menstrualStage || '');
    setEditFollicular(ov?.follicularStart || '');
    setEditFertileStart(ov?.fertileStart || '');
    setEditFertileEnd(ov?.fertileEnd || '');
    setEditOvulation(ov?.ovulationDate || '');
    setEditOvSignal(ov?.ovulationSignal || '');
    setEditLuteal(ov?.lutealStart || '');
    setEditPms(ov?.pmsStart || '');
    setEditUpcoming(effProfile.expectedNextOverride || '');
    setShowPhasesModal(true);
  }

  async function savePhases() {
    try {
      await api.cyclePeriodAction({
        action: 'update_phases',
        lastPeriodStart: editPeriodStart,
        lastPeriodEnd: editBleeding ? '' : editPeriodEnd,
        periodIsActive: editBleeding,
        expectedDate: editUpcoming,
        phaseOverrides: {
          currentPhase: editCurrentPhase,
          menstrualStage: editMenstrualStage,
          follicularStart: editFollicular,
          fertileStart: editFertileStart,
          fertileEnd: editFertileEnd,
          ovulationDate: editOvulation,
          ovulationSignal: editOvSignal,
          lutealStart: editLuteal,
          pmsStart: editPms,
        },
      });
      setShowPhasesModal(false);
      setStatus('Đã cập nhật các giai đoạn (mục không chỉnh giữ mặc định)!');
      onReload();
    } catch (e) {
      setStatus(e instanceof Error ? e.message : 'Lỗi cập nhật');
    }
  }

  async function askAi(q: string) {
    if (!q.trim() || aiBusy) return;
    setAiMsgs((prev) => [...prev, { me: true, text: q.trim() }]);
    setAiInput('');
    setAiBusy(true);
    try {
      const r = await api.askCycleAi(q.trim());
      setAiMsgs((prev) => [...prev, { me: false, text: r.reply }]);
    } catch (e) {
      setAiMsgs((prev) => [...prev, { me: false, text: e instanceof Error ? e.message : 'Lỗi AI' }]);
    } finally {
      setAiBusy(false);
    }
  }

  const pct = Math.min(100, Math.max(5, (pred.currentDay / Math.max(pred.cycleLen, pred.currentDay)) * 100));

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center justify-between">
        <h2 className="font-extrabold text-lg">Chu kỳ &amp; Chăm sóc</h2>
        <button onClick={onReload} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
          <RefreshCw className="w-4 h-4" />
        </button>
      </div>

      {/* Ring Card */}
      <div className="hly-glass rounded-[28px] p-5 flex flex-col items-center text-center gap-3">
        <div
          className="w-44 h-44 rounded-full p-3 flex items-center justify-center shadow-inner"
          style={{
            background: `conic-gradient(${meta.color} ${pct * 3.6}deg, rgba(255,255,255,0.28) 0deg)`,
          }}
        >
          <div className="w-full h-full rounded-full bg-white/85 dark:bg-[#1e1435]/90 flex flex-col items-center justify-center px-3">
            <span className="text-[11px] font-bold" style={{ color: meta.color }}>
              {meta.emoji} {pred.isBleedingNow ? 'Đang hành kinh' : meta.title}
            </span>
            <span className="text-3xl font-extrabold leading-tight">
              Ngày {pred.isBleedingNow ? pred.currentPeriodDay : pred.currentDay}
            </span>
            <span className="text-[11px] opacity-75">
              {pred.isLate
                ? `Chậm ${pred.lateDays} ngày (±${pred.variationDays}n)`
                : pred.isDueToday
                  ? 'Dự kiến hôm nay'
                  : `Còn ~${pred.daysUntilNext} ngày (±${pred.variationDays}n)`}
            </span>
          </div>
        </div>

        <p className="text-xs opacity-75">
          Dự kiến kỳ tới: <strong>{fmtShort(pred.nextPeriod)}</strong> • Rụng trứng: <strong>{fmtShort(pred.ovulationDay)}</strong>
        </p>

        {isFemale && (
          <div className="w-full space-y-2">
            <div className="flex gap-2">
              {pred.isBleedingNow ? (
                <button
                  onClick={async () => {
                    await api.cyclePeriodAction({ action: 'end_period', date: today });
                    setStatus('Đã xác nhận sạch kinh ✨');
                    onReload();
                  }}
                  className="flex-1 py-2.5 rounded-2xl bg-emerald-500 text-white text-xs font-bold shadow"
                >
                  ✨ Đã sạch kinh
                </button>
              ) : (
                <button
                  onClick={async () => {
                    await api.cyclePeriodAction({ action: 'start_period', date: today });
                    setStatus('Đã đánh dấu bắt đầu đến tháng 🩸');
                    onReload();
                  }}
                  className="flex-1 py-2.5 rounded-2xl bg-rose-500 text-white text-xs font-bold shadow"
                >
                  🩸 Bắt đầu đến tháng
                </button>
              )}
            </div>
            <button
              onClick={openPhasesEditor}
              className="w-full py-2.5 rounded-2xl bg-white/55 dark:bg-white/10 text-violet-700 dark:text-violet-200 text-xs font-bold border border-white/70 dark:border-white/15"
            >
              🗓️ Cập nhật các giai đoạn chu kỳ (mặc định nếu không sửa)
            </button>
          </div>
        )}
        {status && <p className="text-xs font-semibold text-violet-700 dark:text-violet-300">{status}</p>}
      </div>

      {/* Multi-Phase Roadmap */}
      <div className="hly-glass rounded-[24px] p-4 space-y-2">
        <div className="flex items-center justify-between">
          <h3 className="font-bold text-sm">Các giai đoạn chu kỳ</h3>
          {isFemale && (
            <button onClick={openPhasesEditor} className="text-xs font-bold text-violet-600 dark:text-violet-300">
              Chỉnh sửa
            </button>
          )}
        </div>
        {(
          [
            ['MENSTRUAL', '🩸 Kỳ hành kinh', `${fmtShort(pred.lastStart)} – ${pred.lastEnd ? fmtShort(pred.lastEnd) : 'Đang diễn ra'}`, Boolean(effProfile.phaseOverrides?.menstrualStage)],
            ['FOLLICULAR', '🌱 Nang trứng', `${fmtShort(pred.follicularStart)} – ${fmtShort(addDays(pred.fertileStart, -1))}`, Boolean(effProfile.phaseOverrides?.follicularStart)],
            ['FERTILE', '💚 Dễ thụ thai', `${fmtShort(pred.fertileStart)} – ${fmtShort(pred.fertileEnd)}`, Boolean(effProfile.phaseOverrides?.fertileStart || effProfile.phaseOverrides?.fertileEnd)],
            ['OVULATION', '💧 Rụng trứng', fmtShort(pred.ovulationDay), Boolean(effProfile.phaseOverrides?.ovulationDate)],
            ['LUTEAL', '🌙 Hoàng thể', `${fmtShort(pred.lutealStart)} – ${fmtShort(addDays(pred.pmsStart, -1))}`, Boolean(effProfile.phaseOverrides?.lutealStart)],
            ['PMS', '⚡ Tiền kinh (PMS)', `${fmtShort(pred.pmsStart)} – ${fmtShort(addDays(pred.nextPeriod, -1))}`, Boolean(effProfile.phaseOverrides?.pmsStart)],
          ] as Array<[CyclePhaseKey, string, string, boolean]>
        ).map(([key, label, range, custom]) => {
          const isCur = pred.phase === key;
          return (
            <button
              key={key}
              onClick={() => isFemale && openPhasesEditor()}
              className={`w-full flex items-center justify-between rounded-2xl px-3 py-2 text-left transition ${
                isCur ? 'bg-violet-500/18 ring-1 ring-violet-500/40' : 'bg-white/35 dark:bg-white/8'
              }`}
            >
              <div>
                <p className="text-xs font-bold">
                  {label} {isCur && <span className="ml-1 text-[9.5px] px-1.5 py-0.5 rounded-full bg-violet-600 text-white">Hiện tại</span>}
                </p>
                <p className="text-[11px] opacity-70">{range}</p>
              </div>
              <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${custom ? 'bg-violet-500/20 text-violet-700 dark:text-violet-200' : 'bg-white/40 dark:bg-white/10 opacity-70'}`}>
                {custom ? 'Tự chỉnh' : 'Mặc định'}
              </span>
            </button>
          );
        })}
      </div>

      {/* Female External Factors + SOS */}
      {isFemale && (
        <div className="hly-glass rounded-[24px] p-4 space-y-3">
          <h3 className="font-bold text-sm">🌿 Yếu tố ảnh hưởng chu kỳ</h3>
          <div className="flex flex-wrap gap-1.5">
            {EXTERNAL_FACTORS.map(([emoji, label]) => {
              const active = effProfile.cycleFactors.includes(label);
              return (
                <button
                  key={label}
                  onClick={async () => {
                    const next = active
                      ? effProfile.cycleFactors.filter((x) => x !== label)
                      : [...effProfile.cycleFactors, label];
                    await api.cyclePeriodAction({ action: 'update_factors', factors: next });
                    onReload();
                  }}
                  className={`px-2.5 py-1.5 rounded-xl text-[11px] font-semibold transition ${
                    active ? 'bg-violet-600 text-white' : 'bg-white/45 dark:bg-white/10'
                  }`}
                >
                  {emoji} {label}
                </button>
              );
            })}
          </div>
          <h3 className="font-bold text-sm pt-1">💌 Nhắn {pNick} chiều chuộng (1 chạm)</h3>
          <div className="flex flex-wrap gap-1.5">
            {[
              ['cramps', '😣 Đau bụng lắm', 'Bụng em đang âm ỉ đau lắm, anh dỗ em với nhé 🥺'],
              ['craving', '🧋 Thèm đồ ấm', 'Em đang thèm trà ấm hoặc đồ ngọt nhỏ 💕'],
              ['need_hug', '🤗 Cần ôm', 'Hôm nay em hơi mệt, chỉ cần anh ôm thôi ❤️'],
            ].map(([act, lbl, msg]) => (
              <button
                key={act}
                onClick={async () => {
                  await api.sendCycleCare(act, msg, `${user.nickname || 'Người yêu'} • ${lbl}`);
                  setStatus(`Đã gửi "${lbl}" tới ${pNick} ❤️`);
                }}
                className="px-3 py-1.5 rounded-2xl bg-rose-500/15 text-rose-700 dark:text-rose-200 text-xs font-bold"
              >
                {lbl}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Male-only Care Guide + AI Assistant */}
      {!isFemale && (
        <div className="hly-glass rounded-[24px] p-4 space-y-3">
          <div className="flex items-center gap-2 font-bold text-sm text-violet-700 dark:text-violet-300">
            <Sparkles className="w-4 h-4" /> Trợ lý AI Cẩm nang chăm sóc {pNick}
          </div>
          <div className="flex flex-wrap gap-1.5">
            {['Phân tích kỳ này', 'Nên ăn uống gì?', 'An ủi em thế nào?', 'Chuẩn bị gì sắp tới?'].map((q) => (
              <button
                key={q}
                onClick={() => askAi(q)}
                className="px-2.5 py-1 rounded-xl bg-violet-500/15 text-violet-700 dark:text-violet-200 text-[11px] font-bold"
              >
                {q}
              </button>
            ))}
          </div>
          {aiMsgs.length > 0 && (
            <div className="max-h-52 overflow-y-auto space-y-2 pr-1">
              {aiMsgs.map((m, i) => (
                <div key={i} className={`flex ${m.me ? 'justify-end' : 'justify-start'}`}>
                  <div
                    className={`max-w-[85%] whitespace-pre-wrap rounded-2xl px-3 py-2 text-xs leading-relaxed ${
                      m.me ? 'bg-violet-600 text-white' : 'bg-white/65 dark:bg-white/10'
                    }`}
                  >
                    {m.text}
                  </div>
                </div>
              ))}
            </div>
          )}
          <div className="flex gap-2">
            <input
              value={aiInput}
              onChange={(e) => setAiInput(e.target.value)}
              placeholder="Hỏi AI cách chăm sóc..."
              className="flex-1 rounded-2xl px-3 py-2 text-xs bg-white/65 dark:bg-white/10 outline-none"
            />
            <button
              onClick={() => askAi(aiInput)}
              disabled={aiBusy}
              className="p-2.5 rounded-full bg-violet-600 text-white"
            >
              <Send className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* Calendar */}
      <div className="hly-glass rounded-[24px] p-4 space-y-2">
        <div className="flex items-center justify-between">
          <button onClick={() => setMonthOffset((m) => m - 1)} className="p-1.5 rounded-full bg-white/45 dark:bg-white/10">
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-bold text-sm">
            Tháng {activeMonth.month}, {activeMonth.year}
          </span>
          <button onClick={() => setMonthOffset((m) => m + 1)} className="p-1.5 rounded-full bg-white/45 dark:bg-white/10">
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
        <div className="grid grid-cols-7 text-center text-[10.5px] font-bold opacity-60">
          {['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'].map((w) => (
            <span key={w}>{w}</span>
          ))}
        </div>
        <div className="grid grid-cols-7 gap-1 text-center text-xs">
          {calendarCells.map((c, idx) =>
            !c ? (
              <div key={idx} className="aspect-square" />
            ) : (
              <div
                key={c.iso}
                className={`aspect-square rounded-full flex items-center justify-center font-semibold ${
                  c.kind === 'ACTUAL'
                    ? 'bg-rose-500 text-white'
                    : c.kind === 'PREDICTED'
                      ? 'bg-rose-500/15 border border-rose-500/60'
                      : c.kind === 'OVULATION'
                        ? 'bg-cyan-500 text-white'
                        : c.kind === 'FERTILE'
                          ? 'bg-emerald-500/25'
                          : c.kind === 'PMS'
                            ? 'bg-amber-500/25'
                            : ''
                } ${c.iso === today ? 'ring-2 ring-violet-600' : ''}`}
              >
                {c.day}
              </div>
            ),
          )}
        </div>
      </div>

      {/* Multi-Phase Modal */}
      {showPhasesModal && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="hly-glass rounded-[28px] p-5 w-full max-w-[420px] max-h-[85vh] overflow-y-auto space-y-3">
            <h3 className="font-extrabold text-base">🗓️ Cập nhật các giai đoạn chu kỳ</h3>
            <p className="text-[11px] opacity-70">Để trống = giữ nguyên mặc định tự động.</p>

            <label className="block text-xs font-bold">
              Giai đoạn hiện tại hôm nay
              <select
                value={editCurrentPhase}
                onChange={(e) => setEditCurrentPhase(e.target.value)}
                className="mt-1 w-full rounded-xl px-3 py-2 text-xs bg-white/75 dark:bg-white/15 outline-none"
              >
                <option value="">Mặc định (tự động)</option>
                {(Object.keys(PHASE_META) as CyclePhaseKey[]).map((k) => (
                  <option key={k} value={k}>
                    {PHASE_META[k].emoji} {PHASE_META[k].title}
                  </option>
                ))}
              </select>
            </label>

            <div className="rounded-2xl bg-white/40 dark:bg-white/10 p-3 space-y-2 text-xs">
              <div className="flex items-center justify-between font-bold">
                <span>🩸 Kỳ hành kinh</span>
                <label className="flex items-center gap-1.5 font-normal">
                  <input type="checkbox" checked={editBleeding} onChange={(e) => setEditBleeding(e.target.checked)} />
                  Đang diễn ra
                </label>
              </div>
              <div className="grid grid-cols-2 gap-2">
                <input type="date" value={editPeriodStart} onChange={(e) => setEditPeriodStart(e.target.value)} className="rounded-xl px-2 py-1.5 bg-white/70 dark:bg-white/10" />
                {!editBleeding && (
                  <input type="date" value={editPeriodEnd} onChange={(e) => setEditPeriodEnd(e.target.value)} className="rounded-xl px-2 py-1.5 bg-white/70 dark:bg-white/10" />
                )}
              </div>
              <select value={editMenstrualStage} onChange={(e) => setEditMenstrualStage(e.target.value)} className="w-full rounded-xl px-2 py-1.5 bg-white/70 dark:bg-white/10">
                <option value="">Diễn biến: Mặc định</option>
                {MENSTRUAL_STAGES.map((s) => (
                  <option key={s.key} value={s.key}>{s.label}</option>
                ))}
              </select>
            </div>

            {[
              ['🌱 Nang trứng (bắt đầu)', editFollicular, setEditFollicular, pred.autoFoll],
              ['💚 Dễ thụ thai (bắt đầu)', editFertileStart, setEditFertileStart, pred.autoFertStart],
              ['💚 Dễ thụ thai (kết thúc)', editFertileEnd, setEditFertileEnd, pred.autoFertEnd],
              ['💧 Rụng trứng', editOvulation, setEditOvulation, pred.autoOv],
              ['🌙 Hoàng thể (bắt đầu)', editLuteal, setEditLuteal, pred.autoLut],
              ['⚡ Tiền kinh PMS (bắt đầu)', editPms, setEditPms, pred.autoPms],
              ['📅 Dự kiến kỳ tới', editUpcoming, setEditUpcoming, pred.autoNext],
            ].map(([lbl, val, setter, defVal]) => (
              <div key={lbl as string} className="flex items-center justify-between gap-2 text-xs">
                <span className="font-semibold flex-1">{lbl as string}</span>
                <input
                  type="date"
                  value={val as string}
                  onChange={(e) => (setter as (v: string) => void)(e.target.value)}
                  className="rounded-xl px-2 py-1.5 bg-white/70 dark:bg-white/10"
                  title={`Mặc định: ${defVal as string}`}
                />
                {Boolean(val) && (
                  <button
                    onClick={() => (setter as (v: string) => void)('')}
                    className="text-[10px] font-bold text-rose-500"
                  >
                    Xóa
                  </button>
                )}
              </div>
            ))}

            <select value={editOvSignal} onChange={(e) => setEditOvSignal(e.target.value)} className="w-full rounded-xl px-3 py-2 text-xs bg-white/70 dark:bg-white/10">
              <option value="">Dấu hiệu rụng trứng: Không chọn</option>
              {OVULATION_SIGNALS.map((s) => (
                <option key={s.key} value={s.key}>{s.label}</option>
              ))}
            </select>

            <div className="flex gap-2 pt-1">
              <button
                onClick={async () => {
                  await api.cyclePeriodAction({ action: 'reset_phases', resetUpcoming: true });
                  setShowPhasesModal(false);
                  onReload();
                }}
                className="px-3 py-2 rounded-xl bg-rose-500/15 text-rose-600 text-xs font-bold"
              >
                Đặt lại
              </button>
              <button onClick={() => setShowPhasesModal(false)} className="flex-1 py-2 rounded-xl bg-white/50 dark:bg-white/10 text-xs font-bold">
                Hủy
              </button>
              <button onClick={savePhases} className="flex-1 py-2 rounded-xl bg-violet-600 text-white text-xs font-bold">
                Lưu
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
