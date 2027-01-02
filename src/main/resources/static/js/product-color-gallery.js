/**
 * Bộ ảnh theo màu và chọn biến thể ở trang chi tiết
 * Hoạt động tổng quát cho mọi sản phẩm và mọi màu sắc từ DB (không hardcode tên màu hay sản phẩm).
 */
(() => {
    const PLACEHOLDER = '/images/no-image.svg';

    function createProductColorController(config) {
        const media = config.colorMedia || { productId: null, fallbackImageUrl: PLACEHOLDER, generalImages: [], colors: [] };
        const variants = config.variants || [];
        const initialColorCode = config.initialColor || new URLSearchParams(location.search).get('color');
        const loginLinkEl = document.getElementById('loginToBuy');

        const mainImgEl = document.getElementById('mainProductImg');
        const thumbsEl = document.getElementById('productGalleryThumbs');
        const colorGroupEl = document.getElementById('colorGroup');
        const colorNameEl = document.getElementById('selectedColorName');
        const fallbackNoticeEl = document.getElementById('colorFallbackNotice');
        const sizeInputs = [...document.querySelectorAll('input[name="optSize"]')];
        const branchInputs = [...document.querySelectorAll('input[name="pickBranch"]')];
        const variantIdEl = document.getElementById('selectedVariantId');
        const branchIdEl = document.getElementById('selectedBranchId');
        const qtyInput = document.getElementById('qtyInput');
        const statusEl = document.getElementById('stockStatusText');
        const btnAdd = document.getElementById('btnAddCart');
        const btnBuy = document.getElementById('btnBuyNow');

        const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
        let activeColorId = null;
        let swapTurn = 0;

        function loadProductColors() {
            return media.colors || [];
        }

        function findColorById(colorId) {
            return loadProductColors().find(c => String(c.id) === String(colorId)) || null;
        }

        function normalizeColorKey(raw) {
            if (raw == null) return '';
            return String(raw)
                .normalize('NFD')
                .replace(/[\u0300-\u036f]/g, '')
                .replace(/[đĐ]/g, 'd')
                .trim()
                .toLowerCase()
                .replace(/[^a-z0-9]+/g, '-')
                .replace(/^-+|-+$/g, '');
        }

        function findColorByCode(code) {
            if (!code) return null;
            const norm = normalizeColorKey(code);
            return loadProductColors().find(c =>
                normalizeColorKey(c.code) === norm || normalizeColorKey(c.name) === norm
            ) || null;
        }

        function getImagesByColor(colorId) {
            const c = findColorById(colorId);
            if (!c) {
                return (media.generalImages && media.generalImages.length)
                    ? media.generalImages
                    : [{ id: null, url: media.fallbackImageUrl || PLACEHOLDER, sortOrder: 0, primary: true }];
            }
            const list = (c.resolvedImages && c.resolvedImages.length)
                ? c.resolvedImages
                : [{ id: null, url: c.primaryImageUrl || media.fallbackImageUrl || PLACEHOLDER, sortOrder: 0, primary: true }];
            return [...list].sort((a, b) => (b.primary ? 1 : 0) - (a.primary ? 1 : 0) || (a.sortOrder - b.sortOrder));
        }

        function showImageLoadError(colorObj) {
            if (!fallbackNoticeEl) return;
            const label = colorObj ? `màu "${colorObj.name}"` : 'sản phẩm này';
            fallbackNoticeEl.textContent = `Ảnh của ${label} chưa tải được. Bạn thử tải lại trang nhé.`;
            fallbackNoticeEl.classList.remove('d-none');
        }

        if (mainImgEl) {
            mainImgEl.addEventListener('error', () => {
                if (mainImgEl.dataset.galleryFallbackApplied === '1') return;
                mainImgEl.dataset.galleryFallbackApplied = '1';
                mainImgEl.src = PLACEHOLDER;
                showImageLoadError(findColorById(activeColorId));
            });
        }

        function changeMainImage(imageUrl, thumbEl) {
            if (mainImgEl) {
                const next = new URL(imageUrl || PLACEHOLDER, location.href).href;
                const turn = ++swapTurn;
                const preload = new Image();
                preload.src = next;
                // Giữ ảnh cũ tới khi ảnh mới giải mã xong; ảnh lỗi vẫn gán vào để sự kiện error xử lý
                preload.decode().catch(() => {}).then(() => {
                    if (turn !== swapTurn || mainImgEl.src === next) return;
                    if (!reducedMotion.matches) {
                        const old = mainImgEl.cloneNode();
                        old.removeAttribute('id');
                        old.alt = '';
                        old.className = 'is-leaving';
                        old.addEventListener('animationend', () => old.remove());
                        mainImgEl.after(old);
                    }
                    mainImgEl.dataset.fb = '';
                    mainImgEl.dataset.galleryFallbackApplied = '0';
                    mainImgEl.src = next;
                });
            }
            if (thumbsEl) {
                thumbsEl.querySelectorAll('.detail-thumb').forEach(t => t.classList.remove('active'));
                if (thumbEl) thumbEl.classList.add('active');
            }
        }

        function renderProductGallery(images, colorObj) {
            const list = (images && images.length)
                ? images
                : [{ id: null, url: media.fallbackImageUrl || PLACEHOLDER, sortOrder: 0, primary: true }];
            const primary = list.find(i => i.primary) || list[0];

            // Xóa hoàn toàn thumbnail của màu cũ và thay bằng bộ ảnh của màu mới
            if (thumbsEl) {
                thumbsEl.innerHTML = '';
                list.forEach((img, idx) => {
                    // Ảnh lỗi do app.js tự thay bằng ảnh dự phòng
                    const el = document.createElement('button');
                    el.type = 'button';
                    el.className = 'detail-thumb' + (img === primary ? ' active' : '');
                    el.setAttribute('aria-label', colorObj ? `Màu ${colorObj.name}, ảnh ${idx + 1}` : `Ảnh ${idx + 1}`);
                    const pic = document.createElement('img');
                    pic.src = img.url || PLACEHOLDER;
                    pic.alt = '';
                    el.appendChild(pic);
                    el.addEventListener('click', () => changeMainImage(pic.src, el));
                    thumbsEl.appendChild(el);
                });
            }
            changeMainImage(primary.url, thumbsEl ? thumbsEl.querySelector('.detail-thumb.active') : null);

            if (fallbackNoticeEl) {
                if (colorObj && colorObj.usingFallback) {
                    fallbackNoticeEl.innerHTML = '';
                    const msg = document.createElement('span');
                    msg.textContent = `Màu ${colorObj.name.toLowerCase()} chưa có ảnh riêng, đây là ảnh chung của sản phẩm. `;
                    fallbackNoticeEl.appendChild(msg);
                    const adminBase = fallbackNoticeEl.dataset.adminEditUrl;
                    if (adminBase) {
                        const link = document.createElement('a');
                        link.href = `${adminBase}#color-${colorObj.id}`;
                        link.textContent = 'Thêm ảnh cho màu này';
                        fallbackNoticeEl.appendChild(link);
                    }
                    fallbackNoticeEl.classList.remove('d-none');
                } else {
                    fallbackNoticeEl.textContent = '';
                    fallbackNoticeEl.classList.add('d-none');
                }
            }
        }

        function renderColorOptions(colors) {
            if (!colorGroupEl) return;
            colorGroupEl.innerHTML = '';
            colors.forEach((c, idx) => {
                const input = document.createElement('input');
                input.type = 'radio';
                input.className = 'btn-check';
                input.name = 'optColor';
                input.id = 'col-' + idx;
                input.value = String(c.id);
                input.dataset.colorCode = c.code;
                input.dataset.colorName = c.name;
                input.autocomplete = 'off';
                input.addEventListener('change', () => selectProductColor(c.id, true));

                const label = document.createElement('label');
                label.className = c.hexCode ? 'color-option' : 'pill';
                label.htmlFor = input.id;
                label.title = c.name;

                if (c.hexCode) {
                    const dot = document.createElement('span');
                    dot.className = 'color-swatch-dot';
                    dot.style.backgroundColor = c.hexCode;
                    label.appendChild(dot);
                }
                const text = document.createElement('span');
                if (c.hexCode) text.className = 'visually-hidden';
                text.textContent = c.name;
                label.appendChild(text);

                colorGroupEl.appendChild(input);
                colorGroupEl.appendChild(label);
            });
        }

        function selectedSize() {
            return sizeInputs.find(i => i.checked)?.value || null;
        }

        function selectedBranch() {
            return branchInputs.find(i => i.checked)?.value || null;
        }

        function findVariant(colorObj, size) {
            if (!colorObj || !size) return null;
            return variants.find(v =>
                (v.colorId != null ? String(v.colorId) === String(colorObj.id) : v.color === colorObj.name)
                && v.size === size
            ) || null;
        }

        let sizeClearedNotice = null;

        function updateStockAvailability(colorObj) {
            sizeClearedNotice = null;
            const prevSize = selectedSize();
            // Cập nhật trạng thái kích cỡ khả dụng theo màu đang chọn
            sizeInputs.forEach(s => {
                if (!colorObj) {
                    s.disabled = false;
                    return;
                }
                const match = findVariant(colorObj, s.value);
                s.disabled = !match || match.total <= 0;
                if (s.disabled && s.checked) {
                    s.checked = false;
                    sizeClearedNotice = `Size ${prevSize} đã hết ở màu ${colorObj.name}. Vui lòng chọn size khác.`;
                }
            });

            // Chỉ tự động chọn size đầu tiên khi mới vào trang (chưa có size trước đó); nếu size cũ hết ở màu mới thì yêu cầu chọn size khác
            if (colorObj && !selectedSize() && !sizeClearedNotice) {
                const firstAvailSize = sizeInputs.find(s => !s.disabled);
                if (firstAvailSize) firstAvailSize.checked = true;
            }
        }

        function validateSelectedVariant() {
            const colorObj = findColorById(activeColorId);
            const v = findVariant(colorObj, selectedSize());

            document.querySelectorAll('[data-branch-qty]').forEach(span => {
                const bid = span.dataset.branchQty;
                if (!v) {
                    span.textContent = '';
                    span.className = 'small fw-semibold text-muted branch-qty';
                    return;
                }
                const qty = (v.stockByBranch && v.stockByBranch[bid]) || 0;
                span.textContent = qty > 0 ? `Còn ${qty}` : 'Hết hàng';
                span.className = 'small fw-semibold branch-qty ' + (qty > 0 ? 'text-accent' : 'text-danger');
            });

            if (!v || v.total <= 0) {
                if (variantIdEl) variantIdEl.value = '';
                if (branchIdEl) branchIdEl.value = '';
                if (btnAdd) btnAdd.disabled = true;
                if (btnBuy) btnBuy.disabled = true;
                if (statusEl) {
                    const anyAvailForColor = sizeInputs.some(s => !s.disabled);
                    if (colorObj && !anyAvailForColor) {
                        statusEl.textContent = `Màu ${colorObj.name} hiện đang hết hàng ở tất cả chi nhánh`;
                        statusEl.classList.add('text-danger');
                    } else if (sizeClearedNotice) {
                        statusEl.textContent = sizeClearedNotice;
                        statusEl.classList.add('text-danger');
                    } else {
                        statusEl.textContent = v
                            ? 'Size này đang hết ở tất cả chi nhánh'
                            : 'Chọn màu và size để xem còn hàng không';
                        statusEl.classList.toggle('text-danger', !!v);
                    }
                }
                return null;
            }
            sizeClearedNotice = null;

            let bid = selectedBranch();
            let branchQty = bid ? ((v.stockByBranch && v.stockByBranch[bid]) || 0) : 0;
            if (!bid || branchQty <= 0) {
                let bestId = null, bestQty = 0;
                for (const [k, q] of Object.entries(v.stockByBranch || {})) {
                    if (q > bestQty) { bestQty = q; bestId = k; }
                }
                if (bestId) {
                    bid = bestId;
                    branchQty = bestQty;
                    const radio = branchInputs.find(r => r.value === String(bestId));
                    if (radio) radio.checked = true;
                }
            }
            if (variantIdEl) variantIdEl.value = v.id;
            if (branchIdEl) branchIdEl.value = bid || '';
            if (qtyInput) {
                qtyInput.max = Math.min(99, branchQty);
                if (Number(qtyInput.value) > branchQty) qtyInput.value = Math.max(1, branchQty);
            }
            if (statusEl) {
                // Chỉ nhắc sắp hết khi tồn kho thật còn từ 5 trở xuống
                statusEl.textContent = branchQty <= 5 ? `Chỉ còn ${branchQty} sản phẩm ở chi nhánh này` : `Còn ${branchQty} sản phẩm ở chi nhánh này`;
                statusEl.classList.toggle('text-danger', branchQty <= 5);
            }
            if (btnAdd) btnAdd.disabled = branchQty <= 0;
            if (btnBuy) btnBuy.disabled = branchQty <= 0;
            return v;
        }

        function updateSelectedVariant() {
            const colorObj = findColorById(activeColorId);
            updateStockAvailability(colorObj);
            return validateSelectedVariant();
        }

        function selectProductColor(colorId, syncUrl = false) {
            const colorObj = findColorById(colorId);
            if (!colorObj) return;
            activeColorId = colorObj.id;

            // Đánh dấu nút màu đang chọn
            const radio = colorGroupEl?.querySelector(`input[name="optColor"][value="${colorObj.id}"]`);
            if (radio) radio.checked = true;

            if (colorNameEl) {
                colorNameEl.textContent = colorObj.name;
            }

            // Cập nhật bộ ảnh (ảnh lớn + danh sách thumbnail mới)
            const imgs = getImagesByColor(colorObj.id);
            renderProductGallery(imgs, colorObj);

            // Đồng bộ biến thể, size, tồn kho chi nhánh và nút thêm giỏ hàng
            updateSelectedVariant();
            if (syncUrl) syncSelectionToUrl();
        }

        // Lưu màu và size vào URL: tải lại, chia sẻ hay đăng nhập xong vẫn đúng lựa chọn
        function syncSelectionToUrl() {
            const url = new URL(location.href);
            const code = findColorById(activeColorId)?.code;
            if (code) url.searchParams.set('color', code);
            if (selectedSize()) url.searchParams.set('size', selectedSize());
            window.history.replaceState({}, '', url);
            syncLoginLink();
        }

        function syncLoginLink() {
            if (loginLinkEl) loginLinkEl.href = '/auth/login?next=' + encodeURIComponent(location.pathname + location.search);
        }

        // Khởi tạo
        const colors = loadProductColors();
        renderColorOptions(colors);
        // Tải trước ảnh chính của từng màu để lần bấm đầu tiên không phải chờ
        window.addEventListener('load', () => colors.forEach(c => { new Image().src = getImagesByColor(c.id)[0].url; }));

        const urlSize = new URLSearchParams(location.search).get('size');
        sizeInputs.forEach(i => {
            i.checked = i.value === urlSize;
            i.addEventListener('change', () => { validateSelectedVariant(); syncSelectionToUrl(); });
        });
        syncLoginLink();
        branchInputs.forEach(i => i.addEventListener('change', validateSelectedVariant));

        document.getElementById('qtyMinus')?.addEventListener('click', () => {
            qtyInput.value = Math.max(1, Number(qtyInput.value || 1) - 1);
        });
        document.getElementById('qtyPlus')?.addEventListener('click', () => {
            const max = Number(qtyInput.max || 99);
            qtyInput.value = Math.min(max, Number(qtyInput.value || 1) + 1);
        });

        // Chọn màu ban đầu: ưu tiên ?color= trên URL -> màu đầu tiên còn hàng -> màu đầu tiên
        let startColor = findColorByCode(initialColorCode);
        if (!startColor) {
            const firstInStockVariant = variants.find(v => v.total > 0);
            if (firstInStockVariant) {
                startColor = findColorById(firstInStockVariant.colorId) || findColorByCode(firstInStockVariant.color);
            }
        }
        if (!startColor && colors.length > 0) {
            startColor = colors[0];
        }
        if (startColor) {
            selectProductColor(startColor.id, false);
        } else {
            renderProductGallery(getImagesByColor(null), null);
            validateSelectedVariant();
        }

        return {
            loadProductColors,
            getImagesByColor,
            selectProductColor,
            renderProductGallery,
            changeMainImage,
            renderColorOptions,
            updateSelectedVariant,
            updateStockAvailability,
            validateSelectedVariant
        };
    }

    window.FCProductColorGallery = { init: createProductColorController };
})();
