-- ============================================================================
-- NẾP Fashion Chain - Microsoft SQL Server (T-SQL) Schema Script
-- Chuẩn NVARCHAR / IDENTITY / BIT / DATETIME2 (hỗ trợ đầy đủ tiếng Việt UTF-16)
-- Hướng dẫn chạy trong SSMS:
--   1. Tạo database: CREATE DATABASE fashion_chain;
--   2. Chọn database fashion_chain rồi chạy toàn bộ script này.
-- ============================================================================

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

IF OBJECT_ID(N'dbo.[branch_inventory]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[branch_inventory] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [low_stock_alerted] BIT NOT NULL,
    [low_stock_threshold] INT NOT NULL,
    [quantity] INT NOT NULL,
    [reserved_quantity] INT NOT NULL,
    [branch_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    CONSTRAINT [PK_branch_inventory] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[campaigns]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[campaigns] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [banner_public_id] NVARCHAR(255) NULL,
    [banner_url] NVARCHAR(500) NULL,
    [campaign_type] NVARCHAR(30) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [cta_label] NVARCHAR(80) NULL,
    [cta_url] NVARCHAR(300) NULL,
    [description] NVARCHAR(1000) NULL,
    [display_order] INT NOT NULL,
    [end_date] DATETIME2 NULL,
    [poster_public_id] NVARCHAR(255) NULL,
    [poster_url] NVARCHAR(500) NULL,
    [secondary_cta_label] NVARCHAR(80) NULL,
    [secondary_cta_url] NVARCHAR(300) NULL,
    [start_date] DATETIME2 NULL,
    [subtitle] NVARCHAR(255) NULL,
    [title] NVARCHAR(200) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [video_public_id] NVARCHAR(255) NULL,
    [video_url] NVARCHAR(500) NULL,
    CONSTRAINT [PK_campaigns] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[cart_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[cart_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [quantity] INT NOT NULL,
    [branch_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    CONSTRAINT [PK_cart_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[categories]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[categories] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [description] NVARCHAR(500) NULL,
    [name] NVARCHAR(100) NOT NULL,
    [slug] NVARCHAR(120) NOT NULL,
    CONSTRAINT [PK_categories] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[chat_messages]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[chat_messages] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [content] NVARCHAR(1000) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [is_read] BIT NOT NULL,
    [customer_id] BIGINT NOT NULL,
    [sender_id] BIGINT NOT NULL,
    CONSTRAINT [PK_chat_messages] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[customer_outfit_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[customer_outfit_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [slot_label] NVARCHAR(40) NOT NULL,
    [sort_order] INT NOT NULL,
    [outfit_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [variant_id] BIGINT NULL,
    [wardrobe_item_id] BIGINT NULL,
    CONSTRAINT [PK_customer_outfit_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[customer_outfits]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[customer_outfits] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(500) NULL,
    [name] NVARCHAR(120) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_customer_outfits] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[customer_search_histories]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[customer_search_histories] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [color] NVARCHAR(40) NULL,
    [created_at] DATETIME2 NOT NULL,
    [keyword] NVARCHAR(120) NULL,
    [occasion] NVARCHAR(40) NULL,
    [style] NVARCHAR(40) NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_customer_search_histories] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[customer_size_preferences]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[customer_size_preferences] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [category_group] NVARCHAR(40) NOT NULL,
    [preferred_size] NVARCHAR(20) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_customer_size_preferences] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[inventory_transactions]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[inventory_transactions] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [code] NVARCHAR(32) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [quantity_after] INT NOT NULL,
    [quantity_before] INT NOT NULL,
    [quantity_change] INT NOT NULL,
    [reason] NVARCHAR(255) NULL,
    [reference_id] BIGINT NULL,
    [reference_type] NVARCHAR(30) NULL,
    [type] NVARCHAR(25) NOT NULL,
    [actor_id] BIGINT NULL,
    [branch_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    CONSTRAINT [PK_inventory_transactions] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[lookbook_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[lookbook_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [hotspot_x] INT NOT NULL,
    [hotspot_y] INT NOT NULL,
    [sort_order] INT NOT NULL,
    [styling_note] NVARCHAR(255) NULL,
    [lookbook_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    CONSTRAINT [PK_lookbook_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[lookbooks]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[lookbooks] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [cover_image_public_id] NVARCHAR(255) NULL,
    [cover_image_url] NVARCHAR(500) NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(1500) NULL,
    [display_order] INT NOT NULL,
    [end_date] DATETIME2 NULL,
    [gallery_images] NVARCHAR(MAX) NULL,
    [season] NVARCHAR(80) NULL,
    [slug] NVARCHAR(220) NOT NULL,
    [start_date] DATETIME2 NULL,
    [subtitle] NVARCHAR(255) NULL,
    [title] NVARCHAR(200) NOT NULL,
    CONSTRAINT [PK_lookbooks] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[loyalty_accounts]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[loyalty_accounts] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [lifetime_points] INT NOT NULL,
    [personalization_enabled] BIT NOT NULL,
    [points_balance] INT NOT NULL,
    [tier] NVARCHAR(20) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_loyalty_accounts] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[loyalty_transactions]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[loyalty_transactions] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [points_delta] INT NOT NULL,
    [reason] NVARCHAR(300) NOT NULL,
    [type] NVARCHAR(30) NOT NULL,
    [order_id] BIGINT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_loyalty_transactions] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[newsletter_subscribers]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[newsletter_subscribers] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [email] NVARCHAR(160) NOT NULL,
    [subscribed_at] DATETIME2 NOT NULL,
    CONSTRAINT [PK_newsletter_subscribers] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[notifications]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[notifications] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [link] NVARCHAR(255) NULL,
    [message] NVARCHAR(255) NOT NULL,
    [is_read] BIT NOT NULL,
    [type] NVARCHAR(30) NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_notifications] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[order_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[order_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [care_snapshot] NVARCHAR(1500) NULL,
    [color] NVARCHAR(30) NOT NULL,
    [image_url] NVARCHAR(500) NULL,
    [product_name] NVARCHAR(200) NOT NULL,
    [quantity] INT NOT NULL,
    [size] NVARCHAR(10) NOT NULL,
    [sku] NVARCHAR(64) NULL,
    [unit_price] NUMERIC(12,0) NOT NULL,
    [order_id] BIGINT NOT NULL,
    [variant_id] BIGINT NULL,
    CONSTRAINT [PK_order_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[order_status_history]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[order_status_history] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [new_status] NVARCHAR(20) NOT NULL,
    [note] NVARCHAR(500) NULL,
    [old_status] NVARCHAR(20) NULL,
    [changed_by_id] BIGINT NULL,
    [order_id] BIGINT NOT NULL,
    CONSTRAINT [PK_order_status_history] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[orders]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[orders] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [code] NVARCHAR(20) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [delivery_method] NVARCHAR(20) NOT NULL,
    [discount_amount] NUMERIC(12,0) NOT NULL,
    [is_gift] BIT NOT NULL,
    [gift_message] NVARCHAR(500) NULL,
    [gift_recipient_name] NVARCHAR(120) NULL,
    [gift_recipient_phone] NVARCHAR(20) NULL,
    [gift_wrap] BIT NOT NULL,
    [gift_wrap_fee] NUMERIC(12,0) NOT NULL,
    [hide_price_on_slip] BIT NOT NULL,
    [note] NVARCHAR(500) NULL,
    [payment_method] NVARCHAR(20) NOT NULL,
    [payment_status] NVARCHAR(20) NOT NULL,
    [ship_address] NVARCHAR(255) NOT NULL,
    [ship_name] NVARCHAR(100) NOT NULL,
    [ship_phone] NVARCHAR(20) NOT NULL,
    [shipping_fee] NUMERIC(12,0) NOT NULL,
    [status] NVARCHAR(20) NOT NULL,
    [total] NUMERIC(12,0) NOT NULL,
    [tracking_code] NVARCHAR(60) NULL,
    [voucher_code] NVARCHAR(50) NULL,
    [branch_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_orders] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[password_reset_tokens]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[password_reset_tokens] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [expires_at] DATETIME2 NOT NULL,
    [token_hash] NVARCHAR(100) NOT NULL,
    [used] BIT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_password_reset_tokens] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[payments]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[payments] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [amount] NUMERIC(12,0) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [gateway_transaction_no] NVARCHAR(100) NULL,
    [note] NVARCHAR(500) NULL,
    [paid_at] DATETIME2 NULL,
    [provider] NVARCHAR(20) NOT NULL,
    [response_code] NVARCHAR(20) NULL,
    [status] NVARCHAR(20) NOT NULL,
    [transaction_ref] NVARCHAR(64) NOT NULL,
    [order_id] BIGINT NOT NULL,
    CONSTRAINT [PK_payments] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_care_guides]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_care_guides] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [composition] NVARCHAR(300) NULL,
    [drying_guide] NVARCHAR(400) NULL,
    [ironing_guide] NVARCHAR(400) NULL,
    [storage_guide] NVARCHAR(400) NULL,
    [updated_at] DATETIME2 NOT NULL,
    [usage_notes] NVARCHAR(400) NULL,
    [washing_guide] NVARCHAR(400) NULL,
    [product_id] BIGINT NOT NULL,
    CONSTRAINT [PK_product_care_guides] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_colors]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_colors] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [color_code] NVARCHAR(60) NOT NULL,
    [display_name] NVARCHAR(50) NOT NULL,
    [hex_code] NVARCHAR(16) NULL,
    [sort_order] INT NOT NULL,
    [product_id] BIGINT NOT NULL,
    CONSTRAINT [PK_product_colors] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_fit_feedbacks]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_fit_feedbacks] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [fit_rating] NVARCHAR(20) NOT NULL,
    [note] NVARCHAR(400) NULL,
    [order_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_product_fit_feedbacks] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_images]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_images] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [color] NVARCHAR(30) NULL,
    [image_url] NVARCHAR(500) NOT NULL,
    [is_primary] BIT NOT NULL,
    [public_id] NVARCHAR(255) NULL,
    [sort_order] INT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [product_color_id] BIGINT NULL,
    CONSTRAINT [PK_product_images] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_questions]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_questions] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [answer] NVARCHAR(1000) NULL,
    [answered_at] DATETIME2 NULL,
    [created_at] DATETIME2 NOT NULL,
    [question] NVARCHAR(600) NOT NULL,
    [status] NVARCHAR(20) NOT NULL,
    [answered_by_id] BIGINT NULL,
    [product_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_product_questions] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[product_variants]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[product_variants] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [color] NVARCHAR(30) NOT NULL,
    [size] NVARCHAR(10) NOT NULL,
    [sku] NVARCHAR(50) NOT NULL,
    [product_id] BIGINT NOT NULL,
    [product_color_id] BIGINT NULL,
    CONSTRAINT [PK_product_variants] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[products]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[products] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(2000) NULL,
    [featured] BIT NOT NULL,
    [gender] NVARCHAR(16) NOT NULL,
    [image_public_id] NVARCHAR(255) NULL,
    [image_url] NVARCHAR(500) NULL,
    [material] NVARCHAR(200) NULL,
    [name] NVARCHAR(200) NOT NULL,
    [original_price] NUMERIC(12,0) NULL,
    [price] NUMERIC(12,0) NOT NULL,
    [size_guide_type] NVARCHAR(20) NOT NULL,
    [slug] NVARCHAR(220) NOT NULL,
    [style] NVARCHAR(20) NOT NULL,
    [category_id] BIGINT NOT NULL,
    CONSTRAINT [PK_products] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[referral_codes]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[referral_codes] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [code] NVARCHAR(24) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_referral_codes] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[referral_transactions]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[referral_transactions] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [referral_code] NVARCHAR(24) NOT NULL,
    [reward_points] INT NOT NULL,
    [rewarded_at] DATETIME2 NULL,
    [status] NVARCHAR(20) NOT NULL,
    [qualifying_order_id] BIGINT NULL,
    [referee_id] BIGINT NOT NULL,
    [referrer_id] BIGINT NOT NULL,
    CONSTRAINT [PK_referral_transactions] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[refresh_tokens]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[refresh_tokens] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [expires_at] DATETIME2 NOT NULL,
    [revoked] BIT NOT NULL,
    [token] NVARCHAR(100) NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_refresh_tokens] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[regions]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[regions] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(500) NULL,
    [display_order] INT NOT NULL,
    [region_code] NVARCHAR(32) NOT NULL,
    [region_name] NVARCHAR(100) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    CONSTRAINT [PK_regions] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[return_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[return_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [quantity] INT NOT NULL,
    [order_item_id] BIGINT NOT NULL,
    [return_request_id] BIGINT NOT NULL,
    CONSTRAINT [PK_return_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[return_requests]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[return_requests] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [admin_note] NVARCHAR(500) NULL,
    [code] NVARCHAR(32) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(1000) NULL,
    [proof_image_public_id] NVARCHAR(255) NULL,
    [proof_image_url] NVARCHAR(500) NULL,
    [reason] NVARCHAR(100) NOT NULL,
    [refund_amount] NUMERIC(12,0) NOT NULL,
    [restocked] BIT NOT NULL,
    [status] NVARCHAR(20) NOT NULL,
    [type] NVARCHAR(20) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [branch_id] BIGINT NOT NULL,
    [handled_by_id] BIGINT NULL,
    [order_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_return_requests] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[reviews]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[reviews] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [admin_reply] NVARCHAR(1000) NULL,
    [comment] NVARCHAR(2000) NULL,
    [created_at] DATETIME2 NOT NULL,
    [image_public_id] NVARCHAR(255) NULL,
    [image_url] NVARCHAR(500) NULL,
    [rating] INT NOT NULL,
    [replied_at] DATETIME2 NULL,
    [status] NVARCHAR(20) NOT NULL,
    [order_id] BIGINT NOT NULL,
    [product_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_reviews] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[stock_transfer_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[stock_transfer_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [quantity] INT NOT NULL,
    [received_quantity] INT NULL,
    [transfer_id] BIGINT NOT NULL,
    [variant_id] BIGINT NOT NULL,
    CONSTRAINT [PK_stock_transfer_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[stock_transfers]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[stock_transfers] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [code] NVARCHAR(32) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [discrepancy_note] NVARCHAR(500) NULL,
    [dispatched_at] DATETIME2 NULL,
    [estimated_cost] NUMERIC(12,0) NULL,
    [estimated_distance_km] NUMERIC(8,2) NULL,
    [estimated_transit_minutes] INT NULL,
    [exception_reason] NVARCHAR(500) NULL,
    [note] NVARCHAR(500) NULL,
    [received_at] DATETIME2 NULL,
    [special_approval_required] BIT NOT NULL,
    [status] NVARCHAR(20) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [version] BIGINT NOT NULL,
    [approved_by_id] BIGINT NULL,
    [created_by_id] BIGINT NOT NULL,
    [dispatched_by_id] BIGINT NULL,
    [received_by_id] BIGINT NULL,
    [related_order_id] BIGINT NULL,
    [source_branch_id] BIGINT NOT NULL,
    [target_branch_id] BIGINT NOT NULL,
    CONSTRAINT [PK_stock_transfers] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[store_branches]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[store_branches] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [address] NVARCHAR(255) NOT NULL,
    [branch_code] NVARCHAR(32) NULL,
    [city] NVARCHAR(100) NULL,
    [demo_location] BIT NOT NULL,
    [email] NVARCHAR(100) NULL,
    [fulfillment_zone] NVARCHAR(64) NULL,
    [image_url] NVARCHAR(500) NULL,
    [latitude] NUMERIC(10,7) NULL,
    [longitude] NUMERIC(10,7) NULL,
    [manager_name] NVARCHAR(100) NULL,
    [name] NVARCHAR(100) NOT NULL,
    [opening_hours] NVARCHAR(100) NULL,
    [phone] NVARCHAR(20) NULL,
    [transfer_enabled] BIT NOT NULL,
    [ward] NVARCHAR(100) NULL,
    [region_id] BIGINT NULL,
    CONSTRAINT [PK_store_branches] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[stylist_appointments]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[stylist_appointments] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [appointment_date] DATE NOT NULL,
    [code] NVARCHAR(24) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [notes] NVARCHAR(600) NULL,
    [staff_notes] NVARCHAR(600) NULL,
    [status] NVARCHAR(20) NOT NULL,
    [time_slot] NVARCHAR(20) NOT NULL,
    [topic] NVARCHAR(120) NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    [branch_id] BIGINT NOT NULL,
    [product_id] BIGINT NULL,
    [staff_id] BIGINT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_stylist_appointments] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[transfer_policies]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[transfer_policies] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [allow_cross_region_exception] BIT NOT NULL,
    [avg_speed_kmh] NUMERIC(5,2) NOT NULL,
    [max_distance_km] NUMERIC(8,2) NOT NULL,
    [max_transfer_cost] NUMERIC(12,0) NOT NULL,
    [max_transit_minutes] INT NOT NULL,
    [require_same_zone] BIT NOT NULL,
    [updated_at] DATETIME2 NOT NULL,
    CONSTRAINT [PK_transfer_policies] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[user_addresses]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[user_addresses] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [address_line] NVARCHAR(255) NOT NULL,
    [city] NVARCHAR(100) NULL,
    [created_at] DATETIME2 NOT NULL,
    [is_default] BIT NOT NULL,
    [district] NVARCHAR(100) NULL,
    [phone] NVARCHAR(20) NOT NULL,
    [recipient_name] NVARCHAR(100) NOT NULL,
    [ward] NVARCHAR(100) NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_user_addresses] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[user_saved_vouchers]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[user_saved_vouchers] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [label] NVARCHAR(200) NULL,
    [saved_at] DATETIME2 NOT NULL,
    [voucher_code] NVARCHAR(40) NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_user_saved_vouchers] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[users]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[users] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [avatar_public_id] NVARCHAR(255) NULL,
    [avatar_url] NVARCHAR(500) NULL,
    [created_at] DATETIME2 NOT NULL,
    [email] NVARCHAR(100) NOT NULL,
    [enabled] BIT NOT NULL,
    [full_name] NVARCHAR(100) NOT NULL,
    [password_hash] NVARCHAR(100) NOT NULL,
    [phone] NVARCHAR(20) NULL,
    [role] NVARCHAR(20) NOT NULL,
    [branch_id] BIGINT NULL,
    [region_id] BIGINT NULL,
    CONSTRAINT [PK_users] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[voucher_usages]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[voucher_usages] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [discount_amount] NUMERIC(12,0) NOT NULL,
    [used_at] DATETIME2 NOT NULL,
    [order_id] BIGINT NULL,
    [user_id] BIGINT NOT NULL,
    [voucher_id] BIGINT NOT NULL,
    CONSTRAINT [PK_voucher_usages] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[vouchers]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[vouchers] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [active] BIT NOT NULL,
    [code] NVARCHAR(50) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [description] NVARCHAR(500) NULL,
    [discount_type] NVARCHAR(20) NOT NULL,
    [discount_value] NUMERIC(12,0) NOT NULL,
    [end_at] DATETIME2 NOT NULL,
    [max_discount] NUMERIC(12,0) NULL,
    [max_uses] INT NULL,
    [min_order_amount] NUMERIC(12,0) NOT NULL,
    [name] NVARCHAR(150) NOT NULL,
    [per_user_limit] INT NOT NULL,
    [scope_id] BIGINT NULL,
    [scope_type] NVARCHAR(20) NOT NULL,
    [start_at] DATETIME2 NOT NULL,
    [used_count] INT NOT NULL,
    CONSTRAINT [PK_vouchers] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[wardrobe_items]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[wardrobe_items] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [category_name] NVARCHAR(100) NULL,
    [color] NVARCHAR(40) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [favorite] BIT NOT NULL,
    [hidden] BIT NOT NULL,
    [image_url] NVARCHAR(500) NULL,
    [order_item_id] BIGINT NOT NULL,
    [product_name] NVARCHAR(200) NOT NULL,
    [purchased_at] DATETIME2 NOT NULL,
    [returned] BIT NOT NULL,
    [size] NVARCHAR(20) NOT NULL,
    [order_id] BIGINT NOT NULL,
    [product_id] BIGINT NULL,
    [user_id] BIGINT NOT NULL,
    [variant_id] BIGINT NULL,
    CONSTRAINT [PK_wardrobe_items] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

IF OBJECT_ID(N'dbo.[wishlists]', N'U') IS NULL
BEGIN
CREATE TABLE dbo.[wishlists] (
    [id] BIGINT IDENTITY(1,1) NOT NULL,
    [created_at] DATETIME2 NOT NULL,
    [product_id] BIGINT NOT NULL,
    [user_id] BIGINT NOT NULL,
    CONSTRAINT [PK_wishlists] PRIMARY KEY CLUSTERED ([id])
);
END;
GO

-- ============================================================================
-- Foreign Keys (Khóa ngoại)
-- ============================================================================

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKc48j58wh59j0aeq2pc8g6qhuc')
ALTER TABLE dbo.[branch_inventory] ADD CONSTRAINT [FKc48j58wh59j0aeq2pc8g6qhuc] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKhqe0bn312qqvrljy1ypqjq46j')
ALTER TABLE dbo.[branch_inventory] ADD CONSTRAINT [FKhqe0bn312qqvrljy1ypqjq46j] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK5yyw1o0dor9gmxfra1dqvn4qa')
ALTER TABLE dbo.[cart_items] ADD CONSTRAINT [FK5yyw1o0dor9gmxfra1dqvn4qa] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK709eickf3kc0dujx3ub9i7btf')
ALTER TABLE dbo.[cart_items] ADD CONSTRAINT [FK709eickf3kc0dujx3ub9i7btf] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKhb28fosne48t018a4k7jtlcfd')
ALTER TABLE dbo.[cart_items] ADD CONSTRAINT [FKhb28fosne48t018a4k7jtlcfd] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgiqeap8ays4lf684x7m0r2729')
ALTER TABLE dbo.[chat_messages] ADD CONSTRAINT [FKgiqeap8ays4lf684x7m0r2729] FOREIGN KEY ([sender_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKt5m8bnm9ieso8vbar2lgmo649')
ALTER TABLE dbo.[chat_messages] ADD CONSTRAINT [FKt5m8bnm9ieso8vbar2lgmo649] FOREIGN KEY ([customer_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK16v8thde3qw8h2vyv8i1yu2ys')
ALTER TABLE dbo.[customer_outfit_items] ADD CONSTRAINT [FK16v8thde3qw8h2vyv8i1yu2ys] FOREIGN KEY ([wardrobe_item_id]) REFERENCES dbo.[wardrobe_items] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6ca2jw5f3lbuqvwqc3mt8sw8w')
ALTER TABLE dbo.[customer_outfit_items] ADD CONSTRAINT [FK6ca2jw5f3lbuqvwqc3mt8sw8w] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKkluajcdfb2qdw2cm4jn67oibn')
ALTER TABLE dbo.[customer_outfit_items] ADD CONSTRAINT [FKkluajcdfb2qdw2cm4jn67oibn] FOREIGN KEY ([outfit_id]) REFERENCES dbo.[customer_outfits] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKo9iwhpj082p5rtkjoluq20q1q')
ALTER TABLE dbo.[customer_outfit_items] ADD CONSTRAINT [FKo9iwhpj082p5rtkjoluq20q1q] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKk1gx37k5kgvdtdlxglhim1qo4')
ALTER TABLE dbo.[customer_outfits] ADD CONSTRAINT [FKk1gx37k5kgvdtdlxglhim1qo4] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK1njy8h4gi101lbsf29w0mw9nx')
ALTER TABLE dbo.[customer_search_histories] ADD CONSTRAINT [FK1njy8h4gi101lbsf29w0mw9nx] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKkl2mj83vt0r7lj5yn4nh6fgjj')
ALTER TABLE dbo.[customer_size_preferences] ADD CONSTRAINT [FKkl2mj83vt0r7lj5yn4nh6fgjj] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK17ab4prpi5qj18se55ow08j2v')
ALTER TABLE dbo.[inventory_transactions] ADD CONSTRAINT [FK17ab4prpi5qj18se55ow08j2v] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK4vcm4y63d8mtf0xg5wdskmxxr')
ALTER TABLE dbo.[inventory_transactions] ADD CONSTRAINT [FK4vcm4y63d8mtf0xg5wdskmxxr] FOREIGN KEY ([actor_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKw2ymau4bkb32bmypse7kgw70')
ALTER TABLE dbo.[inventory_transactions] ADD CONSTRAINT [FKw2ymau4bkb32bmypse7kgw70] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKbmy159apkhtnscecyril73i0')
ALTER TABLE dbo.[lookbook_items] ADD CONSTRAINT [FKbmy159apkhtnscecyril73i0] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKha0jnvl8ww3jo5e5k8jw3ey9a')
ALTER TABLE dbo.[lookbook_items] ADD CONSTRAINT [FKha0jnvl8ww3jo5e5k8jw3ey9a] FOREIGN KEY ([lookbook_id]) REFERENCES dbo.[lookbooks] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKc3jfk2sj1t7ewn9un7nkr49m1')
ALTER TABLE dbo.[loyalty_accounts] ADD CONSTRAINT [FKc3jfk2sj1t7ewn9un7nkr49m1] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK52ee4932gargabsnvpqv9roio')
ALTER TABLE dbo.[loyalty_transactions] ADD CONSTRAINT [FK52ee4932gargabsnvpqv9roio] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6abe0rsidtoc0x44b02rwyl34')
ALTER TABLE dbo.[loyalty_transactions] ADD CONSTRAINT [FK6abe0rsidtoc0x44b02rwyl34] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK9y21adhxn0ayjhfocscqox7bh')
ALTER TABLE dbo.[notifications] ADD CONSTRAINT [FK9y21adhxn0ayjhfocscqox7bh] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKbioxgbv59vetrxe0ejfubep1w')
ALTER TABLE dbo.[order_items] ADD CONSTRAINT [FKbioxgbv59vetrxe0ejfubep1w] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKemq71edpbn9wsxnxncfn1algp')
ALTER TABLE dbo.[order_items] ADD CONSTRAINT [FKemq71edpbn9wsxnxncfn1algp] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6l5adf906vgul7mdk3o40392m')
ALTER TABLE dbo.[order_status_history] ADD CONSTRAINT [FK6l5adf906vgul7mdk3o40392m] FOREIGN KEY ([changed_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKnmcbg3mmbt8wfva97ra40nmp3')
ALTER TABLE dbo.[order_status_history] ADD CONSTRAINT [FKnmcbg3mmbt8wfva97ra40nmp3] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK32ql8ubntj5uh44ph9659tiih')
ALTER TABLE dbo.[orders] ADD CONSTRAINT [FK32ql8ubntj5uh44ph9659tiih] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK8kk8y7g12jnnga0yamwqcuak2')
ALTER TABLE dbo.[orders] ADD CONSTRAINT [FK8kk8y7g12jnnga0yamwqcuak2] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKk3ndxg5xp6v7wd4gjyusp15gq')
ALTER TABLE dbo.[password_reset_tokens] ADD CONSTRAINT [FKk3ndxg5xp6v7wd4gjyusp15gq] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK81gagumt0r8y3rmudcgpbk42l')
ALTER TABLE dbo.[payments] ADD CONSTRAINT [FK81gagumt0r8y3rmudcgpbk42l] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKik2uc3upq2ps78uem2xbacfar')
ALTER TABLE dbo.[product_care_guides] ADD CONSTRAINT [FKik2uc3upq2ps78uem2xbacfar] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKqhu7cqni31911lmvx4fqmiw65')
ALTER TABLE dbo.[product_colors] ADD CONSTRAINT [FKqhu7cqni31911lmvx4fqmiw65] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKe9siovx03ods1rhf6rivydi3d')
ALTER TABLE dbo.[product_fit_feedbacks] ADD CONSTRAINT [FKe9siovx03ods1rhf6rivydi3d] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKmikpdk02xjb2bf5m8lcaeoynu')
ALTER TABLE dbo.[product_fit_feedbacks] ADD CONSTRAINT [FKmikpdk02xjb2bf5m8lcaeoynu] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKnq3vjvv16bw3ccrgujca8nd3o')
ALTER TABLE dbo.[product_fit_feedbacks] ADD CONSTRAINT [FKnq3vjvv16bw3ccrgujca8nd3o] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6f1401hrbruwvawyqfowx3g25')
ALTER TABLE dbo.[product_images] ADD CONSTRAINT [FK6f1401hrbruwvawyqfowx3g25] FOREIGN KEY ([product_color_id]) REFERENCES dbo.[product_colors] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKqnq71xsohugpqwf3c9gxmsuy')
ALTER TABLE dbo.[product_images] ADD CONSTRAINT [FKqnq71xsohugpqwf3c9gxmsuy] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK2316nred1rnt8ho92toi8cr43')
ALTER TABLE dbo.[product_questions] ADD CONSTRAINT [FK2316nred1rnt8ho92toi8cr43] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6a2dr1vpm7dtolohd1ogi6nn7')
ALTER TABLE dbo.[product_questions] ADD CONSTRAINT [FK6a2dr1vpm7dtolohd1ogi6nn7] FOREIGN KEY ([answered_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKmb74hgsft9ibnqeb5kqile518')
ALTER TABLE dbo.[product_questions] ADD CONSTRAINT [FKmb74hgsft9ibnqeb5kqile518] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK7ximnwgs0ohjir933qf6t6qme')
ALTER TABLE dbo.[product_variants] ADD CONSTRAINT [FK7ximnwgs0ohjir933qf6t6qme] FOREIGN KEY ([product_color_id]) REFERENCES dbo.[product_colors] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKosqitn4s405cynmhb87lkvuau')
ALTER TABLE dbo.[product_variants] ADD CONSTRAINT [FKosqitn4s405cynmhb87lkvuau] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKog2rp4qthbtt2lfyhfo32lsw9')
ALTER TABLE dbo.[products] ADD CONSTRAINT [FKog2rp4qthbtt2lfyhfo32lsw9] FOREIGN KEY ([category_id]) REFERENCES dbo.[categories] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK34hbjr2fk4sngj64v4ht1qnak')
ALTER TABLE dbo.[referral_codes] ADD CONSTRAINT [FK34hbjr2fk4sngj64v4ht1qnak] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK1yubcymkinqnxeubmbde1o3en')
ALTER TABLE dbo.[referral_transactions] ADD CONSTRAINT [FK1yubcymkinqnxeubmbde1o3en] FOREIGN KEY ([referrer_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKn7ur9lhewete813icf1xkyt5k')
ALTER TABLE dbo.[referral_transactions] ADD CONSTRAINT [FKn7ur9lhewete813icf1xkyt5k] FOREIGN KEY ([referee_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKs6l2e2a5ig3fq7vcyoe00obf6')
ALTER TABLE dbo.[referral_transactions] ADD CONSTRAINT [FKs6l2e2a5ig3fq7vcyoe00obf6] FOREIGN KEY ([qualifying_order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK1lih5y2npsf8u5o3vhdb9y0os')
ALTER TABLE dbo.[refresh_tokens] ADD CONSTRAINT [FK1lih5y2npsf8u5o3vhdb9y0os] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK2nfjf1atvp0qkpjvd517m6cq7')
ALTER TABLE dbo.[return_items] ADD CONSTRAINT [FK2nfjf1atvp0qkpjvd517m6cq7] FOREIGN KEY ([order_item_id]) REFERENCES dbo.[order_items] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK8v71eiqcifumrq8um2dw74kg6')
ALTER TABLE dbo.[return_items] ADD CONSTRAINT [FK8v71eiqcifumrq8um2dw74kg6] FOREIGN KEY ([return_request_id]) REFERENCES dbo.[return_requests] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6pd9hi2rbbct43io2pgcma1sh')
ALTER TABLE dbo.[return_requests] ADD CONSTRAINT [FK6pd9hi2rbbct43io2pgcma1sh] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKbski88d6kewx0cbj5pk7nes01')
ALTER TABLE dbo.[return_requests] ADD CONSTRAINT [FKbski88d6kewx0cbj5pk7nes01] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKl841y8b7u14c4p3686pnq8byy')
ALTER TABLE dbo.[return_requests] ADD CONSTRAINT [FKl841y8b7u14c4p3686pnq8byy] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKmsvvwf3byo48faxy5jd4ewfys')
ALTER TABLE dbo.[return_requests] ADD CONSTRAINT [FKmsvvwf3byo48faxy5jd4ewfys] FOREIGN KEY ([handled_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKcgy7qjc1r99dp117y9en6lxye')
ALTER TABLE dbo.[reviews] ADD CONSTRAINT [FKcgy7qjc1r99dp117y9en6lxye] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKpl51cejpw4gy5swfar8br9ngi')
ALTER TABLE dbo.[reviews] ADD CONSTRAINT [FKpl51cejpw4gy5swfar8br9ngi] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKqwgq1lxgahsxdspnwqfac6sv6')
ALTER TABLE dbo.[reviews] ADD CONSTRAINT [FKqwgq1lxgahsxdspnwqfac6sv6] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKertcckucd49nmw8ley2j5pxmh')
ALTER TABLE dbo.[stock_transfer_items] ADD CONSTRAINT [FKertcckucd49nmw8ley2j5pxmh] FOREIGN KEY ([transfer_id]) REFERENCES dbo.[stock_transfers] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgd0ayfrcw3qwdt2p65cymuvw6')
ALTER TABLE dbo.[stock_transfer_items] ADD CONSTRAINT [FKgd0ayfrcw3qwdt2p65cymuvw6] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK24pakd11lln6b9k33gfxwgu91')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FK24pakd11lln6b9k33gfxwgu91] FOREIGN KEY ([dispatched_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK4yarg3xompvwbm6xmedbqjglp')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FK4yarg3xompvwbm6xmedbqjglp] FOREIGN KEY ([created_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK5pdijl1jtpwpgv33vfdudlrm8')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FK5pdijl1jtpwpgv33vfdudlrm8] FOREIGN KEY ([related_order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK66lj3md62kup4e54oqjgd4f6j')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FK66lj3md62kup4e54oqjgd4f6j] FOREIGN KEY ([approved_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK7q608lykwipd2nanrul9njw95')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FK7q608lykwipd2nanrul9njw95] FOREIGN KEY ([source_branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKley5eaw6g9bq4u4pu52yy8rvp')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FKley5eaw6g9bq4u4pu52yy8rvp] FOREIGN KEY ([received_by_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKp34sn7i2wxslbf79vxa1q25kp')
ALTER TABLE dbo.[stock_transfers] ADD CONSTRAINT [FKp34sn7i2wxslbf79vxa1q25kp] FOREIGN KEY ([target_branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKcopicxh7vi61st8fihn281ppg')
ALTER TABLE dbo.[store_branches] ADD CONSTRAINT [FKcopicxh7vi61st8fihn281ppg] FOREIGN KEY ([region_id]) REFERENCES dbo.[regions] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK9gtg1rg89ipejctlatnw3k91')
ALTER TABLE dbo.[stylist_appointments] ADD CONSTRAINT [FK9gtg1rg89ipejctlatnw3k91] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKewmjb2q9ieip7jnjjx8nuc20p')
ALTER TABLE dbo.[stylist_appointments] ADD CONSTRAINT [FKewmjb2q9ieip7jnjjx8nuc20p] FOREIGN KEY ([staff_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKjvpg62c3aya25w98ssh0l3fk6')
ALTER TABLE dbo.[stylist_appointments] ADD CONSTRAINT [FKjvpg62c3aya25w98ssh0l3fk6] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKkmvq0oq1x502ui4ahdi48lkwj')
ALTER TABLE dbo.[stylist_appointments] ADD CONSTRAINT [FKkmvq0oq1x502ui4ahdi48lkwj] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKn2fisxyyu3l9wlch3ve2nocgp')
ALTER TABLE dbo.[user_addresses] ADD CONSTRAINT [FKn2fisxyyu3l9wlch3ve2nocgp] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKdemnrns95m7x6ud3sq6fq42u7')
ALTER TABLE dbo.[user_saved_vouchers] ADD CONSTRAINT [FKdemnrns95m7x6ud3sq6fq42u7] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK30lit6npht6k5yelw502oqkhp')
ALTER TABLE dbo.[users] ADD CONSTRAINT [FK30lit6npht6k5yelw502oqkhp] FOREIGN KEY ([branch_id]) REFERENCES dbo.[store_branches] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK4muym4ujsr1xfh4qc3wsmmrhe')
ALTER TABLE dbo.[users] ADD CONSTRAINT [FK4muym4ujsr1xfh4qc3wsmmrhe] FOREIGN KEY ([region_id]) REFERENCES dbo.[regions] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKayocv8v53p94c3jr2ookjd4jq')
ALTER TABLE dbo.[voucher_usages] ADD CONSTRAINT [FKayocv8v53p94c3jr2ookjd4jq] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKc6ctsyf63q19vkjb6k3lrecev')
ALTER TABLE dbo.[voucher_usages] ADD CONSTRAINT [FKc6ctsyf63q19vkjb6k3lrecev] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKguvf95urdn2namu0hgiasgttx')
ALTER TABLE dbo.[voucher_usages] ADD CONSTRAINT [FKguvf95urdn2namu0hgiasgttx] FOREIGN KEY ([voucher_id]) REFERENCES dbo.[vouchers] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK69xuhmd0kkbujw659e3tug0is')
ALTER TABLE dbo.[wardrobe_items] ADD CONSTRAINT [FK69xuhmd0kkbujw659e3tug0is] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKc18ef3k5s35n4s9wxrclsp20q')
ALTER TABLE dbo.[wardrobe_items] ADD CONSTRAINT [FKc18ef3k5s35n4s9wxrclsp20q] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKewe70303xtdu7iy7u19k2pgix')
ALTER TABLE dbo.[wardrobe_items] ADD CONSTRAINT [FKewe70303xtdu7iy7u19k2pgix] FOREIGN KEY ([variant_id]) REFERENCES dbo.[product_variants] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKonh2xb6hrbgweceueyg6rbb73')
ALTER TABLE dbo.[wardrobe_items] ADD CONSTRAINT [FKonh2xb6hrbgweceueyg6rbb73] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK330pyw2el06fn5g28ypyljt16')
ALTER TABLE dbo.[wishlists] ADD CONSTRAINT [FK330pyw2el06fn5g28ypyljt16] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKl7ao98u2bm8nijc1rv4jobcrx')
ALTER TABLE dbo.[wishlists] ADD CONSTRAINT [FKl7ao98u2bm8nijc1rv4jobcrx] FOREIGN KEY ([product_id]) REFERENCES dbo.[products] ([id]);
GO
