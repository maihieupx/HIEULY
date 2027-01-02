export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  nickname: string;
  gender: string;
  avatarUrl: string;
  coupleId: string | null;
  createdAt: number;
}

export interface CoupleInfo {
  id: string;
  inviteCode: string;
  user1Id: string;
  user2Id: string | null;
  isLocked: boolean;
  loveStartDate: string;
  nicknameForUser1: string;
  nicknameForUser2: string;
  chatTheme: string;
  vanishMode: boolean;
  createdAt: number;
  user1: UserProfile | null;
  user2: UserProfile | null;
}

export interface MoodEntry {
  id: string;
  coupleId: string;
  userId: string;
  moodType: string;
  slot: string;
  note: string;
  entryDate: string;
  monthKey: string;
  posX: number;
  rotation: number;
  createdAt: number;
}

export interface MoodMeta {
  key: string;
  label: string;
  color: string;
  emoji: string;
}

export const MOOD_LIST: MoodMeta[] = [
  { key: 'kiss', label: 'Kiss', color: '#F9D5D8', emoji: '😘' },
  { key: 'great', label: 'Tuyệt vời', color: '#FBD3EE', emoji: '✨' },
  { key: 'normal', label: 'Bình thường', color: '#F5E2B8', emoji: '🙂' },
  { key: 'tired', label: 'Mệt mỏi', color: '#91D4FA', emoji: '😔' },
  { key: 'angry', label: 'Giận dữ', color: '#F08D9A', emoji: '😠' },
  { key: 'happy', label: 'Vui vẻ', color: '#FFE699', emoji: '😊' },
  { key: 'loving', label: 'Yêu thương', color: '#FFC9DE', emoji: '😍' },
  { key: 'excited', label: 'Háo hức', color: '#DEC9FF', emoji: '🤩' },
  { key: 'shy', label: 'Ngại ngùng', color: '#FFD6BA', emoji: '☺️' },
  { key: 'chill', label: 'Thư giãn', color: '#B8F2D0', emoji: '😌' },
  { key: 'missing', label: 'Nhớ nhung', color: '#C9D6FF', emoji: '🥺' },
  { key: 'sad', label: 'Buồn bã', color: '#AECBFA', emoji: '😢' },
  { key: 'worried', label: 'Lo lắng', color: '#B6E6E9', emoji: '😰' },
  { key: 'sleepy', label: 'Buồn ngủ', color: '#C3E2FF', emoji: '😴' },
  { key: 'hungry', label: 'Đói bụng', color: '#FFE0B2', emoji: '😋' },
  { key: 'sulky', label: 'Dỗi hờn', color: '#F7B7D2', emoji: '😣' },
];

export const MOOD_MAP = Object.fromEntries(MOOD_LIST.map((m) => [m.key, m])) as Record<string, MoodMeta>;

export interface CyclePhaseOverrides {
  follicularStart: string;
  fertileStart: string;
  fertileEnd: string;
  ovulationDate: string;
  lutealStart: string;
  pmsStart: string;
  currentPhase: string;
  currentPhaseSetDate: string;
  menstrualStage: string;
  ovulationSignal: string;
  note: string;
}

export interface CycleProfile {
  coupleId: string;
  trackerUserId: string;
  lastPeriodStart: string;
  lastPeriodEnd: string;
  periodIsActive: boolean;
  expectedNextOverride: string;
  cycleLength: number;
  periodLength: number;
  lutealLength: number;
  partnerReminders: boolean;
  shareSymptoms: boolean;
  irregularMode: boolean;
  cycleVariationDays: number;
  cycleFactors: string[];
  phaseOverrides?: CyclePhaseOverrides;
  updatedAt: number;
}

export interface CyclePeriod {
  id: string;
  coupleId: string;
  startDate: string;
  endDate: string;
  cycleLengthDays: number;
  periodLengthDays: number;
  factors: string[];
  note: string;
  createdAt: number;
}

export interface CycleLog {
  id: string;
  coupleId: string;
  logDate: string;
  flowLevel: number;
  painLevel: number;
  symptoms: string[];
  moodTags: string[];
  factors: string[];
  waterCups: number;
  padChanges: number;
  note: string;
  createdAt: number;
}

export interface CycleResponse {
  profile: CycleProfile | null;
  logs: CycleLog[];
  periods: CyclePeriod[];
}

export interface ScreenNote {
  id: string;
  coupleId: string;
  authorId: string;
  imageKey: string;
  caption: string;
  bgStyle: string;
  createdAt: number;
}

export interface WishlistItem {
  id: string;
  coupleId: string;
  ownerId: string;
  tabType: string;
  title: string;
  priceText: string;
  productUrl: string;
  imageUrl: string;
  note: string;
  isFulfilled: boolean;
  createdAt: number;
}

export interface CouplePet {
  coupleId: string;
  petName: string;
  xp: number;
  level: number;
  age: number;
  ageStage: string;
  happiness: number;
  hunger: number;
  hygiene: number;
  energy: number;
  coins: number;
  isSleeping: boolean;
  streakDays: number;
}

export interface PetLog {
  id: string;
  userName: string;
  action: string;
  detail: string;
  createdAt: number;
}

export interface DailyQuestionResponse {
  today: {
    date: string;
    questionText: string;
    myAnswer: string;
    partnerAnswer: string;
    partnerAnswered: boolean;
    bothAnswered: boolean;
  };
  streak: number;
  history: Array<{
    id: string;
    questionDate: string;
    questionText: string;
    myAnswer: string;
    partnerAnswer: string;
  }>;
}

export interface MemoryItem {
  id: string;
  title: string;
  memoryDate: string;
  imageKey: string;
  note: string;
  createdAt: number;
}

export interface CoupleEvent {
  id: string;
  title: string;
  eventDate: string;
  eventType: string;
  note: string;
}

export interface NoticeItem {
  id: string;
  title: string;
  body: string;
  route: RouteKey;
  time: number;
}

export type RouteKey =
  | 'home'
  | 'mood'
  | 'extras'
  | 'pet'
  | 'cycle'
  | 'screen_note'
  | 'wishlist'
  | 'daily_question'
  | 'memories'
  | 'events'
  | 'wheel'
  | 'settings';

export interface AppearancePrefs {
  dark: boolean;
  glassOpacity: number;
  glassBlur: number;
  themeAccent: string;
}

export function myNickname(couple: CoupleInfo, userId: string): string {
  return couple.user1Id === userId
    ? couple.nicknameForUser1 || couple.user1?.nickname || couple.user1?.fullName || 'Mình'
    : couple.nicknameForUser2 || couple.user2?.nickname || couple.user2?.fullName || 'Mình';
}

export function partnerNickname(couple: CoupleInfo, userId: string): string {
  return couple.user1Id === userId
    ? couple.nicknameForUser2 || couple.user2?.nickname || couple.user2?.fullName || 'Người yêu'
    : couple.nicknameForUser1 || couple.user1?.nickname || couple.user1?.fullName || 'Người yêu';
}

export function partnerUser(couple: CoupleInfo, userId: string): UserProfile | null {
  return couple.user1Id === userId ? couple.user2 : couple.user1;
}
