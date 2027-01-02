// Chuông thông báo + Badge số thông báo mới trên sidebar Quản trị + In đậm dòng mới cho đến khi bấm vào xem.
(function () {
    const badge = document.getElementById('notifBadge');
    const list = document.getElementById('notifList');
    const toggle = document.getElementById('notifToggle');
    if (!badge || !list) return;

    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-XSRF-TOKEN';
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    const csrf = { [csrfHeader]: csrfToken };
    const isAdminPage = location.pathname.startsWith('/admin');
    const UNSEEN_KEY = 'nep_admin_unseen_links_v1';
    const SEEN_NOTIF_KEY = 'nep_admin_seen_notif_ids_v1';
    let unread = 0;

    function readJson(key, fallback) {
        try { return JSON.parse(localStorage.getItem(key) || 'null') ?? fallback; } catch (_) { return fallback; }
    }
    function writeJson(key, val) {
        try { localStorage.setItem(key, JSON.stringify(val)); } catch (_) {}
    }

    function normalizeLink(link) {
        if (!link) return '';
        try {
            const u = new URL(link, location.origin);
            return u.pathname;
        } catch (_) {
            return String(link).split('?')[0];
        }
    }

    function sectionForLink(path) {
        if (!path) return null;
        if (path.startsWith('/admin/orders')) return 'orders';
        if (path.startsWith('/admin/returns')) return 'returns';
        if (path.startsWith('/admin/transfers')) return 'transfers';
        if (path.startsWith('/admin/stylist')) return 'stylist';
        if (path.startsWith('/admin/qa')) return 'qa';
        if (path.startsWith('/admin/chat')) return 'chat';
        return null;
    }

    function getUnseenMap() {
        return readJson(UNSEEN_KEY, {});
    }
    function saveUnseenMap(map) {
        writeJson(UNSEEN_KEY, map);
    }
    function getSeenNotifIds() {
        return new Set(readJson(SEEN_NOTIF_KEY, []));
    }
    function rememberSeenNotifId(id) {
        if (!id) return;
        const arr = readJson(SEEN_NOTIF_KEY, []);
        if (!arr.includes(id)) {
            arr.push(id);
            writeJson(SEEN_NOTIF_KEY, arr.slice(-200));
        }
    }

    function markLinkUnseen(link, notifId) {
        const path = normalizeLink(link);
        const section = sectionForLink(path);
        if (!section) return;
        if (notifId && getSeenNotifIds().has(notifId)) return;
        const map = getUnseenMap();
        if (!map[path]) {
            map[path] = { section, ts: Date.now(), notifId: notifId || null };
            saveUnseenMap(map);
        }
    }

    function markLinkSeen(link) {
        const path = normalizeLink(link);
        const map = getUnseenMap();
        let changed = false;
        if (map[path]) {
            if (map[path].notifId) rememberSeenNotifId(map[path].notifId);
            delete map[path];
            changed = true;
        }
        // Nếu đang vào trang tổng của mục không có trang chi tiết (stylist, qa, chat), đánh dấu đã xem mục đó
        if (path === '/admin/stylist' || path === '/admin/qa' || path === '/admin/chat') {
            Object.keys(map).forEach(k => {
                if (k === path || k.startsWith(path + '/')) {
                    if (map[k].notifId) rememberSeenNotifId(map[k].notifId);
                    delete map[k];
                    changed = true;
                }
            });
        }
        if (changed) {
            saveUnseenMap(map);
            renderAdminBadgesAndRows();
        }
    }

    function renderAdminBadgesAndRows() {
        if (!isAdminPage) return;
        const map = getUnseenMap();
        const counts = { orders: 0, returns: 0, transfers: 0, stylist: 0, qa: 0, chat: 0 };
        Object.values(map).forEach(entry => {
            if (entry.section && counts[entry.section] !== undefined) {
                counts[entry.section]++;
            }
        });

        // 1. Hiện đúng số 1, 2, 3... trên từng mục ở thanh bên trái
        document.querySelectorAll('[data-nav-badge]').forEach(el => {
            const sec = el.dataset.navBadge;
            const n = counts[sec] || 0;
            el.textContent = n > 99 ? '99+' : String(n);
            el.classList.toggle('d-none', n === 0);
        });

        // 2. In đậm + tô nổi bật các dòng mới chưa xem trong bảng danh sách
        document.querySelectorAll('.admin-content table tbody tr').forEach(row => {
            const links = Array.from(row.querySelectorAll('a[href]')).map(a => normalizeLink(a.getAttribute('href')));
            const matchedPath = links.find(p => Boolean(map[p]));
            row.classList.toggle('admin-row-unread', Boolean(matchedPath));

            const firstCell = row.querySelector('td');
            const existingPill = row.querySelector('.admin-new-pill');
            if (matchedPath) {
                if (firstCell && !existingPill) {
                    const pill = document.createElement('span');
                    pill.className = 'admin-new-pill ms-2';
                    pill.textContent = 'MỚI';
                    firstCell.appendChild(pill);
                }
            } else if (existingPill) {
                existingPill.remove();
            }
        });
    }

    function setUnread(n) {
        unread = Math.max(0, Number(n) || 0);
        badge.textContent = unread > 99 ? '99+' : String(unread);
        badge.classList.toggle('d-none', unread === 0);
    }

    function item(n) {
        const el = document.createElement(n.link ? 'a' : 'div');
        el.className = 'list-group-item list-group-item-action small' + (n.read ? '' : ' fw-bold bg-ivory');
        if (n.link) {
            el.href = n.link;
            el.addEventListener('click', () => markLinkSeen(n.link));
        }
        const text = document.createElement('div');
        text.textContent = n.message;
        const time = document.createElement('div');
        time.className = 'text-muted fw-normal';
        time.textContent = n.time;
        el.append(text, time);
        return el;
    }

    // Nếu đang ở trang chi tiết (/admin/orders/123, /admin/returns/5, /admin/transfers/2...) -> tự đánh dấu ĐÃ XEM ngay
    if (isAdminPage) {
        const cur = normalizeLink(location.pathname);
        if (/^\/admin\/(orders|returns|transfers)\/\d+$/.test(cur) || cur === '/admin/stylist' || cur === '/admin/qa' || cur === '/admin/chat') {
            markLinkSeen(cur);
        }
        // Khi bấm vào nút Xử lý / Xem của 1 dòng mới -> đánh dấu đã xem trước khi chuyển trang
        document.addEventListener('click', e => {
            const a = e.target.closest('a[href]');
            if (!a) return;
            const p = normalizeLink(a.getAttribute('href'));
            if (/^\/admin\/(orders|returns|transfers)\/\d+$/.test(p)) {
                markLinkSeen(p);
            }
        });
        renderAdminBadgesAndRows();
    }

    // Tải danh sách thông báo ban đầu từ server
    fetch('/api/notifications', { headers: { Accept: 'application/json' } })
        .then(r => r.ok ? r.json() : null)
        .then(data => {
            if (!data) return;
            setUnread(data.unread);
            if (data.items.length) {
                list.replaceChildren(...data.items.map(item));
                if (isAdminPage) {
                    const cur = normalizeLink(location.pathname);
                    data.items.forEach(n => {
                        if (!n.read && n.link && normalizeLink(n.link) !== cur) {
                            markLinkUnseen(n.link, n.id);
                        }
                    });
                    renderAdminBadgesAndRows();
                }
            }
        });

    // Nhận thông báo realtime qua WebSocket (đơn mới, hủy đơn, đổi trả, lịch hẹn, điều chuyển, chat...)
    if (window.FC && window.FC.ws) {
        FC.ws.subscribe('/user/queue/notifications', n => {
            if (isAdminPage && n.link) {
                markLinkUnseen(n.link, n.id);
                renderAdminBadgesAndRows();
            }
            if (!list.querySelector('.list-group-item-action')) list.replaceChildren();
            list.prepend(item(n));
            setUnread(unread + 1);
            if (window.fcToast && n.message) {
                window.fcToast(n.message, 'info');
            }
        });

        // Realtime tin nhắn khách hàng gửi tới cho nhân viên/admin (đúng đích StompAccessGuard.STAFF_INBOX)
        if (isAdminPage) {
            FC.ws.subscribe('/topic/chat.staff', m => {
                if (m && !m.fromStaff && normalizeLink(location.pathname) !== '/admin/chat') {
                    markLinkUnseen('/admin/chat/' + (m.customerId || Date.now()), null);
                    renderAdminBadgesAndRows();
                    if (window.fcToast) {
                        window.fcToast(`Tin nhắn mới từ ${m.senderName || 'khách hàng'}`, 'info');
                    }
                }
            });
        }
    }

    toggle?.addEventListener('shown.bs.dropdown', () => {
        if (unread === 0) return;
        fetch('/api/notifications/read-all', { method: 'POST', headers: csrf }).then(r => { if (r.ok) setUnread(0); });
    });
})();
