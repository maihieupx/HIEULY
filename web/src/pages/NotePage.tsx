import { useEffect, useRef, useState } from 'react';
import { ArrowLeft, Eraser, RefreshCw, Send, Trash2, Undo2 } from 'lucide-react';
import { api, mediaUrl } from '../lib/api';
import { partnerNickname, type CoupleInfo, type ScreenNote, type UserProfile } from '../lib/types';

const COLORS = [
  '#EF4444', // Mặc định màu đỏ như app
  '#111827',
  '#7C3AED',
  '#EC4899',
  '#2563EB',
  '#10B981',
  '#F59E0B',
  '#FB7185',
  '#06B6D4',
  '#FFFFFF',
];

export function NotePage({
  user,
  couple,
  notes,
  onReload,
  onBack,
}: {
  user: UserProfile;
  couple: CoupleInfo;
  notes: ScreenNote[];
  onReload: () => void;
  onBack: () => void;
}) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const drawingRef = useRef(false);
  const undoStackRef = useRef<ImageData[]>([]);
  const [color, setColor] = useState('#EF4444');
  const [brushSize, setBrushSize] = useState(5);
  const [caption, setCaption] = useState('');
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState('');
  const [previewNote, setPreviewNote] = useState<ScreenNote | null>(null);
  const pNick = partnerNickname(couple, user.id);

  function fillWhite() {
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    if (!ctx) return;
    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(0, 0, c.width, c.height);
  }

  useEffect(() => {
    fillWhite();
  }, []);

  function getPoint(e: React.PointerEvent<HTMLCanvasElement>) {
    const c = canvasRef.current!;
    const r = c.getBoundingClientRect();
    return {
      x: ((e.clientX - r.left) / r.width) * c.width,
      y: ((e.clientY - r.top) / r.height) * c.height,
    };
  }

  function startDraw(e: React.PointerEvent<HTMLCanvasElement>) {
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    if (!ctx) return;
    c.setPointerCapture(e.pointerId);
    undoStackRef.current.push(ctx.getImageData(0, 0, c.width, c.height));
    if (undoStackRef.current.length > 20) undoStackRef.current.shift();
    drawingRef.current = true;
    const pt = getPoint(e);
    // Tap draws a dot immediately (matches Android v1.7+)
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.arc(pt.x, pt.y, brushSize / 2, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = color;
    ctx.lineWidth = brushSize;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(pt.x, pt.y);
  }

  function moveDraw(e: React.PointerEvent<HTMLCanvasElement>) {
    if (!drawingRef.current) return;
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    if (!ctx) return;
    const pt = getPoint(e);
    ctx.lineTo(pt.x, pt.y);
    ctx.stroke();
  }

  function endDraw() {
    drawingRef.current = false;
  }

  function undo() {
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    const prev = undoStackRef.current.pop();
    if (ctx && prev) ctx.putImageData(prev, 0, 0);
  }

  function clearAll() {
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    if (ctx) undoStackRef.current.push(ctx.getImageData(0, 0, c.width, c.height));
    fillWhite();
  }

  async function sendNote() {
    const c = canvasRef.current;
    if (!c) return;
    setBusy(true);
    setMsg('');
    try {
      const dataUrl = c.toDataURL('image/png');
      const b64 = dataUrl.split(',')[1];
      await api.sendScreenNote(b64, caption.trim(), 'white');
      setCaption('');
      fillWhite();
      undoStackRef.current = [];
      setMsg(`Đã gửi Note realtime tới ${pNick} ❤️`);
      onReload();
    } catch (e) {
      setMsg(e instanceof Error ? e.message : 'Gửi Note thất bại');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-3.5">
      <div className="hly-glass rounded-[26px] px-4 py-3 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <button onClick={onBack} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
            <ArrowLeft className="w-4 h-4" />
          </button>
          <h2 className="font-extrabold text-lg">Note</h2>
        </div>
        <button onClick={onReload} className="p-2 rounded-full bg-white/50 dark:bg-white/10">
          <RefreshCw className="w-4 h-4" />
        </button>
      </div>

      {/* Drawing Canvas */}
      <div className="hly-glass rounded-[26px] p-4 space-y-3">
        <canvas
          ref={canvasRef}
          width={720}
          height={420}
          onPointerDown={startDraw}
          onPointerMove={moveDraw}
          onPointerUp={endDraw}
          onPointerCancel={endDraw}
          className="w-full aspect-[12/7] bg-white rounded-2xl shadow-inner touch-none cursor-crosshair border border-black/5"
        />

        {/* Color palette + brush width */}
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar py-1">
          {COLORS.map((c) => (
            <button
              key={c}
              onClick={() => setColor(c)}
              className={`w-7 h-7 rounded-full shrink-0 border transition ${
                color === c ? 'scale-115 ring-2 ring-violet-500 border-white' : 'border-black/15'
              }`}
              style={{ backgroundColor: c }}
              aria-label={`Chọn màu ${c}`}
            />
          ))}
        </div>

        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2 flex-1">
            <div
              className="rounded-full shrink-0 border border-black/10"
              style={{ width: Math.max(8, brushSize * 1.4), height: Math.max(8, brushSize * 1.4), backgroundColor: color }}
            />
            <input
              type="range"
              min={2}
              max={24}
              value={brushSize}
              onChange={(e) => setBrushSize(Number(e.target.value))}
              className="w-full accent-violet-600"
            />
          </div>
          <button
            onClick={undo}
            className="px-3 py-1.5 rounded-xl bg-white/55 dark:bg-white/10 text-xs font-bold flex items-center gap-1"
          >
            <Undo2 className="w-3.5 h-3.5" /> Hoàn tác
          </button>
          <button
            onClick={clearAll}
            className="px-3 py-1.5 rounded-xl bg-rose-500/15 text-rose-600 text-xs font-bold flex items-center gap-1"
          >
            <Eraser className="w-3.5 h-3.5" /> Xóa
          </button>
        </div>

        <div className="flex gap-2">
          <input
            type="text"
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            placeholder="Ghi chú"
            className="flex-1 rounded-2xl px-3.5 py-2.5 text-sm bg-white/65 dark:bg-white/10 outline-none"
          />
          <button
            onClick={sendNote}
            disabled={busy}
            className="px-4 py-2.5 rounded-2xl bg-gradient-to-r from-blue-600 to-violet-600 text-white font-bold text-sm flex items-center gap-1.5 shadow disabled:opacity-50"
          >
            <Send className="w-4 h-4" /> Gửi
          </button>
        </div>
        {msg && <p className="text-xs font-semibold text-blue-600 dark:text-blue-300 text-center">{msg}</p>}
      </div>

      {/* History */}
      <div className="hly-glass rounded-[24px] p-4 space-y-2.5">
        <h3 className="font-bold text-sm">Lịch sử Note ({notes.length})</h3>
        {notes.length === 0 ? (
          <p className="text-xs opacity-65">Chưa có Note nào được gửi.</p>
        ) : (
          <div className="grid grid-cols-2 gap-2.5">
            {notes.slice(0, 12).map((n) => {
              const mine = n.authorId === user.id;
              return (
                <div
                  key={n.id}
                  className="rounded-2xl bg-white/60 dark:bg-white/10 overflow-hidden border border-white/60 dark:border-white/15"
                >
                  <button onClick={() => setPreviewNote(n)} className="w-full text-left">
                    <img
                      src={mediaUrl(n.imageKey)}
                      alt={n.caption || 'Note'}
                      className="w-full aspect-[12/7] object-contain bg-white"
                    />
                  </button>
                  <div className="p-2 flex items-center justify-between gap-1">
                    <div className="min-w-0">
                      <p className="text-[10.5px] font-bold truncate">{mine ? 'Bạn' : pNick}</p>
                      <p className="text-[10px] opacity-65 truncate">{n.caption || 'Không lời nhắn'}</p>
                    </div>
                    {mine && (
                      <button
                        onClick={async () => {
                          await api.deleteScreenNote(n.id);
                          onReload();
                        }}
                        className="p-1.5 rounded-lg text-rose-600 hover:bg-rose-500/15"
                        aria-label="Xóa Note"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {previewNote && (
        <div
          onClick={() => setPreviewNote(null)}
          className="fixed inset-0 z-50 bg-black/65 backdrop-blur-sm flex items-center justify-center p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="hly-glass rounded-[28px] p-4 w-full max-w-[460px] space-y-3"
          >
            <img
              src={mediaUrl(previewNote.imageKey)}
              alt="Note chi tiết"
              className="w-full rounded-2xl bg-white object-contain"
            />
            <p className="text-sm font-bold text-center">
              {previewNote.authorId === user.id ? 'Bạn gửi' : pNick}
              {previewNote.caption ? ` • ${previewNote.caption}` : ''}
            </p>
            <button
              onClick={() => setPreviewNote(null)}
              className="w-full py-2.5 rounded-2xl bg-violet-600 text-white text-sm font-bold"
            >
              Đóng
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
