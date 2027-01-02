import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CalendarHeart,
  Dices,
  Gift,
  HeartPulse,
  MailCheck,
  Plus,
  Trash2,
} from 'lucide-react';
import { api } from '../lib/api';
import type { CoupleEvent, DailyQuestionResponse, MemoryItem, RouteKey, WishlistItem } from '../lib/types';

export function HubPage({ onNavigate }: { onNavigate: (r: RouteKey) => void }) {
  const tiles: Array<{ route: RouteKey; title: string; sub: string; icon: typeof Gift; color: string }> = [
    { route: 'wishlist', title: 'Wishlist', sub: 'Món đồ mong muốn của hai bạn', icon: Gift, color: '#F43F5E' },
    { route: 'daily_question', title: 'Câu hỏi mỗi ngày', sub: 'Cùng trả lời để mở khóa', icon: MailCheck, color: '#DB2777' },
    { route: 'memories', title: 'Album kỷ niệm', sub: 'Dòng thời gian của 2 đứa', icon: CalendarHeart, color: '#8B5CF6' },
    { route: 'events', title: 'Lịch hẹn & Đếm ngược', sub: 'Kỷ niệm, sinh nhật, chuyến đi', icon: CalendarHeart, color: '#06B6D4' },
    { route: 'wheel', title: 'Vòng quay quyết định', sub: 'Ăn gì, đi đâu, thử thách', icon: Dices, color: '#10B981' },
    { route: 'screen_note', title: 'Note vẽ tay', sub: 'Gửi nét vẽ lên màn hình', icon: HeartPulse, color: '#2563EB' },
  ];

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3">
        <h2 className="font-extrabold text-lg">Tiện ích cặp đôi</h2>
      </div>
      <div className="grid grid-cols-2 gap-3">
        {tiles.map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.title}
              onClick={() => onNavigate(t.route)}
              className="hly-glass rounded-[24px] p-4 text-left flex flex-col justify-between gap-3 hover:scale-[1.02] active:scale-[0.98] transition"
            >
              <div
                className="w-11 h-11 rounded-2xl flex items-center justify-center"
                style={{ backgroundColor: `${t.color}28`, color: t.color }}
              >
                <Icon className="w-6 h-6" />
              </div>
              <div>
                <p className="font-bold text-sm leading-tight">{t.title}</p>
                <p className="text-[11px] opacity-70 mt-1 line-clamp-2">{t.sub}</p>
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}

export function WishlistPage({ onBack }: { onBack: () => void }) {
  const [items, setItems] = useState<WishlistItem[]>([]);
  const [title, setTitle] = useState('');
  const [price, setPrice] = useState('');

  const load = () => api.getWishlist().then((r) => setItems(r.items)).catch(() => {});
  useEffect(() => {
    load();
  }, []);

  return (
    <div className="space-y-3.5">
      <HeaderBack title="Wishlist" onBack={onBack} />
      <div className="hly-glass rounded-[24px] p-4 space-y-2.5">
        <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Tên món đồ muốn có..." className="w-full rounded-xl px-3 py-2 text-sm bg-white/65 dark:bg-white/10 outline-none" />
        <div className="flex gap-2">
          <input value={price} onChange={(e) => setPrice(e.target.value)} placeholder="Giá dự kiến" className="flex-1 rounded-xl px-3 py-2 text-sm bg-white/65 dark:bg-white/10 outline-none" />
          <button
            onClick={async () => {
              if (!title.trim()) return;
              await api.addWishlist({ tabType: 'like', title: title.trim(), priceText: price.trim() });
              setTitle('');
              setPrice('');
              load();
            }}
            className="px-4 py-2 rounded-xl bg-rose-500 text-white text-sm font-bold flex items-center gap-1"
          >
            <Plus className="w-4 h-4" /> Thêm
          </button>
        </div>
      </div>
      <div className="space-y-2">
        {items.map((it) => (
          <div key={it.id} className="hly-glass rounded-2xl p-3 flex items-center gap-3">
            <input
              type="checkbox"
              checked={it.isFulfilled}
              onChange={async () => {
                await api.toggleWishlist(it.id, !it.isFulfilled);
                load();
              }}
            />
            <div className="flex-1 min-w-0">
              <p className={`text-sm font-bold truncate ${it.isFulfilled ? 'line-through opacity-55' : ''}`}>{it.title}</p>
              {it.priceText && <p className="text-xs opacity-70">{it.priceText}</p>}
            </div>
            <button onClick={async () => { await api.deleteWishlist(it.id); load(); }} className="p-1.5 text-rose-500">
              <Trash2 className="w-4 h-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

export function DailyQuestionPage({ onBack }: { onBack: () => void }) {
  const [data, setData] = useState<DailyQuestionResponse | null>(null);
  const [ans, setAns] = useState('');
  const load = () => api.getDailyQuestion().then((r) => { setData(r); setAns(r.today.myAnswer || ''); }).catch(() => {});
  useEffect(() => {
    load();
  }, []);

  return (
    <div className="space-y-3.5">
      <HeaderBack title="Câu hỏi mỗi ngày" onBack={onBack} />
      {data && (
        <div className="hly-glass rounded-[26px] p-5 space-y-3">
          <span className="text-xs font-bold px-2.5 py-1 rounded-full bg-pink-500/20 text-pink-600">🔥 Chuỗi {data.streak} ngày</span>
          <h3 className="text-base font-extrabold leading-snug">{data.today.questionText}</h3>
          <textarea
            rows={3}
            value={ans}
            onChange={(e) => setAns(e.target.value)}
            placeholder="Nhập câu trả lời của bạn..."
            className="w-full rounded-2xl p-3 text-sm bg-white/65 dark:bg-white/10 outline-none"
          />
          <button
            onClick={async () => {
              if (!ans.trim()) return;
              const r = await api.answerDailyQuestion(ans.trim());
              setData(r);
            }}
            className="w-full py-2.5 rounded-2xl bg-pink-500 text-white text-sm font-bold"
          >
            Lưu câu trả lời
          </button>
          {data.today.bothAnswered && (
            <div className="rounded-2xl bg-white/50 dark:bg-white/10 p-3 text-xs space-y-1">
              <p className="font-bold text-pink-600">Câu trả lời của người yêu:</p>
              <p>{data.today.partnerAnswer}</p>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export function SimpleListPage({
  mode,
  onBack,
}: {
  mode: 'memories' | 'events';
  onBack: () => void;
}) {
  const [memories, setMemories] = useState<MemoryItem[]>([]);
  const [events, setEvents] = useState<CoupleEvent[]>([]);
  const [title, setTitle] = useState('');
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [note, setNote] = useState('');

  const load = () => {
    if (mode === 'memories') api.getMemories().then((r) => setMemories(r.items)).catch(() => {});
    else api.getEvents().then((r) => setEvents(r.items)).catch(() => {});
  };
  useEffect(() => {
    load();
  }, [mode]);

  return (
    <div className="space-y-3.5">
      <HeaderBack title={mode === 'memories' ? 'Album kỷ niệm' : 'Lịch hẹn & Đếm ngược'} onBack={onBack} />
      <div className="hly-glass rounded-[24px] p-4 space-y-2.5">
        <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Tiêu đề..." className="w-full rounded-xl px-3 py-2 text-sm bg-white/65 dark:bg-white/10 outline-none" />
        <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="w-full rounded-xl px-3 py-2 text-sm bg-white/65 dark:bg-white/10 outline-none" />
        <input value={note} onChange={(e) => setNote(e.target.value)} placeholder="Ghi chú..." className="w-full rounded-xl px-3 py-2 text-sm bg-white/65 dark:bg-white/10 outline-none" />
        <button
          onClick={async () => {
            if (!title.trim()) return;
            if (mode === 'memories') await api.addMemory({ title, memoryDate: date, note });
            else await api.addEvent({ title, eventDate: date, eventType: 'date', note });
            setTitle('');
            setNote('');
            load();
          }}
          className="w-full py-2.5 rounded-xl bg-violet-600 text-white text-sm font-bold"
        >
          Thêm mới
        </button>
      </div>
      <div className="space-y-2">
        {(mode === 'memories' ? memories : events).map((item) => (
          <div key={item.id} className="hly-glass rounded-2xl p-3 flex items-center justify-between">
            <div>
              <p className="font-bold text-sm">{item.title}</p>
              <p className="text-xs opacity-70">{'memoryDate' in item ? item.memoryDate : item.eventDate} {item.note ? `• ${item.note}` : ''}</p>
            </div>
            <button
              onClick={async () => {
                if (mode === 'memories') await api.deleteMemory(item.id);
                else await api.deleteEvent(item.id);
                load();
              }}
              className="p-1.5 text-rose-500"
            >
              <Trash2 className="w-4 h-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

export function WheelPage({ onBack }: { onBack: () => void }) {
  const options = ['Lẩu cay 🍲', 'Sushi 🍣', 'Mì Ý 🍝', 'Trà sữa & dạo phố 🧋', 'Xem phim tại nhà 🎬', 'Cơm nhà nấu 🏡'];
  const [result, setResult] = useState('Chạm nút quay để chọn!');
  return (
    <div className="space-y-3.5">
      <HeaderBack title="Vòng quay quyết định" onBack={onBack} />
      <div className="hly-glass rounded-[28px] p-8 text-center space-y-5">
        <div className="text-5xl">🎡</div>
        <p className="text-lg font-extrabold text-violet-700 dark:text-violet-300">{result}</p>
        <button
          onClick={() => setResult(options[Math.floor(Math.random() * options.length)])}
          className="px-6 py-3 rounded-2xl bg-gradient-to-r from-emerald-500 to-teal-500 text-white font-bold shadow"
        >
          Quay ngay
        </button>
      </div>
    </div>
  );
}

function HeaderBack({ title, onBack }: { title: string; onBack: () => void }) {
  return (
    <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center gap-2.5">
      <button onClick={onBack} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
        <ArrowLeft className="w-4 h-4" />
      </button>
      <h2 className="font-extrabold text-lg">{title}</h2>
    </div>
  );
}
