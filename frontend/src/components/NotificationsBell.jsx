import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";

const typeIcon = { SHORTLISTED: "🎉", TEST_PASSED: "✅", TEST_FAILED: "📩" };

export default function NotificationsBell() {
  const { authFetch } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState([]);
  const [unread, setUnread] = useState(0);
  const ref = useRef(null);

  const load = async () => {
    try {
      const [list, count] = await Promise.all([
        authFetch("/students/me/notifications"),
        authFetch("/students/me/notifications/unread-count"),
      ]);
      setItems(list);
      setUnread(count.unread || 0);
    } catch { /* ignore */ }
  };

  useEffect(() => { load(); }, []);
  useEffect(() => {
    const onClick = (e) => { if (ref.current && !ref.current.contains(e.target)) setOpen(false); };
    document.addEventListener("click", onClick);
    return () => document.removeEventListener("click", onClick);
  }, []);

  const openPanel = async () => {
    const next = !open;
    setOpen(next);
    if (next) await load();
  };

  const markRead = async (n) => {
    try {
      await authFetch(`/students/me/notifications/${n.id}/read`, { method: "POST" });
      setItems(items.map((x) => (x.id === n.id ? { ...x, read: true } : x)));
      setUnread((u) => Math.max(0, u - 1));
    } catch { /* ignore */ }
    setOpen(false);
    if (n.link) navigate(n.link);
  };

  const time = (iso) => {
    try { return new Date(iso).toLocaleString(); } catch { return ""; }
  };

  return (
    <div className="bell-wrap" ref={ref}>
      <button className="bell-btn" onClick={openPanel} aria-label="Notifications" title="Notifications">
        🔔
        {unread > 0 && <span className="bell-badge">{unread}</span>}
      </button>
      {open && (
        <div className="bell-panel">
          <div className="bell-head">Notifications</div>
          {items.length === 0 && <div className="bell-empty">You're all caught up.</div>}
          {items.map((n) => (
            <div key={n.id} className={`bell-item ${n.read ? "" : "unread"}`} onClick={() => markRead(n)}>
              <div className="bell-icon">{typeIcon[n.type] || "📩"}</div>
              <div>
                <div className="bell-title">{n.title}</div>
                <div className="bell-msg">{n.message}</div>
                <div className="bell-time">{time(n.createdAt)}{n.link ? " · tap to open →" : ""}</div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
