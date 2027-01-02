import type { CycleLog, CyclePeriod, CycleProfile } from './types';

export type CyclePhaseKey = 'MENSTRUAL' | 'FOLLICULAR' | 'FERTILE' | 'OVULATION' | 'LUTEAL' | 'PMS';

export const PHASE_META: Record<CyclePhaseKey, { title: string; color: string; emoji: string }> = {
  MENSTRUAL: { title: 'Ngày đèn đỏ', color: '#F43F5E', emoji: '🩸' },
  FOLLICULAR: { title: 'Giai đoạn nang trứng', color: '#8B5CF6', emoji: '🌱' },
  FERTILE: { title: 'Cửa sổ dễ thụ thai', color: '#10B981', emoji: '💚' },
  OVULATION: { title: 'Ngày rụng trứng', color: '#06B6D4', emoji: '💧' },
  LUTEAL: { title: 'Giai đoạn hoàng thể', color: '#A78BFA', emoji: '🌙' },
  PMS: { title: 'Tiền kinh nguyệt (PMS)', color: '#F59E0B', emoji: '⚡' },
};

export const EXTERNAL_FACTORS = [
  ['😰', 'Stress / Áp lực'],
  ['🌙', 'Thức khuya / Thiếu ngủ'],
  ['💊', 'Ốm / Dùng thuốc'],
  ['✈️', 'Đi xa / Đổi sinh hoạt'],
  ['🥗', 'Ăn kiêng / Đổi cân nặng'],
  ['🏃‍♀️', 'Tập luyện nặng'],
  ['🧊', 'Đồ lạnh / Caffeine'],
] as const;

export const MENSTRUAL_STAGES = [
  { key: 'spotting', label: '🩸 Máu báo', flow: 1 },
  { key: 'starting', label: '💧 Bắt đầu ra kinh', flow: 2 },
  { key: 'heavy', label: '🔴 Ngày ra nhiều', flow: 4 },
  { key: 'tapering', label: '🌸 Giảm dần', flow: 2 },
  { key: 'ending', label: '✨ Sắp sạch', flow: 1 },
];

export const OVULATION_SIGNALS = [
  { key: 'opk_pos', label: 'Que thử (+)' },
  { key: 'mucus', label: 'Dịch nhầy' },
  { key: 'pain', label: 'Đau nhẹ 1 bên' },
  { key: 'bbt', label: 'Tăng thân nhiệt' },
];

export function todayVnIso(): string {
  return new Date(Date.now() + 7 * 3600 * 1000).toISOString().slice(0, 10);
}

export function daysDiff(fromIso: string, toIso: string): number {
  const a = Date.parse(fromIso.slice(0, 10) + 'T00:00:00Z');
  const b = Date.parse(toIso.slice(0, 10) + 'T00:00:00Z');
  if (Number.isNaN(a) || Number.isNaN(b)) return 0;
  return Math.round((b - a) / 86400000);
}

export function addDays(baseIso: string, delta: number): string {
  const ms = Date.parse(baseIso.slice(0, 10) + 'T00:00:00Z');
  if (Number.isNaN(ms)) return todayVnIso();
  return new Date(ms + delta * 86400000).toISOString().slice(0, 10);
}

export function fmtShort(iso: string): string {
  if (!iso || iso.length < 10) return '';
  return `${iso.slice(8, 10)}/${iso.slice(5, 7)}`;
}

export function predictCycle(profile: CycleProfile, today = todayVnIso()) {
  const lastStart = profile.lastPeriodStart.slice(0, 10) || addDays(today, -12);
  const lastEnd = profile.lastPeriodEnd?.slice(0, 10) || '';
  const cycleLen = Math.min(48, Math.max(20, profile.cycleLength || 28));
  const periodLen = Math.min(10, Math.max(2, profile.periodLength || 5));
  const lutealLen = Math.min(18, Math.max(10, profile.lutealLength || 14));
  const variationDays = profile.irregularMode ? Math.min(10, Math.max(1, profile.cycleVariationDays || 3)) : 1;
  const ov = profile.phaseOverrides;

  const daysSinceStart = daysDiff(lastStart, today);
  const currentDay = Math.max(1, daysSinceStart + 1);
  const isBleedingNow = profile.periodIsActive
    ? daysSinceStart >= 0 && daysSinceStart <= 14
    : lastEnd
      ? false
      : daysSinceStart >= 0 && daysSinceStart < periodLen;

  const autoNext = addDays(lastStart, cycleLen);
  const nextPeriod =
    profile.expectedNextOverride && daysDiff(lastStart, profile.expectedNextOverride) >= 12
      ? profile.expectedNextOverride.slice(0, 10)
      : autoNext;

  const autoOv = addDays(nextPeriod, -lutealLen);
  const ovulationDay = ov?.ovulationDate || autoOv;
  const autoFertStart = addDays(ovulationDay, -5);
  const autoFertEnd = addDays(ovulationDay, 1);
  const fertileStart = ov?.fertileStart || autoFertStart;
  const fertileEnd = ov?.fertileEnd || autoFertEnd;
  const autoPms = addDays(nextPeriod, -5);
  const pmsStart = ov?.pmsStart || autoPms;
  const autoFoll = addDays(lastEnd || addDays(lastStart, periodLen - 1), 1);
  const follicularStart = ov?.follicularStart || autoFoll;
  const autoLut = addDays(fertileEnd > ovulationDay ? fertileEnd : ovulationDay, 1);
  const lutealStart = ov?.lutealStart || autoLut;

  const rawUntil = daysDiff(today, nextPeriod);
  const isDueToday = !isBleedingNow && rawUntil === 0;
  const isLate = !isBleedingNow && rawUntil < 0;
  const lateDays = isLate ? -rawUntil : 0;
  const daysUntilNext = Math.max(0, rawUntil);

  const manualPhase = (ov?.currentPhase || '').toUpperCase() as CyclePhaseKey | '';
  let phase: CyclePhaseKey = 'LUTEAL';
  if (manualPhase && PHASE_META[manualPhase]) {
    phase = manualPhase;
  } else if (isBleedingNow) {
    phase = 'MENSTRUAL';
  } else if (isDueToday || isLate) {
    phase = 'PMS';
  } else if (today === ovulationDay) {
    phase = 'OVULATION';
  } else if (daysDiff(fertileStart, today) >= 0 && daysDiff(today, fertileEnd) >= 0) {
    phase = 'FERTILE';
  } else if (daysDiff(pmsStart, today) >= 0 && daysDiff(today, nextPeriod) < 0) {
    phase = 'PMS';
  } else if (daysDiff(today, fertileStart) > 0) {
    phase = 'FOLLICULAR';
  }

  return {
    currentDay,
    currentPeriodDay: isBleedingNow ? currentDay : 0,
    isBleedingNow,
    isDueToday,
    isLate,
    lateDays,
    daysUntilNext,
    variationDays,
    cycleLen,
    periodLen,
    lastStart,
    lastEnd,
    autoNext,
    nextPeriod,
    autoFoll,
    follicularStart,
    autoOv,
    ovulationDay,
    autoFertStart,
    fertileStart,
    autoFertEnd,
    fertileEnd,
    autoLut,
    lutealStart,
    autoPms,
    pmsStart,
    phase,
    hasManualPhase: Boolean(manualPhase && PHASE_META[manualPhase]),
  };
}

export function classifyDay(
  iso: string,
  profile: CycleProfile,
  periods: CyclePeriod[],
  logs: CycleLog[],
  today = todayVnIso(),
): 'ACTUAL' | 'PREDICTED' | 'OVULATION' | 'FERTILE' | 'PMS' | 'NORMAL' {
  const dayLog = logs.find((l) => l.logDate === iso);
  if (dayLog && dayLog.flowLevel >= 2) return 'ACTUAL';
  for (const ep of periods) {
    if (ep.endDate) {
      if (iso >= ep.startDate && iso <= ep.endDate) return 'ACTUAL';
    } else if (ep.startDate === profile.lastPeriodStart && profile.periodIsActive) {
      const diff = daysDiff(ep.startDate, iso);
      if (iso <= today && diff >= 0 && diff <= 14) return 'ACTUAL';
      if (iso > today && diff >= 0 && diff < (profile.periodLength || 5)) return 'PREDICTED';
    }
  }
  const p = predictCycle(profile, today);
  if (iso === p.ovulationDay) return 'OVULATION';
  if (iso >= p.fertileStart && iso <= p.fertileEnd) return 'FERTILE';
  if (profile.phaseOverrides?.pmsStart && iso >= p.pmsStart && iso < p.nextPeriod) return 'PMS';
  if (iso >= p.nextPeriod) {
    const off = daysDiff(p.nextPeriod, iso);
    const inCyc = off % p.cycleLen;
    if (inCyc < p.periodLen) return 'PREDICTED';
  }
  return 'NORMAL';
}
