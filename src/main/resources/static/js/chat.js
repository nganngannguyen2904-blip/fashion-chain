// Khung chat dùng chung cho khách và nhân viên. Đọc cấu hình từ data-* của #chat:
// data-customer-id: hội thoại đang mở; data-mine: "customer" hoặc "staff" (tin của phía mình nằm bên phải).
(function () {
    const root = document.getElementById('chat');
    if (!root) return;
    const customerId = Number(root.dataset.customerId);
    const mineIsStaff = root.dataset.mine === 'staff';
    const box = document.getElementById('chatBox');
    const form = document.getElementById('chatForm');
    const input = document.getElementById('chatInput');
    const error = document.getElementById('chatError');

    function bubble(m) {
        const mine = m.fromStaff === mineIsStaff;
        const el = document.createElement('div');
        el.className = 'chat-msg rounded-3 px-3 py-2 mb-2 ' + (mine ? 'mine' : 'theirs');
        const meta = document.createElement('div');
        meta.className = 'small opacity-75';
        meta.textContent = m.senderName + ' · ' + m.time;
        const text = document.createElement('div');
        text.textContent = m.content;
        el.append(meta, text);
        return el;
    }

    const seenIds = new Set();

    function append(m) {
        if (m.id != null) {
            if (seenIds.has(String(m.id))) return;
            seenIds.add(String(m.id));
        }
        const empty = box.querySelector('.chat-empty');
        if (empty) empty.remove();
        box.append(bubble(m));
        box.scrollTop = box.scrollHeight;
    }

    box.scrollTop = box.scrollHeight;
    FC.ws.onConnect(() => {
        if (!error.classList.contains('d-none') && error.textContent.includes('Đang kết nối lại')) {
            error.classList.add('d-none');
        }
    });
    FC.ws.subscribe('/topic/chat.' + customerId, append);
    FC.ws.subscribe('/user/queue/errors', message => {
        error.textContent = message;
        error.classList.remove('d-none');
    });

    form.addEventListener('submit', e => {
        e.preventDefault();
        const content = input.value.trim();
        if (!content) return;
        error.classList.add('d-none');
        if (!FC.ws.send('/app/chat.send', { customerId, content })) {
            error.textContent = 'Đang kết nối lại, vui lòng thử lại sau giây lát.';
            error.classList.remove('d-none');
            return;
        }
        input.value = '';
        input.focus();
    });

    // Enter để gửi, Shift+Enter xuống dòng
    input.addEventListener('keydown', e => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            form.requestSubmit();
        }
    });

    // Trang nhân viên: cập nhật danh sách hội thoại khi có tin mới ở hội thoại khác
    const inbox = document.getElementById('chatInbox');
    if (inbox) {
        FC.ws.subscribe('/topic/chat.staff', m => {
            let link = inbox.querySelector('[data-customer-id="' + m.customerId + '"]');
            if (!link) {
                link = document.createElement('a');
                link.className = 'list-group-item list-group-item-action';
                link.dataset.customerId = m.customerId;
                link.href = '/admin/chat?customerId=' + m.customerId;
                link.innerHTML = '<div class="fw-semibold"></div><div class="small text-muted text-truncate chat-preview"></div>';
                link.querySelector('.fw-semibold').textContent = m.customerName;
            }
            link.querySelector('.chat-preview').textContent = (m.fromStaff ? 'Bạn: ' : '') + m.content;
            if (m.customerId !== customerId && !m.fromStaff) link.classList.add('list-group-item-warning');
            inbox.prepend(link);
        });
    }
})();
