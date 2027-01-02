// Nút chat nổi góc phải cho khách hàng (hiện cho cả khách chưa đăng nhập & khách đã đăng nhập).
// Khi đã đăng nhập CUSTOMER: tải lịch sử từ GET /api/chat và kết nối WebSocket realtime (FC.ws)
// để nhân viên / quản trị viên tại /admin/chat nhận và trả lời ngay lập tức.
(function () {
    if (document.getElementById('chat')) return;
    if (location.pathname.startsWith('/admin') || location.pathname.startsWith('/auth')) return;

    const isCustomer = Boolean(window.FC_IS_CUSTOMER);

    const wrap = document.createElement('div');
    wrap.className = 'chat-widget';

    if (!isCustomer) {
        const loginUrl = '/auth/login?next=' + encodeURIComponent(location.pathname + location.search);
        wrap.innerHTML =
            '<div class="chat-panel shadow d-none" role="dialog" aria-label="Chat với cửa hàng">' +
            '  <div class="chat-panel-head"><span><i class="bi bi-chat-dots-fill me-1"></i> Chat với cửa hàng NẾP</span>' +
            '    <button type="button" class="btn-close btn-close-white" aria-label="Đóng"></button></div>' +
            '  <div class="chat-panel-body d-flex flex-column justify-content-center align-items-center text-center p-4">' +
            '    <div class="rounded-circle d-inline-flex align-items-center justify-content-center mb-3" style="width:52px;height:52px;background:rgba(113,60,69,.12);color:var(--fc-wine)">' +
            '      <i class="bi bi-chat-heart-fill fs-4"></i></div>' +
            '    <div class="fw-semibold mb-1">Nhắn tin trực tiếp với nhân viên</div>' +
            '    <p class="small text-muted mb-3">Đăng nhập tài khoản khách hàng để được nhân viên 3 chi nhánh NẾP tư vấn size, màu sắc và tồn kho ngay lập tức.</p>' +
            '    <a href="' + loginUrl + '" class="btn btn-wine btn-sm px-4 mb-2 w-100">Đăng nhập để chat ngay</a>' +
            '    <a href="/auth/register" class="btn btn-outline-dark btn-sm px-4 w-100">Chưa có tài khoản? Đăng ký</a>' +
            '  </div>' +
            '</div>' +
            '<button type="button" class="chat-fab" aria-label="Chat với cửa hàng">' +
            '  <i class="bi bi-chat-dots-fill"></i> <span>Chat với cửa hàng</span>' +
            '</button>';
        document.body.append(wrap);

        const panel = wrap.querySelector('.chat-panel');
        wrap.querySelector('.chat-fab').addEventListener('click', () => panel.classList.toggle('d-none'));
        wrap.querySelector('.btn-close').addEventListener('click', () => panel.classList.add('d-none'));
        return;
    }

    wrap.innerHTML =
        '<div class="chat-panel shadow d-none" role="dialog" aria-label="Chat với cửa hàng">' +
        '  <div class="chat-panel-head"><span><i class="bi bi-chat-dots-fill me-1"></i> Chat với cửa hàng</span>' +
        '    <span><a href="/chat" class="me-2" title="Mở toàn màn hình" aria-label="Mở trang chat"><i class="bi bi-arrows-angle-expand"></i></a>' +
        '    <button type="button" class="btn-close btn-close-white" aria-label="Đóng"></button></span></div>' +
        '  <div class="chat-panel-body" aria-live="polite"><p class="text-muted small text-center my-4">Đang kết nối...</p></div>' +
        '  <div class="chat-panel-error small text-danger px-2 py-1 d-none" role="alert"></div>' +
        '  <form class="chat-panel-form"><label class="visually-hidden" for="widgetInput">Tin nhắn</label>' +
        '    <input id="widgetInput" maxlength="1000" placeholder="Nhập tin nhắn gửi nhân viên..." autocomplete="off" required>' +
        '    <button type="submit" aria-label="Gửi"><i class="bi bi-send-fill"></i></button></form>' +
        '</div>' +
        '<button type="button" class="chat-fab" aria-label="Chat với cửa hàng">' +
        '  <i class="bi bi-chat-dots-fill"></i> <span>Chat với cửa hàng</span>' +
        '  <span class="chat-fab-dot d-none"></span>' +
        '</button>';
    document.body.append(wrap);

    const panel = wrap.querySelector('.chat-panel');
    const body = wrap.querySelector('.chat-panel-body');
    const error = wrap.querySelector('.chat-panel-error');
    const input = wrap.querySelector('input');
    const dot = wrap.querySelector('.chat-fab-dot');
    let customerId = null;
    let loaded = false;

    const seenIds = new Set();

    function add(m) {
        if (m.id != null) {
            if (seenIds.has(String(m.id))) return;
            seenIds.add(String(m.id));
        }
        const hint = body.querySelector('p.text-muted');
        if (hint) hint.remove();
        const el = document.createElement('div');
        el.className = 'chat-msg rounded-3 px-2 py-1 mb-2 ' + (m.fromStaff ? 'theirs' : 'mine');
        const meta = document.createElement('div');
        meta.className = 'small opacity-75';
        meta.textContent = (m.fromStaff ? m.senderName : 'Bạn') + ' · ' + m.time;
        const text = document.createElement('div');
        text.textContent = m.content;
        el.append(meta, text);
        body.append(el);
        body.scrollTop = body.scrollHeight;
    }

    function load() {
        if (loaded) return;
        fetch('/api/chat', { headers: { Accept: 'application/json' } })
            .then(r => { if (!r.ok) throw new Error(); return r.json(); })
            .then(c => {
                loaded = true;
                body.textContent = '';
                if (!c.messages.length) {
                    body.innerHTML = '<p class="text-muted small text-center my-4">Hãy gửi câu hỏi, nhân viên NẾP sẽ trả lời ngay.</p>';
                }
                c.messages.forEach(add);
                if (customerId === null && window.FC && window.FC.ws) {
                    customerId = c.customerId;
                    FC.ws.onConnect(() => {
                        if (!error.classList.contains('d-none') && error.textContent.includes('Đang kết nối lại')) {
                            error.classList.add('d-none');
                        }
                    });
                    FC.ws.subscribe('/topic/chat.' + customerId, m => {
                        add(m);
                        if (panel.classList.contains('d-none') && m.fromStaff) {
                            dot.classList.remove('d-none');
                        }
                    });
                    FC.ws.subscribe('/user/queue/errors', msg => {
                        error.textContent = msg;
                        error.classList.remove('d-none');
                    });
                }
            })
            .catch(() => {
                body.innerHTML = '<p class="text-danger small text-center my-4">Không tải được tin nhắn.</p>';
            });
    }

    // Kết nối realtime ngầm ngay khi khách tải trang để nhận chấm đỏ thông báo khi nhân viên trả lời
    load();

    wrap.querySelector('.chat-fab').addEventListener('click', () => {
        const opening = panel.classList.contains('d-none');
        panel.classList.toggle('d-none');
        dot.classList.add('d-none');
        if (opening) {
            if (!loaded) load();
            body.scrollTop = body.scrollHeight;
            input.focus();
        }
    });
    wrap.querySelector('.btn-close').addEventListener('click', () => panel.classList.add('d-none'));
    wrap.querySelector('form').addEventListener('submit', e => {
        e.preventDefault();
        const content = input.value.trim();
        if (!content || customerId === null) return;
        error.classList.add('d-none');
        if (!window.FC || !window.FC.ws || !FC.ws.send('/app/chat.send', { customerId, content })) {
            error.textContent = 'Đang kết nối lại, vui lòng thử lại sau giây lát.';
            error.classList.remove('d-none');
            return;
        }
        input.value = '';
    });
})();
