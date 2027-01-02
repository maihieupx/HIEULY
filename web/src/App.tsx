import { useCallback, useEffect, useState } from 'react';
import { CalendarDays, Home, PawPrint, Smile, Sparkles } from 'lucide-react';
import { api, connectRealtime, getToken, setToken } from './lib/api';
import { todayVnIso } from './lib/cycle';
import type {
  AppearancePrefs,
  CoupleInfo,
  CouplePet,
  CycleLog,
  CyclePeriod,
  CycleProfile,
  MoodEntry,
  NoticeItem,
  PetLog,
  RouteKey,
  ScreenNote,
  UserProfile,
} from './lib/types';
import { AuthPage } from './pages/AuthPage';
import { CyclePage } from './pages/CyclePage';
import { HomePage } from './pages/HomePage';
import { DailyQuestionPage, HubPage, SimpleListPage, WheelPage, WishlistPage } from './pages/HubPage';
import { MoodJarPage } from './pages/MoodJarPage';
import { NotePage } from './pages/NotePage';
import { PairingPage } from './pages/PairingPage';
import { PetPage } from './pages/PetPage';
import { SettingsPage } from './pages/SettingsPage';

const PREFS_KEY = 'hieuly_web_appearance';

const DOCK_TABS: Array<{ route: RouteKey; label: string; icon: typeof Home }> = [
  { route: 'home', label: 'Trang chủ', icon: Home },
  { route: 'mood', label: 'Tâm trạng', icon: Smile },
  { route: 'extras', label: 'Tiện ích', icon: Sparkles },
  { route: 'pet', label: 'Thú cưng', icon: PawPrint },
  { route: 'cycle', label: 'Chu kỳ', icon: CalendarDays },
];

export default function App() {
  const [booting, setBooting] = useState(true);
  const [user, setUser] = useState<UserProfile | null>(null);
  const [couple, setCouple] = useState<CoupleInfo | null>(null);
  const [route, setRoute] = useState<RouteKey>('home');
  const [wsConnected, setWsConnected] = useState(false);

  const [moods, setMoods] = useState<MoodEntry[]>([]);
  const [notes, setNotes] = useState<ScreenNote[]>([]);
  const [cycleProfile, setCycleProfile] = useState<CycleProfile | null>(null);
  const [cyclePeriods, setCyclePeriods] = useState<CyclePeriod[]>([]);
  const [cycleLogs, setCycleLogs] = useState<CycleLog[]>([]);
  const [pet, setPet] = useState<CouplePet | null>(null);
  const [petLogs, setPetLogs] = useState<PetLog[]>([]);
  const [notices, setNotices] = useState<NoticeItem[]>([]);

  const [prefs, setPrefs] = useState<AppearancePrefs>(() => {
    try {
      const saved = JSON.parse(localStorage.getItem(PREFS_KEY) || '{}');
      return {
        dark: Boolean(saved.dark),
        glassOpacity: typeof saved.glassOpacity === 'number' ? saved.glassOpacity : 0.42,
        glassBlur: typeof saved.glassBlur === 'number' ? saved.glassBlur : 18,
        themeAccent: '#7c3aed',
      };
    } catch {
      return { dark: false, glassOpacity: 0.42, glassBlur: 18, themeAccent: '#7c3aed' };
    }
  });

  useEffect(() => {
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
    document.documentElement.style.setProperty('--hly-glass-opacity', String(prefs.glassOpacity));
    document.documentElement.style.setProperty('--hly-glass-blur', `${prefs.glassBlur}px`);
    document.documentElement.classList.toggle('dark', prefs.dark);
  }, [prefs]);

  const loadMe = useCallback(async () => {
    if (!getToken()) {
      setBooting(false);
      return;
    }
    try {
      const r = await api.getMe();
      setUser(r.user);
      setCouple(r.couple);
    } catch {
      setToken('');
      setUser(null);
      setCouple(null);
    } finally {
      setBooting(false);
    }
  }, []);

  const loadMoods = useCallback(async () => {
    const monthKey = todayVnIso().slice(0, 7);
    const r = await api.getMoods(monthKey).catch(() => null);
    if (r) setMoods(r.items);
  }, []);

  const loadNotes = useCallback(async () => {
    const r = await api.getScreenNotes().catch(() => null);
    if (r) setNotes(r.items);
  }, []);

  const loadCycle = useCallback(async () => {
    const r = await api.getCycle().catch(() => null);
    if (r) {
      setCycleProfile(r.profile);
      setCyclePeriods(r.periods);
      setCycleLogs(r.logs);
    }
  }, []);

  const loadPet = useCallback(async () => {
    const r = await api.getPet().catch(() => null);
    if (r) {
      setPet(r.pet);
      setPetLogs(r.logs);
    }
  }, []);

  useEffect(() => {
    loadMe();
  }, [loadMe]);

  useEffect(() => {
    if (!user || !couple) return;
    loadMoods();
    loadNotes();
    loadCycle();
    loadPet();

    const disconnect = connectRealtime(
      getToken(),
      (env) => {
        const fromPartner = env.senderId && env.senderId !== user.id;
        if (env.type === 'mood_dropped') {
          loadMoods();
          if (fromPartner) addNotice('Hũ tâm trạng mới', 'Người yêu vừa thả cảm xúc mới ✨', 'mood');
        } else if (env.type === 'screen_note_updated' || env.type === 'screen_note_deleted') {
          loadNotes();
          if (fromPartner && env.type === 'screen_note_updated') {
            addNotice('Note mới ❤️', 'Người yêu vừa gửi nét vẽ mới', 'screen_note');
          }
        } else if (env.type === 'cycle_updated' || env.type === 'cycle_care') {
          loadCycle();
          if (fromPartner) addNotice('Cập nhật chu kỳ 🌸', 'Chạm để xem chi tiết mới nhất', 'cycle');
        } else if (env.type === 'pet_updated') {
          loadPet();
        } else if (env.type === 'couple_updated') {
          loadMe();
        }
      },
      setWsConnected,
    );
    return disconnect;
  }, [user, couple, loadMoods, loadNotes, loadCycle, loadPet, loadMe]);

  function addNotice(title: string, body: string, targetRoute: RouteKey) {
    setNotices((prev) => [{ id: `${Date.now()}-${Math.random()}`, title, body, route: targetRoute, time: Date.now() }, ...prev].slice(0, 10));
  }

  function signOut() {
    setToken('');
    setUser(null);
    setCouple(null);
    setRoute('home');
  }

  const bgClass = prefs.dark
    ? 'hly-aurora-dark text-violet-50'
    : 'hly-aurora-bg text-violet-950';

  if (booting) {
    return (
      <div className={`min-h-screen flex items-center justify-center ${bgClass}`}>
        <div className="hly-glass rounded-3xl px-6 py-4 text-sm font-bold">Đang mở HIEULY...</div>
      </div>
    );
  }

  if (!user) {
    return (
      <div className={`min-h-screen ${bgClass}`}>
        <AuthPage
          onAuth={(u, c) => {
            setUser(u);
            setCouple(c);
          }}
        />
      </div>
    );
  }

  if (!couple) {
    return (
      <div className={`min-h-screen ${bgClass}`}>
        <PairingPage
          user={user}
          onPaired={(c) => setCouple(c)}
          onSignOut={signOut}
        />
      </div>
    );
  }

  const latestPartnerNote = notes.find((n) => n.authorId !== user.id) || null;
  const activeDockIndex = DOCK_TABS.findIndex((t) => t.route === route);
  const resolvedDock = activeDockIndex >= 0 ? activeDockIndex : ['wishlist', 'daily_question', 'memories', 'events', 'wheel'].includes(route) ? 2 : 0;

  return (
    <div className={`min-h-screen ${bgClass}`}>
      <main className="mx-auto w-full max-w-[460px] px-4 pt-3 pb-28">
        {route === 'home' && (
          <HomePage
            user={user}
            couple={couple}
            wsConnected={wsConnected}
            cycleProfile={cycleProfile}
            latestPartnerNote={latestPartnerNote}
            notices={notices}
            onClearNotices={() => setNotices([])}
            onDismissNotice={(id) => setNotices((prev) => prev.filter((x) => x.id !== id))}
            onNavigate={setRoute}
          />
        )}
        {route === 'mood' && <MoodJarPage user={user} couple={couple} moods={moods} onReload={loadMoods} />}
        {route === 'extras' && <HubPage onNavigate={setRoute} />}
        {route === 'pet' && <PetPage pet={pet} logs={petLogs} onReload={loadPet} />}
        {route === 'cycle' && (
          <CyclePage user={user} couple={couple} profile={cycleProfile} periods={cyclePeriods} logs={cycleLogs} onReload={loadCycle} />
        )}
        {route === 'screen_note' && (
          <NotePage user={user} couple={couple} notes={notes} onReload={loadNotes} onBack={() => setRoute('home')} />
        )}
        {route === 'wishlist' && <WishlistPage onBack={() => setRoute('extras')} />}
        {route === 'daily_question' && <DailyQuestionPage onBack={() => setRoute('extras')} />}
        {route === 'memories' && <SimpleListPage mode="memories" onBack={() => setRoute('extras')} />}
        {route === 'events' && <SimpleListPage mode="events" onBack={() => setRoute('extras')} />}
        {route === 'wheel' && <WheelPage onBack={() => setRoute('extras')} />}
        {route === 'settings' && (
          <SettingsPage
            user={user}
            couple={couple}
            prefs={prefs}
            onChangePrefs={setPrefs}
            onProfileSaved={loadMe}
            onSignOut={signOut}
            onBack={() => setRoute('home')}
          />
        )}
      </main>

      {/* Floating Liquid Glass Bottom Dock — Exact v1.9.9 order */}
      <nav className="fixed bottom-3 inset-x-0 z-40 px-4 pointer-events-none">
        <div className="mx-auto w-full max-w-[428px] hly-glass-dock rounded-[30px] p-1.5 grid grid-cols-5 gap-1 pointer-events-auto">
          {DOCK_TABS.map((t, idx) => {
            const Icon = t.icon;
            const active = resolvedDock === idx;
            return (
              <button
                key={t.route}
                onClick={() => setRoute(t.route)}
                className={`rounded-[22px] py-2 flex flex-col items-center justify-center gap-0.5 transition ${
                  active
                    ? 'bg-violet-600/90 text-white shadow-md scale-[1.02]'
                    : 'opacity-70 hover:opacity-100'
                }`}
              >
                <Icon className="w-[18px] h-[18px]" />
                <span className="text-[10px] font-bold leading-none">{t.label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
