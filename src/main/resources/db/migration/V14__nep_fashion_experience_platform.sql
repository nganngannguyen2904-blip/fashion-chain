-- V14: NẾP Fashion Experience Platform
-- Outfit Studio, My Wardrobe, Stylist Booking, Fit Feedback & Size Preferences,
-- NẾP Circle Loyalty, Refer & Reward, Smart Discovery History, Care Passport, Gift Mode, Product Q&A

-- 1. My Wardrobe (Tủ đồ cá nhân từ đơn hàng hoàn thành)
CREATE TABLE wardrobe_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    order_item_id BIGINT NOT NULL,
    product_id BIGINT NULL,
    variant_id BIGINT NULL,
    product_name VARCHAR(200) NOT NULL,
    category_name VARCHAR(100) NULL,
    color VARCHAR(40) NOT NULL,
    size VARCHAR(20) NOT NULL,
    image_url VARCHAR(500) NULL,
    purchased_at DATETIME NOT NULL,
    favorite BOOLEAN NOT NULL DEFAULT FALSE,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    returned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_wardrobe_user_order_item UNIQUE (user_id, order_item_id),
    CONSTRAINT fk_wardrobe_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_wardrobe_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_wardrobe_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL,
    CONSTRAINT fk_wardrobe_variant FOREIGN KEY (variant_id) REFERENCES product_variants(id) ON DELETE SET NULL
);
CREATE INDEX idx_wardrobe_user ON wardrobe_items(user_id, hidden, returned);

-- 2. Outfit Studio (Không gian phối đồ cá nhân)
CREATE TABLE customer_outfits (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_outfit_user FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE INDEX idx_outfit_user ON customer_outfits(user_id);

CREATE TABLE customer_outfit_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    outfit_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    variant_id BIGINT NULL,
    wardrobe_item_id BIGINT NULL,
    slot_label VARCHAR(40) NOT NULL DEFAULT 'ITEM',
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_outfit_item_outfit FOREIGN KEY (outfit_id) REFERENCES customer_outfits(id) ON DELETE CASCADE,
    CONSTRAINT fk_outfit_item_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_outfit_item_variant FOREIGN KEY (variant_id) REFERENCES product_variants(id) ON DELETE SET NULL,
    CONSTRAINT fk_outfit_item_wardrobe FOREIGN KEY (wardrobe_item_id) REFERENCES wardrobe_items(id) ON DELETE SET NULL
);
CREATE INDEX idx_outfit_items_outfit ON customer_outfit_items(outfit_id);

-- 3. NẾP Stylist (Đặt lịch tư vấn tại 7 chi nhánh)
CREATE TABLE stylist_appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(24) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    staff_id BIGINT NULL,
    appointment_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    product_id BIGINT NULL,
    notes VARCHAR(600) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    staff_notes VARCHAR(600) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_stylist_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_stylist_branch FOREIGN KEY (branch_id) REFERENCES store_branches(id),
    CONSTRAINT fk_stylist_staff FOREIGN KEY (staff_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_stylist_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL
);
CREATE INDEX idx_stylist_branch_date ON stylist_appointments(branch_id, appointment_date, time_slot);
CREATE INDEX idx_stylist_user ON stylist_appointments(user_id);

-- 4. NẾP Fit Guide (Phản hồi form dáng & Lưu size cá nhân)
CREATE TABLE product_fit_feedbacks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    fit_rating VARCHAR(20) NOT NULL,
    note VARCHAR(400) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_fit_feedback UNIQUE (product_id, user_id, order_id),
    CONSTRAINT fk_fit_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_fit_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_fit_order FOREIGN KEY (order_id) REFERENCES orders(id)
);
CREATE INDEX idx_fit_product ON product_fit_feedbacks(product_id);

CREATE TABLE customer_size_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category_group VARCHAR(40) NOT NULL,
    preferred_size VARCHAR(20) NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_size_pref UNIQUE (user_id, category_group),
    CONSTRAINT fk_size_pref_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 5. NẾP Circle (Chương trình thành viên & Tích điểm)
CREATE TABLE loyalty_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    tier VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    points_balance INT NOT NULL DEFAULT 0,
    lifetime_points INT NOT NULL DEFAULT 0,
    personalization_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_loyalty_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE loyalty_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    points_delta INT NOT NULL,
    type VARCHAR(30) NOT NULL,
    reason VARCHAR(300) NOT NULL,
    order_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_loyalty_tx_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_loyalty_tx_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL
);
CREATE INDEX idx_loyalty_tx_user ON loyalty_transactions(user_id, created_at);

-- 6. NẾP Refer & Reward (Giới thiệu bạn bè)
CREATE TABLE referral_codes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    code VARCHAR(24) NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ref_code_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE referral_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    referrer_id BIGINT NOT NULL,
    referee_id BIGINT NOT NULL UNIQUE,
    referral_code VARCHAR(24) NOT NULL,
    qualifying_order_id BIGINT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reward_points INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    rewarded_at DATETIME NULL,
    CONSTRAINT fk_ref_tx_referrer FOREIGN KEY (referrer_id) REFERENCES users(id),
    CONSTRAINT fk_ref_tx_referee FOREIGN KEY (referee_id) REFERENCES users(id),
    CONSTRAINT fk_ref_tx_order FOREIGN KEY (qualifying_order_id) REFERENCES orders(id) ON DELETE SET NULL
);
CREATE INDEX idx_ref_tx_referrer ON referral_transactions(referrer_id);

-- 7. Smart Discovery Search History
CREATE TABLE customer_search_histories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    keyword VARCHAR(120) NULL,
    occasion VARCHAR(40) NULL,
    style VARCHAR(40) NULL,
    color VARCHAR(40) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_search_hist_user FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE INDEX idx_search_hist_user ON customer_search_histories(user_id, created_at);

-- 8. NẾP Care Passport (Hồ sơ chăm sóc sản phẩm + snapshot lúc mua)
CREATE TABLE product_care_guides (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL UNIQUE,
    composition VARCHAR(300) NULL,
    washing_guide VARCHAR(400) NULL,
    drying_guide VARCHAR(400) NULL,
    ironing_guide VARCHAR(400) NULL,
    storage_guide VARCHAR(400) NULL,
    usage_notes VARCHAR(400) NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_care_guide_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

ALTER TABLE order_items ADD COLUMN care_snapshot VARCHAR(1500) NULL;

-- 9. NẾP Gift Mode (Chế độ mua làm quà tặng trên đơn hàng)
ALTER TABLE orders ADD COLUMN is_gift BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE orders ADD COLUMN gift_recipient_name VARCHAR(120) NULL;
ALTER TABLE orders ADD COLUMN gift_recipient_phone VARCHAR(20) NULL;
ALTER TABLE orders ADD COLUMN gift_message VARCHAR(500) NULL;
ALTER TABLE orders ADD COLUMN gift_wrap BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE orders ADD COLUMN gift_wrap_fee DECIMAL(12,0) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN hide_price_on_slip BOOLEAN NOT NULL DEFAULT FALSE;

-- 10. Product Q&A (Hỏi đáp sản phẩm)
CREATE TABLE product_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    question VARCHAR(600) NOT NULL,
    answer VARCHAR(1000) NULL,
    answered_by_id BIGINT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    answered_at DATETIME NULL,
    CONSTRAINT fk_qa_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_qa_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_qa_answered_by FOREIGN KEY (answered_by_id) REFERENCES users(id) ON DELETE SET NULL
);
CREATE INDEX idx_qa_product_status ON product_questions(product_id, status);
