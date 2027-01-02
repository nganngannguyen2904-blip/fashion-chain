(() => {
    const FALLBACK = '/images/no-image.svg';

    // Ảnh lỗi tự động chuyển về ảnh dự phòng
    document.addEventListener('error', (e) => {
        if (e.target.tagName === 'IMG' && !e.target.dataset.fb) {
            e.target.dataset.fb = '1';
            e.target.src = FALLBACK;
        }
    }, true);

    // Helper đọc CSRF meta
    window.fcCsrf = () => ({
        token: document.querySelector('meta[name="_csrf"]')?.content || '',
        header: document.querySelector('meta[name="_csrf_header"]')?.content || 'X-XSRF-TOKEN'
    });

    // Global Toast notification
    window.fcToast = (message, type = 'default') => {
        let box = document.getElementById('fcToastBox');
        if (!box) {
            box = document.createElement('div');
            box.id = 'fcToastBox';
            box.className = 'fc-toast-container';
            document.body.appendChild(box);
        }
        const el = document.createElement('div');
        el.className = 'fc-toast ' + (type === 'error' ? 'error' : type === 'success' ? 'success' : '');
        const icon = type === 'error' ? 'bi-exclamation-circle' : 'bi-check-circle';
        el.innerHTML = `<i class="bi ${icon}"></i><span></span>`;
        el.querySelector('span').textContent = message;
        box.appendChild(el);
        setTimeout(() => el.remove(), 3600);
    };

    const formatVnd = (n) => Number(n || 0).toLocaleString('vi-VN') + ' ₫';

    document.addEventListener('DOMContentLoaded', () => {
        // 1. Chọn chi nhánh gần bạn -> lưu cookie FC_BRANCH
        const picker = document.getElementById('branchPicker');
        if (picker) {
            picker.addEventListener('change', () => {
                const v = picker.value;
                document.cookie = v
                    ? `FC_BRANCH=${v}; path=/; max-age=2592000; SameSite=Lax`
                    : 'FC_BRANCH=; path=/; max-age=0; SameSite=Lax';
                if (location.pathname === '/products') {
                    const url = new URL(location.href);
                    if (v) url.searchParams.set('branch', v); else url.searchParams.delete('branch');
                    url.searchParams.delete('page');
                    location.href = url.toString();
                } else {
                    window.fcToast(v ? 'Đã nhớ chi nhánh của bạn' : 'Đang xem tất cả chi nhánh', 'success');
                }
            });
        }

        // 2. Gợi ý tìm kiếm nhanh (/api/products/suggest)
        const searchInput = document.getElementById('headerSearch');
        const suggestPanel = document.getElementById('searchSuggestPanel');
        if (searchInput && suggestPanel) {
            let timer;
            searchInput.addEventListener('input', () => {
                clearTimeout(timer);
                const q = searchInput.value.trim();
                if (q.length < 2) {
                    suggestPanel.classList.add('d-none');
                    suggestPanel.innerHTML = '';
                    return;
                }
                timer = setTimeout(async () => {
                    try {
                        const res = await fetch('/api/products/suggest?q=' + encodeURIComponent(q));
                        if (!res.ok) return;
                        const items = await res.json();
                        if (q !== searchInput.value.trim()) return; // kết quả của từ khóa cũ về trễ
                        if (!items.length) {
                            suggestPanel.innerHTML = '<div class="p-3 small text-muted text-center">Không có sản phẩm nào khớp.</div>';
                        } else {
                            suggestPanel.innerHTML = items.map(p => `
                                <a class="fc-suggest-item" href="/products/${encodeURIComponent(p.slug)}">
                                    <img src="${p.imageUrl || FALLBACK}" alt="">
                                    <div class="flex-grow-1 text-truncate">
                                        <div class="fw-medium small text-truncate">${escapeHtml(p.name)}</div>
                                        <div class="text-muted" style="font-size:.75rem">${escapeHtml(p.categoryName)} · <strong>${formatVnd(p.price)}</strong></div>
                                    </div>
                                </a>`).join('');
                        }
                        suggestPanel.classList.remove('d-none');
                    } catch (_) {}
                }, 220);
            });
            document.addEventListener('click', (e) => {
                if (!searchInput.closest('.fc-search-wrap')?.contains(e.target)) {
                    suggestPanel.classList.add('d-none');
                }
            });
        }

        // 3. Toggle Wishlist AJAX
        document.addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-wishlist-toggle]');
            if (!btn) return;
            e.preventDefault();
            e.stopPropagation();
            const productId = btn.dataset.wishlistToggle;
            const csrf = window.fcCsrf();
            try {
                const res = await fetch(`/api/wishlist/toggle/${productId}`, {
                    method: 'POST',
                    headers: { [csrf.header]: csrf.token }
                });
                if (res.status === 401 || res.status === 403) {
                    window.location.href = '/auth/login?next=' + encodeURIComponent(location.pathname + location.search);
                    return;
                }
                if (!res.ok) return;
                const data = await res.json();
                btn.classList.toggle('liked', data.liked);
                const icon = btn.querySelector('i');
                if (icon) {
                    icon.className = data.liked ? 'bi bi-heart-fill' : 'bi bi-heart';
                }
                const badge = document.getElementById('wishlistCount');
                if (badge) {
                    badge.textContent = data.count;
                    badge.classList.toggle('d-none', data.count <= 0);
                }
                window.fcToast(data.liked ? 'Đã lưu' : 'Đã bỏ lưu', 'success');
            } catch (_) {
                window.fcToast('Mất kết nối, bạn thử lại nhé', 'error');
            }
        });

        // 4. Quick View Modal (hỗ trợ đổi ảnh & thumbnail động theo từng màu sắc)
        document.addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-quick-view]');
            if (!btn) return;
            e.preventDefault();
            e.stopPropagation();
            const slug = btn.dataset.quickView;
            const modalEl = document.getElementById('quickViewModal');
            const body = document.getElementById('quickViewBody');
            if (!modalEl || !body) return;
            body.innerHTML = '<div class="py-5 text-center text-muted"><div class="spinner-border spinner-border-sm me-2"></div>Đang tải thông tin sản phẩm...</div>';
            const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
            modal.show();
            try {
                const res = await fetch(`/api/products/${encodeURIComponent(slug)}/quick-view`);
                if (!res.ok) throw new Error();
                const p = await res.json();
                const saleHtml = p.originalPrice && p.originalPrice > p.price
                    ? `<span class="text-muted text-decoration-line-through ms-2 fs-6">${formatVnd(p.originalPrice)}</span>` : '';
                const totalStock = (p.variants || []).reduce((acc, v) => acc + v.total, 0);
                const colorGroups = (p.colorMedia && p.colorMedia.colors) ? p.colorMedia.colors : [];
                const firstColor = colorGroups[0] || null;
                const initImg = firstColor ? firstColor.primaryImageUrl : (p.imageUrl || FALLBACK);
                const colorButtonsHtml = colorGroups.map((c, i) => `
                    <button type="button" class="p-swatch-btn ${i === 0 ? 'active' : ''}" data-qv-color="${c.id}">
                        ${c.hexCode ? `<span class="color-swatch-dot" style="background:${escapeHtml(c.hexCode)}"></span>` : ''}
                        <span>${escapeHtml(c.name)}</span>
                    </button>`).join('');

                body.innerHTML = `
                    <div class="row g-4 align-items-start">
                        <div class="col-md-5">
                            <img id="qvMainImg" src="${initImg || FALLBACK}" class="w-100 rounded border" style="aspect-ratio:4/5;object-fit:cover" alt="">
                            <div id="qvThumbs" class="d-flex flex-wrap gap-2 mt-2"></div>
                            <div id="qvFallbackNote" class="small text-muted mt-1 d-none"></div>
                        </div>
                        <div class="col-md-7">
                            <h4 class="font-display mb-2">${escapeHtml(p.name)}</h4>
                            <div class="fs-4 fw-semibold mb-3">${formatVnd(p.price)}${saleHtml}</div>
                            <p class="small text-secondary mb-3">${escapeHtml(p.description || '')}</p>
                            ${p.material ? `<div class="small mb-2"><strong>Chất liệu:</strong> ${escapeHtml(p.material)}</div>` : ''}
                            <div class="mb-2">
                                <div class="small fw-semibold mb-1">Màu sắc: <span id="qvColorName">${firstColor ? escapeHtml(firstColor.name) : ''}</span></div>
                                <div class="d-flex flex-wrap gap-1" id="qvColorList">${colorButtonsHtml}</div>
                            </div>
                            <div class="small mb-3"><strong>Size:</strong> ${(p.sizes || []).map(escapeHtml).join(', ')}</div>
                            <div class="small mb-4 ${totalStock > 0 ? 'text-accent' : 'text-danger'}">
                                <i class="bi bi-box-seam me-1"></i>${totalStock > 0 ? 'Còn ' + totalStock + ' sản phẩm' : 'Tạm hết hàng'}
                            </div>
                            <div class="d-flex gap-2">
                                <a id="qvDetailLink" href="/products/${encodeURIComponent(p.slug)}${firstColor ? '?color=' + encodeURIComponent(firstColor.code) : ''}" class="btn btn-dark flex-grow-1">Chọn size và mua</a>
                                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
                            </div>
                        </div>
                    </div>`;

                const renderQvColor = (colorId) => {
                    const c = colorGroups.find(x => String(x.id) === String(colorId));
                    if (!c) return;
                    const imgs = (c.resolvedImages && c.resolvedImages.length) ? c.resolvedImages : [{ url: c.primaryImageUrl || FALLBACK, primary: true }];
                    const main = document.getElementById('qvMainImg');
                    const thumbs = document.getElementById('qvThumbs');
                    const note = document.getElementById('qvFallbackNote');
                    const link = document.getElementById('qvDetailLink');
                    const nameSpan = document.getElementById('qvColorName');
                    if (main) main.src = imgs[0].url || FALLBACK;
                    if (nameSpan) nameSpan.textContent = c.name;
                    if (link) link.href = `/products/${encodeURIComponent(p.slug)}?color=${encodeURIComponent(c.code)}`;
                    if (note) {
                        if (c.usingFallback) {
                            note.textContent = `Màu ${c.name.toLowerCase()} chưa có ảnh riêng, đây là ảnh chung.`;
                            note.classList.remove('d-none');
                        } else {
                            note.classList.add('d-none');
                        }
                    }
                    if (thumbs) {
                        thumbs.innerHTML = '';
                        imgs.forEach((im, idx) => {
                            const t = document.createElement('img');
                            t.src = im.url || FALLBACK;
                            t.className = 'detail-thumb' + (idx === 0 ? ' active' : '');
                            t.style.cssText = 'width:46px;height:58px';
                            t.addEventListener('click', () => {
                                if (main) main.src = im.url || FALLBACK;
                                thumbs.querySelectorAll('.detail-thumb').forEach(x => x.classList.remove('active'));
                                t.classList.add('active');
                            });
                            thumbs.appendChild(t);
                        });
                    }
                    body.querySelectorAll('[data-qv-color]').forEach(b => b.classList.toggle('active', b.dataset.qvColor === String(c.id)));
                };

                body.querySelectorAll('[data-qv-color]').forEach(b => {
                    b.addEventListener('click', () => renderQvColor(b.dataset.qvColor));
                });
                if (firstColor) renderQvColor(firstColor.id);
            } catch (_) {
                body.innerHTML = '<div class="py-4 text-center text-danger">Chưa tải được sản phẩm. Bạn đóng lại rồi thử lần nữa nhé.</div>';
            }
        });

        // 4. Mobile sidebar + Desktop collapsible sidebar cho trang Admin
        const adminShell = document.querySelector('.admin-shell');
        const desktopCollapseBtn = document.getElementById('adminDesktopCollapse');
        if (adminShell && desktopCollapseBtn) {
            try {
                if (sessionStorage.getItem('fc_admin_sidebar_collapsed') === '1') {
                    adminShell.classList.add('is-sidebar-collapsed');
                }
            } catch (e) {}
            desktopCollapseBtn.addEventListener('click', () => {
                const collapsed = adminShell.classList.toggle('is-sidebar-collapsed');
                try {
                    sessionStorage.setItem('fc_admin_sidebar_collapsed', collapsed ? '1' : '0');
                } catch (e) {}
            });
        }

        // 4b. Đổi ảnh nhanh theo màu ngay trên Product Card (Trang chủ, Danh sách, Danh mục, Yêu thích)
        document.addEventListener('click', (e) => {
            const sw = e.target.closest('[data-card-swatch]');
            if (!sw) return;
            e.preventDefault();
            e.stopPropagation();
            const card = sw.closest('.p-card');
            if (!card) return;
            const mediaEl = card.querySelector('.p-card-media');
            const imgEl = card.querySelector('img.img-main');
            let hoverEl = card.querySelector('img.img-hover');
            const newImg = sw.dataset.swatchImg;
            const newBackImg = sw.dataset.swatchBackImg;
            const colorCode = sw.dataset.swatchCode;
            if (imgEl && newImg) {
                imgEl.dataset.fb = '';
                imgEl.src = newImg;
            }
            // Đồng bộ luôn ảnh mặt sau của đúng màu vừa chọn (nếu có)
            if (newBackImg) {
                if (!hoverEl && imgEl && imgEl.parentElement) {
                    hoverEl = document.createElement('img');
                    hoverEl.className = 'img-hover';
                    hoverEl.alt = imgEl.alt || '';
                    hoverEl.decoding = 'async';
                    imgEl.parentElement.appendChild(hoverEl);
                }
                if (hoverEl) {
                    hoverEl.src = newBackImg;
                    hoverEl.style.display = '';
                }
                if (mediaEl) mediaEl.dataset.hasHover = 'true';
            } else {
                if (hoverEl) hoverEl.style.display = 'none';
                if (mediaEl) mediaEl.dataset.hasHover = 'false';
            }
            card.querySelectorAll('[data-card-swatch]').forEach(b => b.classList.remove('active'));
            sw.classList.add('active');
            // Đồng bộ đường dẫn sang trang chi tiết đúng màu đang chọn
            card.querySelectorAll('a[data-product-link]').forEach(a => {
                const base = a.dataset.productLink;
                a.href = colorCode ? `${base}?color=${encodeURIComponent(colorCode)}` : base;
            });
        });

        // 5. Chống submit lặp (double-click) trên form POST
        const locked = [];
        document.addEventListener('submit', (e) => {
            const form = e.target;
            if (e.defaultPrevented || form.method !== 'post' || form.dataset.noLock) return;
            // Khóa sau khi trình duyệt đã gom dữ liệu form, nếu không sẽ mất giá trị của nút vừa bấm
            setTimeout(() => form.querySelectorAll('button[type="submit"]:not([disabled])').forEach(btn => {
                btn.disabled = true;
                locked.push(btn);
            }), 0);
        });
        // Bấm Back về trang được trình duyệt giữ lại thì mở khóa nút
        window.addEventListener('pageshow', (e) => {
            if (e.persisted) locked.splice(0).forEach(btn => { btn.disabled = false; });
        });

        // 6. Toggle Admin Sidebar trên mobile
        const sidebarToggle = document.getElementById('adminSidebarToggle');
        const sidebar = document.getElementById('adminSidebar');
        const backdrop = document.getElementById('adminBackdrop');
        if (sidebarToggle && sidebar && backdrop) {
            const toggle = () => {
                sidebar.classList.toggle('show');
                backdrop.classList.toggle('show');
            };
            sidebarToggle.addEventListener('click', toggle);
            backdrop.addEventListener('click', toggle);
        }

        // 7. Copy & Lưu mã voucher nhanh (đồng bộ Database cho khách đã đăng nhập + fallback localStorage cho khách vãng lai)
        const SAVED_VOUCHER_KEY = 'nep_saved_vouchers';
        window.fcSavedVouchers = {
            get() {
                try {
                    const raw = JSON.parse(localStorage.getItem(SAVED_VOUCHER_KEY) || '[]');
                    return Array.isArray(raw) ? raw : [];
                } catch (_) { return []; }
            },
            setCache(list) {
                try { localStorage.setItem(SAVED_VOUCHER_KEY, JSON.stringify((list || []).slice(0, 20))); } catch (_) {}
            },
            save(code, label) {
                const c = String(code || '').trim().toUpperCase();
                if (!c) return [];
                const list = this.get().filter(v => v.code !== c);
                list.unshift({ code: c, label: label || '', savedAt: Date.now() });
                this.setCache(list);
                if (window.FC_IS_CUSTOMER) {
                    const csrf = window.fcCsrf ? window.fcCsrf() : { header: 'X-XSRF-TOKEN', token: '' };
                    fetch('/api/vouchers/saved', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json', [csrf.header]: csrf.token },
                        body: JSON.stringify({ code: c, label: label || '' })
                    }).catch(() => {});
                }
                return list;
            },
            remove(code) {
                const c = String(code || '').trim().toUpperCase();
                const list = this.get().filter(v => v.code !== c);
                this.setCache(list);
                if (window.FC_IS_CUSTOMER) {
                    const csrf = window.fcCsrf ? window.fcCsrf() : { header: 'X-XSRF-TOKEN', token: '' };
                    fetch('/api/vouchers/saved/' + encodeURIComponent(c), {
                        method: 'DELETE',
                        headers: { [csrf.header]: csrf.token }
                    }).catch(() => {});
                }
                return list;
            },
            syncFromServer() {
                if (!window.FC_IS_CUSTOMER) return Promise.resolve(this.get());
                return fetch('/api/vouchers/saved', { headers: { Accept: 'application/json' } })
                    .then(r => r.ok ? r.json() : null)
                    .then(serverList => {
                        if (!Array.isArray(serverList)) return this.get();
                        const localList = this.get();
                        const merged = [...serverList];
                        const serverCodes = new Set(serverList.map(v => v.code));
                        const csrf = window.fcCsrf ? window.fcCsrf() : { header: 'X-XSRF-TOKEN', token: '' };
                        localList.forEach(item => {
                            if (item && item.code && !serverCodes.has(item.code)) {
                                merged.push({ code: item.code, label: item.label || '' });
                                fetch('/api/vouchers/saved', {
                                    method: 'POST',
                                    headers: { 'Content-Type': 'application/json', [csrf.header]: csrf.token },
                                    body: JSON.stringify({ code: item.code, label: item.label || '' })
                                }).catch(() => {});
                            }
                        });
                        this.setCache(merged);
                        markSavedChips();
                        return merged;
                    })
                    .catch(() => this.get());
            }
        };

        function markSavedChips() {
            const savedCodes = new Set(window.fcSavedVouchers.get().map(v => v.code));
            document.querySelectorAll('[data-copy-code]').forEach(el => {
                const code = (el.dataset.copyCode || '').trim().toUpperCase();
                if (!savedCodes.has(code)) return;
                const chip = el.querySelector('.nep-promo-code-chip');
                if (chip) {
                    chip.innerHTML = `<i class="bi bi-check2"></i> Đã lưu · ${code}`;
                }
            });
        }
        markSavedChips();
        if (window.FC_IS_CUSTOMER) {
            window.fcSavedVouchers.syncFromServer();
        }

        document.addEventListener('click', (e) => {
            const copyBtn = e.target.closest('[data-copy-code]');
            if (!copyBtn) return;
            e.preventDefault();
            const code = (copyBtn.dataset.copyCode || '').trim().toUpperCase();
            if (!code) return;
            const bigText = copyBtn.querySelector('.nep-promo-big')?.textContent?.trim();
            const subText = copyBtn.querySelector('.nep-promo-sub')?.textContent?.trim();
            const label = [bigText, subText].filter(Boolean).join(' · ');

            if (navigator.clipboard?.writeText) {
                navigator.clipboard.writeText(code).catch(() => {});
            } else {
                const ta = document.createElement('textarea');
                ta.value = code;
                ta.style.position = 'fixed';
                ta.style.opacity = '0';
                document.body.appendChild(ta);
                ta.select();
                try { document.execCommand('copy'); } catch (_) {}
                ta.remove();
            }

            window.fcSavedVouchers.save(code, label);
            markSavedChips();
            window.fcToast(`Đã sao chép & lưu mã ${code} — dùng ngay khi đặt hàng!`, 'success');
        });

        // 8. Nút "Nhận ưu đãi ngay" trên thanh đầu trang (mở thanh Khuyến mãi ở trang chủ hoặc sang trang Ưu đãi)
        const topPromoBtn = document.getElementById('topOpenPromoBtn');
        if (topPromoBtn && !document.getElementById('nepPromoDock')) {
            topPromoBtn.addEventListener('click', () => {
                location.href = '/products?onSale=true';
            });
        }
    });

    window.fcEscape = escapeHtml;
    function escapeHtml(s) {
        return String(s ?? '').replace(/[&<>"']/g, m => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
    }
})();
