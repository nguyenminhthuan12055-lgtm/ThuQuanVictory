
IF DB_ID(N'ThuQuanVictory') IS NULL
    CREATE DATABASE ThuQuanVictory COLLATE Vietnamese_CI_AS;
GO
USE ThuQuanVictory;
GO

/* ========================= 2. TẠO BẢNG ============================= */

-- 2.1 Tài khoản đăng nhập 
IF OBJECT_ID(N'dbo.app_users', N'U') IS NULL
CREATE TABLE dbo.app_users (
    id            BIGINT IDENTITY(1,1) CONSTRAINT pk_app_users PRIMARY KEY,
    username      NVARCHAR(50)  NOT NULL CONSTRAINT uq_app_users_username UNIQUE,
    password_hash NVARCHAR(100) NOT NULL,
    full_name     NVARCHAR(100) NOT NULL,
    role          NVARCHAR(20)  NOT NULL CONSTRAINT ck_app_users_role CHECK (role IN (N'ADMIN', N'MANAGER', N'STAFF')),
    enabled       BIT           NOT NULL CONSTRAINT df_app_users_enabled DEFAULT 1
);
GO

-- 2.2 Thể loại sách
IF OBJECT_ID(N'dbo.categories', N'U') IS NULL
CREATE TABLE dbo.categories (
    id   BIGINT IDENTITY(1,1) CONSTRAINT pk_categories PRIMARY KEY,
    name NVARCHAR(150) NOT NULL CONSTRAINT uq_categories_name UNIQUE
);
GO

-- 2.3 Nhà cung cấp 
IF OBJECT_ID(N'dbo.suppliers', N'U') IS NULL
CREATE TABLE dbo.suppliers (
    id          BIGINT IDENTITY(1,1) CONSTRAINT pk_suppliers PRIMARY KEY,
    name        NVARCHAR(150) NOT NULL CONSTRAINT uq_suppliers_name UNIQUE,
    code_prefix NVARCHAR(10)  NOT NULL CONSTRAINT df_suppliers_prefix DEFAULT N'S'
);
GO

-- 2.4 Sách
IF OBJECT_ID(N'dbo.books', N'U') IS NULL
CREATE TABLE dbo.books (
    id           BIGINT IDENTITY(1,1) CONSTRAINT pk_books PRIMARY KEY,
    code         NVARCHAR(20)  NOT NULL CONSTRAINT uq_books_code UNIQUE,
    name         NVARCHAR(300) NOT NULL,
    category_id  BIGINT        NOT NULL CONSTRAINT fk_books_category REFERENCES dbo.categories(id),
    supplier_id  BIGINT        NOT NULL CONSTRAINT fk_books_supplier REFERENCES dbo.suppliers(id),
    unit         NVARCHAR(20)  NOT NULL CONSTRAINT df_books_unit DEFAULT N'Quyển',
    import_price BIGINT        NOT NULL CONSTRAINT df_books_import DEFAULT 0 CONSTRAINT ck_books_import CHECK (import_price >= 0),
    sale_price   BIGINT        NOT NULL CONSTRAINT df_books_sale DEFAULT 0 CONSTRAINT ck_books_sale CHECK (sale_price >= 0),
    stock        INT           NOT NULL CONSTRAINT df_books_stock DEFAULT 0 CONSTRAINT ck_books_stock CHECK (stock >= 0),
    min_stock    INT           NOT NULL CONSTRAINT df_books_min DEFAULT 10,
    active       BIT           NOT NULL CONSTRAINT df_books_active DEFAULT 1
);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_books_category' AND object_id = OBJECT_ID(N'dbo.books'))
    CREATE INDEX ix_books_category ON dbo.books(category_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_books_supplier' AND object_id = OBJECT_ID(N'dbo.books'))
    CREATE INDEX ix_books_supplier ON dbo.books(supplier_id);
GO

-- 2.5 Phiếu nhập kho
IF OBJECT_ID(N'dbo.receipts', N'U') IS NULL
CREATE TABLE dbo.receipts (
    id           BIGINT IDENTITY(1,1) CONSTRAINT pk_receipts PRIMARY KEY,
    code         NVARCHAR(30)  NULL,
    receipt_date DATE          NOT NULL,
    supplier_id  BIGINT        NULL CONSTRAINT fk_receipts_supplier REFERENCES dbo.suppliers(id),
    note         NVARCHAR(500) NULL,
    created_by   NVARCHAR(50)  NULL,
    created_at   DATETIME2     NULL CONSTRAINT df_receipts_created DEFAULT SYSDATETIME(),
    total        BIGINT        NOT NULL CONSTRAINT df_receipts_total DEFAULT 0
);
GO
IF OBJECT_ID(N'dbo.receipt_lines', N'U') IS NULL
CREATE TABLE dbo.receipt_lines (
    id           BIGINT IDENTITY(1,1) CONSTRAINT pk_receipt_lines PRIMARY KEY,
    receipt_id   BIGINT NOT NULL CONSTRAINT fk_rl_receipt REFERENCES dbo.receipts(id) ON DELETE CASCADE,
    book_id      BIGINT NOT NULL CONSTRAINT fk_rl_book REFERENCES dbo.books(id),
    qty          INT    NOT NULL CONSTRAINT ck_rl_qty CHECK (qty > 0),
    import_price BIGINT NOT NULL
);
GO

-- 2.6 Hóa đơn bán hàng (ký hiệu + số hóa đơn là duy nhất)
IF OBJECT_ID(N'dbo.invoices', N'U') IS NULL
CREATE TABLE dbo.invoices (
    id             BIGINT IDENTITY(1,1) CONSTRAINT pk_invoices PRIMARY KEY,
    series         NVARCHAR(20)  NOT NULL,
    number         INT           NOT NULL,
    invoice_date   DATE          NOT NULL,
    created_at     DATETIME2     NULL CONSTRAINT df_invoices_created DEFAULT SYSDATETIME(),
    buyer_name     NVARCHAR(150) NULL,
    buyer_unit     NVARCHAR(200) NULL,
    buyer_tax_code NVARCHAR(30)  NULL,
    buyer_address  NVARCHAR(300) NULL,
    buyer_phone    NVARCHAR(30)  NULL,
    payment_method NVARCHAR(30)  NULL,
    buyer_account  NVARCHAR(50)  NULL,
    total          BIGINT        NOT NULL CONSTRAINT df_invoices_total DEFAULT 0,
    created_by     NVARCHAR(50)  NULL,
    seller_name    NVARCHAR(100) NULL,   -- họ tên nhân viên bán hàng, in trên hóa đơn
    CONSTRAINT uq_invoices_series_number UNIQUE (series, number)
);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_invoices_date' AND object_id = OBJECT_ID(N'dbo.invoices'))
    CREATE INDEX ix_invoices_date ON dbo.invoices(invoice_date);
GO
IF OBJECT_ID(N'dbo.invoice_lines', N'U') IS NULL
CREATE TABLE dbo.invoice_lines (
    id         BIGINT IDENTITY(1,1) CONSTRAINT pk_invoice_lines PRIMARY KEY,
    invoice_id BIGINT        NOT NULL CONSTRAINT fk_il_invoice REFERENCES dbo.invoices(id) ON DELETE CASCADE,
    book_id    BIGINT        NOT NULL CONSTRAINT fk_il_book REFERENCES dbo.books(id),
    book_code  NVARCHAR(20)  NULL,
    book_name  NVARCHAR(300) NULL,
    unit       NVARCHAR(20)  NULL,
    qty        INT           NOT NULL CONSTRAINT ck_il_qty CHECK (qty > 0),
    returned_qty INT         NOT NULL CONSTRAINT df_il_returned DEFAULT 0,   -- số lượng khách đã trả lại
    unit_price BIGINT        NOT NULL,
    amount     BIGINT        NOT NULL
);
GO

-- 2.7 Sổ kho: OPENING (tồn đầu), IMPORT (nhập, qty dương), SALE (bán, qty âm).
--     Báo cáo và thống kê đều tính từ bảng này.
IF OBJECT_ID(N'dbo.stock_movements', N'U') IS NULL
CREATE TABLE dbo.stock_movements (
    id         BIGINT IDENTITY(1,1) CONSTRAINT pk_stock_movements PRIMARY KEY,
    book_id    BIGINT       NOT NULL CONSTRAINT fk_mv_book REFERENCES dbo.books(id),
    move_date  DATE         NOT NULL,
    move_type  NVARCHAR(10) NOT NULL CONSTRAINT ck_mv_type CHECK (move_type IN (N'OPENING', N'IMPORT', N'SALE', N'RETURN')),
    qty        INT          NOT NULL,
    sale_price BIGINT       NOT NULL CONSTRAINT df_mv_price DEFAULT 0,
    invoice_id BIGINT       NULL,
    receipt_id BIGINT       NULL
);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_mv_book' AND object_id = OBJECT_ID(N'dbo.stock_movements'))
    CREATE INDEX ix_mv_book ON dbo.stock_movements(book_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_mv_date' AND object_id = OBJECT_ID(N'dbo.stock_movements'))
    CREATE INDEX ix_mv_date ON dbo.stock_movements(move_date);
GO

-- 2.8 Cấu hình hệ thống (thông tin hóa đơn, người ký báo cáo, bộ đếm số hóa đơn)
IF OBJECT_ID(N'dbo.settings', N'U') IS NULL
CREATE TABLE dbo.settings (
    id  NVARCHAR(100) NOT NULL CONSTRAINT pk_settings PRIMARY KEY,
    val NVARCHAR(500) NULL
);
GO

-- 2.9 Nhật ký hoạt động: ai làm gì, lúc nào (created_at là giờ Thành phố Hồ Chí Minh do backend ghi)
IF OBJECT_ID(N'dbo.activity_logs', N'U') IS NULL
CREATE TABLE dbo.activity_logs (
    id         BIGINT IDENTITY(1,1) CONSTRAINT pk_activity_logs PRIMARY KEY,
    created_at DATETIME2     NOT NULL,
    username   NVARCHAR(50)  NOT NULL,
    role       NVARCHAR(20)  NOT NULL,
    action     NVARCHAR(60)  NOT NULL,
    detail     NVARCHAR(2000) NOT NULL,
    ip         NVARCHAR(64)  NOT NULL
);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_activity_created' AND object_id = OBJECT_ID(N'dbo.activity_logs'))
    CREATE INDEX ix_activity_created ON dbo.activity_logs(created_at);
GO

-- 2.10 Trả sách: khách trả lại sách đã mua theo hóa đơn (sổ kho ghi loại RETURN, cộng lại tồn kho)
IF OBJECT_ID(N'dbo.book_returns', N'U') IS NULL
CREATE TABLE dbo.book_returns (
    id          BIGINT IDENTITY(1,1) CONSTRAINT pk_book_returns PRIMARY KEY,
    code        NVARCHAR(30)  NULL,
    return_date DATE          NOT NULL,
    created_at  DATETIME2     NULL,
    invoice_id  BIGINT        NOT NULL CONSTRAINT fk_br_invoice REFERENCES dbo.invoices(id),
    reason      NVARCHAR(500) NULL,
    created_by  NVARCHAR(50)  NULL,
    total       BIGINT        NOT NULL CONSTRAINT df_br_total DEFAULT 0
);
GO
IF OBJECT_ID(N'dbo.book_return_lines', N'U') IS NULL
CREATE TABLE dbo.book_return_lines (
    id              BIGINT IDENTITY(1,1) CONSTRAINT pk_book_return_lines PRIMARY KEY,
    return_id       BIGINT        NOT NULL CONSTRAINT fk_brl_return REFERENCES dbo.book_returns(id) ON DELETE CASCADE,
    invoice_line_id BIGINT        NOT NULL CONSTRAINT fk_brl_il REFERENCES dbo.invoice_lines(id),
    book_id         BIGINT        NOT NULL CONSTRAINT fk_brl_book REFERENCES dbo.books(id),
    book_code       NVARCHAR(20)  NULL,
    book_name       NVARCHAR(300) NULL,
    qty             INT           NOT NULL CONSTRAINT ck_brl_qty CHECK (qty > 0),
    unit_price      BIGINT        NOT NULL,
    amount          BIGINT        NOT NULL
);
GO

-- 2.11 Nâng cấp CSDL tạo từ phiên bản cũ (CSDL mới tạo thì các lệnh dưới đây không làm gì)
IF COL_LENGTH('dbo.invoices', 'seller_name') IS NULL
    ALTER TABLE dbo.invoices ADD seller_name NVARCHAR(100) NULL;
GO
IF COL_LENGTH('dbo.invoice_lines', 'returned_qty') IS NULL
    ALTER TABLE dbo.invoice_lines ADD returned_qty INT NOT NULL CONSTRAINT df_il_returned DEFAULT 0;
GO
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'ck_mv_type' AND definition NOT LIKE N'%RETURN%')
BEGIN
    ALTER TABLE dbo.stock_movements DROP CONSTRAINT ck_mv_type;
    ALTER TABLE dbo.stock_movements ADD CONSTRAINT ck_mv_type CHECK (move_type IN (N'OPENING', N'IMPORT', N'SALE', N'RETURN'));
END
GO

/* ====================== 3. DỮ LIỆU KHỞI TẠO ======================== */

-- 3.1 Cấu hình
INSERT INTO dbo.settings (id, val)
SELECT v.id, v.val FROM (VALUES
  (N'org.parent',N'ĐẠI HỌC TRÀ VINH'),
  (N'org.name',N'TRUNG TÂM NN - TH VICTORY'),
  (N'report.place',N'Vĩnh Long'),
  (N'report.preparer',N'Trầm Ngọc Trân'),
  (N'report.director',N'Cao Thị Hồng Cẩm'),
  (N'seller.name',N'TRUNG TÂM NN - TH VICTORY (ĐẠI HỌC TRÀ VINH)'),
  (N'seller.taxCode',N'2100234326'),
  (N'seller.address',N'126, Nguyễn Thiện Thành, Khóm 4, Phường Hòa Thuận, Tỉnh Vĩnh Long'),
  (N'seller.phone',N''),
  (N'seller.account',N''),
  (N'seller.bank',N''),
  (N'invoice.series',N'1C26TVV'),
  (N'invoice.taxAuthorityCode',N''),
  (N'invoice.provider',N'Hệ thống quản lý thư quán - Trung tâm NN - TH Victory'),
  (N'invoice.counter',N'0')
) AS v(id, val)
WHERE NOT EXISTS (SELECT 1 FROM dbo.settings s WHERE s.id = v.id);
GO

-- 3.2 Tài khoản mẫu (mật khẩu mã hóa BCrypt): admin/admin123, thukho/thukho123, banhang/banhang123
INSERT INTO dbo.app_users (username, password_hash, full_name, role, enabled)
SELECT v.username, v.password_hash, v.full_name, v.role, v.enabled FROM (VALUES
  (N'admin',N'$2b$10$EGx9YMCWo5DE6r.yf6NGcOG8UEup3ifb.t7HBDh4sZCHJwpzEbtD6',N'Quản trị viên',N'ADMIN',1),
  (N'thukho',N'$2b$10$KDWoLerAbElzVPf/oDJiwOiMHHQi/1RKTpvClcXCjBQDAI6IEzwDO',N'Thủ kho',N'MANAGER',1),
  (N'banhang',N'$2b$10$xacDgf/mIUfjnOSUg1Frnu9bzUVuYRsJw1TkBr7oZGD0WR8baoQqG',N'Nhân viên bán hàng',N'STAFF',1)
) AS v(username, password_hash, full_name, role, enabled)
WHERE NOT EXISTS (SELECT 1 FROM dbo.app_users u WHERE u.username = v.username);
GO

-- 3.3 Thể loại, nhà cung cấp, 116 đầu sách và sổ kho tháng 09/2026 (chỉ nhập khi bảng sách đang trống)
IF NOT EXISTS (SELECT 1 FROM dbo.books)
BEGIN
    SET NOCOUNT ON;
    DECLARE @seed TABLE (
        supplier NVARCHAR(150), category NVARCHAR(150), code NVARCHAR(20), name NVARCHAR(300), unit NVARCHAR(20),
        import_price BIGINT, sale_price BIGINT, opening INT, imported INT, sold INT);

    -- (nhà cung cấp, thể loại, mã sách, tên sách, ĐVT, giá nhập, giá bán, tồn đầu kỳ, nhập trong kỳ, bán trong kỳ)
    INSERT INTO @seed VALUES
  (N'Fahasa',N'Achievers',N'FH0001',N'Achievers A2',N'Quyển',207000,233000,40,25,19),
  (N'Fahasa',N'Achievers',N'FH0002',N'Achievers B1',N'Quyển',207000,233000,17,0,0),
  (N'Fahasa',N'Achievers',N'FH0003',N'Achievers B1+',N'Quyển',207000,233000,18,0,0),
  (N'Fahasa',N'Happy Hearts',N'FH0004',N'Happy heart Starters',N'Quyển',99000,112000,35,0,0),
  (N'Fahasa',N'Happy Hearts',N'FH0005',N'Happy hearts US 1 Pupil''s Book (With stickers)',N'Quyển',120000,135000,69,0,39),
  (N'Fahasa',N'Happy Hearts',N'FH0006',N'Happy hearts US 1 Activity Book',N'Quyển',55000,62000,69,0,40),
  (N'Fahasa',N'Happy Hearts',N'FH0007',N'Happy hearts US 2 Pupil''s Book (With stickers)',N'Quyển',134000,151000,35,35,1),
  (N'Fahasa',N'Happy Hearts',N'FH0008',N'Happy hearts US 2 Activity Book',N'Quyển',55000,62000,35,35,1),
  (N'Fahasa',N'Bebop & Friends',N'FH0009',N'Bebop 2',N'Quyển',170000,129000,17,0,0),
  (N'Fahasa',N'Bebop & Friends',N'FH0010',N'Bebop and Friends 1 (BH)',N'Quyển',233000,309000,22,35,1),
  (N'Fahasa',N'Bebop & Friends',N'FH0011',N'Bebop and Friends 2 (BH)',N'Quyển',233000,309000,48,60,0),
  (N'Fahasa',N'Bebop & Friends',N'FH0012',N'Bebop and Friends 3 (BH)',N'Quyển',233000,309000,20,50,4),
  (N'Fahasa',N'Family and Friends',N'FH0013',N'Family and Friends starters',N'Quyển',138000,182000,35,80,8),
  (N'Fahasa',N'First Friends',N'FH0014',N'First Friends 1 (Bài học)',N'Quyển',97000,119000,155,110,22),
  (N'Fahasa',N'First Friends',N'FH0015',N'First Friends 1 (Bài tập)',N'Quyển',75000,90000,161,110,22),
  (N'Fahasa',N'First Friends',N'FH0016',N'First Friends 2 (Bài học)',N'Quyển',97000,119000,114,60,21),
  (N'Fahasa',N'First Friends',N'FH0017',N'First Friends 2 (Bài tập)',N'Quyển',75000,90000,106,60,21),
  (N'Fahasa',N'Family and Friends',N'FH0018',N'Family and Friends 1 (BH) mới',N'Quyển',159000,209000,128,60,14),
  (N'Fahasa',N'Family and Friends',N'FH0019',N'Family and Friends 2 (BH) mới',N'Quyển',119000,142800,5,0,0),
  (N'Fahasa',N'Family and Friends',N'FH0020',N'Family and Friends 2 (BH) mới',N'Quyển',159000,209000,171,50,33),
  (N'Fahasa',N'Family and Friends',N'FH0021',N'Family and Friends 3 (BH) mới',N'Quyển',159000,209000,84,35,22),
  (N'Fahasa',N'Family and Friends',N'FH0022',N'Family and Friends 4 (BH) new',N'Quyển',130400,142800,1,0,0),
  (N'Fahasa',N'Family and Friends',N'FH0023',N'Family and Friends 4 (BH) new',N'Quyển',159000,209000,114,60,20),
  (N'Fahasa',N'Family and Friends',N'FH0024',N'Family and Friends 5 (BH) mới',N'Quyển',127200,159000,16,0,0),
  (N'Fahasa',N'Family and Friends',N'FH0025',N'Family and Friends 5 (BH)',N'Quyển',159000,209000,27,50,18),
  (N'Fahasa',N'Family and Friends',N'FH0026',N'Family and Friends 6 (BH) mới',N'Quyển',159000,209000,39,50,2),
  (N'Fahasa',N'Skill Builder (YLE)',N'FH0027',N'Skill Builder For YL Starters',N'Quyển',140000,156000,52,50,1),
  (N'Fahasa',N'Skill Builder (YLE)',N'FH0028',N'Skill Builder For YL Movers 1',N'Quyển',151000,168000,30,75,2),
  (N'Fahasa',N'Skill Builder (YLE)',N'FH0029',N'Skill Builder For YL Flyers',N'Quyển',160000,178000,18,30,19),
  (N'Fahasa',N'Mindset for IELTS',N'FH0030',N'Minsdset foudation',N'Quyển',341000,426000,3,0,3),
  (N'Fahasa',N'Mindset for IELTS',N'FH0031',N'Minsdset foudation',N'Quyển',392000,461000,55,0,2),
  (N'Fahasa',N'Mindset for IELTS',N'FH0032',N'Minsdset for ielts 1',N'Quyển',341000,426000,20,0,6),
  (N'Fahasa',N'Mindset for IELTS',N'FH0033',N'Minsdset for ielts 1',N'Quyển',392000,461000,4,10,5),
  (N'Fahasa',N'Mindset for IELTS',N'FH0034',N'Minsdset for ielts 2',N'Quyển',392000,461000,8,20,7),
  (N'Fahasa',N'Mindset for IELTS',N'FH0035',N'Minsdset for ielts 3 with testbank and Online Modules',N'Quyển',336000,395000,22,0,0),
  (N'Fahasa',N'IELTS',N'FH0036',N'Complete IELTS Bands 6.5- 7.5 SB w Ans & CD-ROM - C1',N'Quyển',237000,279000,15,0,0),
  (N'Fahasa',N'Tiếng Hoa',N'FH0037',N'HSK 1 (Bài học)',N'Quyển',164000,198000,26,0,9),
  (N'Fahasa',N'Tiếng Hoa',N'FH0038',N'HSK 2 (Bài học)',N'Quyển',164000,198000,25,0,9),
  (N'Fahasa',N'Tiếng Hoa',N'FH0039',N'HSK 3 (Bài học)',N'Quyển',240000,288000,0,26,8),
  (N'Fahasa',N'Let''s Go',N'FH0040',N'Let''s go 2 student''s book',N'Quyển',136000,192000,5,0,0),
  (N'Fahasa',N'Let''s Go',N'FH0041',N'Let''s go 3 student''s book',N'Quyển',136000,192000,7,0,0),
  (N'Fahasa',N'Let''s Go',N'FH0042',N'Let''s go 4 student''s book',N'Quyển',136000,192000,20,0,1),
  (N'Fahasa',N'Happy Hearts',N'FH0043',N'Happy Hearts Starters',N'Quyển',94000,107000,12,0,0),
  (N'Fahasa',N'Happy Hearts',N'FH0044',N'Happy Hearts US 1',N'Quyển',114000,129000,5,0,0),
  (N'Fahasa',N'Giáo trình khác',N'FH0045',N'Hang Out 6',N'Quyển',206000,234000,8,0,0),
  (N'Fahasa',N'Bebop & Friends',N'FH0046',N'Bebop 3 BT',N'Quyển',103200,129000,9,0,0),
  (N'Fahasa',N'Bebop & Friends',N'FH0047',N'Bebop 2 BT',N'Quyển',108800,135000,8,0,0),
  (N'Fahasa',N'Giáo trình khác',N'FH0048',N'More 1 (Bài học)',N'Quyển',122000,146400,15,0,0),
  (N'Photo',N'Tiếng Anh cơ bản',N'PH0001',N'Anh văn A - BH NEW',N'Quyển',23000,35000,33,0,0),
  (N'Photo',N'Tiếng Anh cơ bản',N'PH0002',N'Anh văn A - BT NEW',N'Quyển',11000,15000,32,0,0),
  (N'Photo',N'Achievers',N'PH0003',N'Achiever A1+',N'Quyển',22000,25000,8,0,1),
  (N'Photo',N'Achievers',N'PH0004',N'Achiever A2',N'Quyển',22000,25000,52,10,19),
  (N'Photo',N'Achievers',N'PH0005',N'Achiever B1+',N'Quyển',22000,25000,13,0,0),
  (N'Photo',N'Achievers',N'PH0006',N'Achiever B1',N'Quyển',22000,25000,19,0,0),
  (N'Photo',N'Bebop & Friends',N'PH0007',N'Bebop & friends 1 (Bài tập)',N'Quyển',19000,25000,31,20,1),
  (N'Photo',N'Bebop & Friends',N'PH0008',N'Bebop & friends 1 in màu',N'Quyển',110000,125000,15,0,0),
  (N'Photo',N'Bebop & Friends',N'PH0009',N'Bebop 1 (bài học) in màu NEW',N'Quyển',100000,150000,5,0,0),
  (N'Photo',N'Bebop & Friends',N'PH0010',N'Bebop & friends 2 (Bài tập)',N'Quyển',19000,25000,19,15,0),
  (N'Photo',N'Bebop & Friends',N'PH0011',N'Bebop 3 (Bài học) in màu',N'Quyển',110000,150000,1,0,0),
  (N'Photo',N'Bebop & Friends',N'PH0012',N'Bebop & friends 3 (Bài tập)',N'Quyển',19000,25000,55,0,4),
  (N'Photo',N'Family and Friends',N'PH0013',N'Family & Friends starters',N'Quyển',15000,25000,19,30,8),
  (N'Photo',N'Family and Friends',N'PH0014',N'Family & Friends 1 new (BT)',N'Quyển',22000,30000,74,20,14),
  (N'Photo',N'Family and Friends',N'PH0015',N'Family and Friends 2 (BT) new',N'Quyển',22000,30000,22,40,33),
  (N'Photo',N'Family and Friends',N'PH0016',N'Family and Friends 3 (BT) new',N'Quyển',22000,30000,31,20,24),
  (N'Photo',N'Family and Friends',N'PH0017',N'Family and Friends 4 (BT)',N'Quyển',22000,30000,33,55,19),
  (N'Photo',N'Family and Friends',N'PH0018',N'Family and Friends 5 (BT)',N'Quyển',22000,30000,35,45,18),
  (N'Photo',N'Family and Friends',N'PH0019',N'Family and Friends 6 (BT)',N'Quyển',22000,30000,52,0,2),
  (N'Photo',N'Home Fun',N'PH0020',N'Home fun 2',N'Quyển',9000,11000,36,30,1),
  (N'Photo',N'Home Fun',N'PH0021',N'Home fun 4',N'Quyển',9000,11000,40,20,2),
  (N'Photo',N'Home Fun',N'PH0022',N'Home fun 6',N'Quyển',9000,11000,54,10,19),
  (N'Photo',N'KET / PET',N'PH0023',N'KET DR - BH',N'Quyển',16000,25000,19,0,0),
  (N'Photo',N'KET / PET',N'PH0024',N'KET DR - BT',N'Quyển',11000,15000,19,0,0),
  (N'Photo',N'Learning Stars',N'PH0025',N'Leaning Stars 1 new',N'Quyển',14000,20000,47,0,0),
  (N'Photo',N'Learning Stars',N'PH0026',N'Leaning Stars 2 - in màu',N'Quyển',80000,90000,1,0,0),
  (N'Photo',N'Giáo trình khác',N'PH0027',N'New EL File Beginner BH new',N'Quyển',20000,50000,11,0,0),
  (N'Photo',N'Giáo trình khác',N'PH0028',N'New EL File Beginner BT new',N'Quyển',12000,15000,12,0,0),
  (N'Photo',N'KET / PET',N'PH0029',N'PET DR - BH',N'Quyển',21000,25000,17,0,0),
  (N'Photo',N'KET / PET',N'PH0030',N'PET DR - BH',N'Quyển',20000,25000,10,0,0),
  (N'Photo',N'KET / PET',N'PH0031',N'PET DR - BT',N'Quyển',11000,15000,13,0,0),
  (N'Photo',N'Tiếng Hoa',N'PH0032',N'Tiếng Hoa GT',N'Quyển',22000,35000,4,0,0),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0033',N'TLBT Flyers 1,2',N'Quyển',21000,25000,21,0,1),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0034',N'TLBT Flyers 1,2 mới',N'Quyển',26000,30000,10,45,17),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0035',N'TLBT Flyers 3,4',N'Quyển',21000,25000,53,0,2),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0036',N'TLBT KET 1,2',N'Quyển',15000,18000,6,0,1),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0037',N'TLBT KET 3,4',N'Quyển',15000,18000,47,10,19),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0038',N'TLBT Movers 1,2 new',N'Quyển',20000,25000,12,0,1),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0039',N'TLBT Movers 1,2 mới',N'Quyển',25000,30000,28,20,25),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0040',N'TLBT Movers 3,4 new',N'Quyển',20000,25000,12,0,1),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0041',N'TLBT Movers 3,4 mới',N'Quyển',27000,30000,31,55,19),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0042',N'TLBT PET 1, 2',N'Quyển',18000,20000,17,0,0),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0043',N'TLBT PET 3, 4',N'Quyển',15000,20000,20,0,0),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0044',N'TLBT PET 3, 4',N'Quyển',18000,20000,7,0,0),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0045',N'TLBT Starters 1,2 mới',N'Quyển',18000,25000,30,20,15),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0046',N'TLBT Starters 1,2',N'Quyển',18000,20000,25,0,0),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0047',N'TLBT Starters 3,4 mới',N'Quyển',21000,25000,33,40,33),
  (N'Photo',N'Tài liệu bổ trợ (TLBT)',N'PH0048',N'TLBT Starters 3,4',N'Quyển',18000,20000,5,0,0),
  (N'Photo',N'TOEIC',N'PH0049',N'TOEIC',N'Quyển',35000,40000,6,0,0),
  (N'Photo',N'KET / PET',N'PH0050',N'Ready for pet',N'Quyển',15000,20000,6,0,0),
  (N'Photo',N'Tiếng Nhật',N'PH0051',N'Tiếng Nhật N5',N'Bộ',27500,30000,17,0,0),
  (N'Photo',N'Tiếng Hoa',N'PH0052',N'HSK 1',N'Quyển',26000,35000,10,0,0),
  (N'Photo',N'Tiếng Hoa',N'PH0053',N'HSK 1 BT',N'Quyển',24000,25000,10,0,0),
  (N'Photo',N'Tiếng Hoa',N'PH0054',N'HSK 2 BT',N'Quyển',24000,25000,10,0,0),
  (N'Photo',N'Speak Now',N'PH0055',N'Speak now',N'Quyển',150000,190000,17,15,16),
  (N'Photo',N'IELTS',N'PH0056',N'IELTS 6.5',N'Quyển',30000,35000,9,0,0),
  (N'Photo',N'IELTS',N'PH0057',N'IELTS 6.5+',N'Quyển',37000,50000,2,0,0),
  (N'Photo',N'Tiếng Anh cơ bản',N'PH0058',N'Tiếng Anh sơ cấp',N'Quyển',28000,35000,9,22,24),
  (N'Photo',N'Empower',N'PH0059',N'B1 Empower',N'Quyển',45000,55000,8,0,0),
  (N'Photo',N'Empower',N'PH0060',N'A1 Empower',N'Quyển',28000,35000,18,0,1),
  (N'Photo',N'Empower',N'PH0061',N'A2 Empower',N'Quyển',48000,60000,0,20,17),
  (N'Photo',N'Tiếng Hoa',N'PH0062',N'Tiếng Hoa GT TN 1 (Bài học)',N'Quyển',100000,120000,1,0,1),
  (N'Photo',N'Tiếng Hoa',N'PH0063',N'Tiếng Hoa GT TN 1 (Bài tập)',N'Quyển',60000,80000,1,0,1),
  (N'Photo',N'Tiếng Hoa',N'PH0064',N'Tiếng hoa Giao tiếp Trung cấp',N'Quyển',33000,40000,0,14,9),
  (N'Photo',N'Let''s Go',N'PH0065',N'Let''s go 1 (in màu)',N'Quyển',80000,100000,1,0,0),
  (N'ĐTP',N'Access',N'DTP0001',N'Access Grade 7 Student''s Book',N'Quyển',171200,214000,4,0,0),
  (N'ĐTP',N'Access',N'DTP0002',N'Access Grade 8 Student''s Book',N'Quyển',171200,214000,2,0,0),
  (N'ĐTP',N'Achievers',N'DTP0003',N'Achievers A1+',N'Quyển',186400,233000,19,0,2);

    INSERT INTO dbo.suppliers (name, code_prefix)
    SELECT v.name, v.prefix FROM (VALUES (N'Fahasa', N'FH'), (N'Photo', N'PH'), (N'ĐTP', N'DTP')) AS v(name, prefix)
    WHERE NOT EXISTS (SELECT 1 FROM dbo.suppliers s WHERE s.name = v.name);

    INSERT INTO dbo.categories (name)
    SELECT DISTINCT sd.category FROM @seed sd
    WHERE NOT EXISTS (SELECT 1 FROM dbo.categories c WHERE c.name = sd.category);

    INSERT INTO dbo.books (code, name, category_id, supplier_id, unit, import_price, sale_price, stock, min_stock, active)
    SELECT sd.code, sd.name, c.id, sp.id, sd.unit, sd.import_price, sd.sale_price,
           sd.opening + sd.imported - sd.sold, 10, 1
    FROM @seed sd
    JOIN dbo.categories c  ON c.name  = sd.category
    JOIN dbo.suppliers  sp ON sp.name = sd.supplier
    ORDER BY sd.code;

    INSERT INTO dbo.stock_movements (book_id, move_date, move_type, qty, sale_price)
    SELECT b.id, '2026-08-31', N'OPENING', sd.opening, 0 FROM @seed sd JOIN dbo.books b ON b.code = sd.code WHERE sd.opening <> 0;
    INSERT INTO dbo.stock_movements (book_id, move_date, move_type, qty, sale_price)
    SELECT b.id, '2026-09-15', N'IMPORT', sd.imported, 0 FROM @seed sd JOIN dbo.books b ON b.code = sd.code WHERE sd.imported <> 0;
    INSERT INTO dbo.stock_movements (book_id, move_date, move_type, qty, sale_price)
    SELECT b.id, '2026-09-30', N'SALE', -sd.sold, b.sale_price FROM @seed sd JOIN dbo.books b ON b.code = sd.code WHERE sd.sold <> 0;
END
GO

/* ================== 4. VIEW VÀ STORED PROCEDURE ==================== */

-- 4.1 Thông tin sách đầy đủ: mã sách, tên, thể loại, nhà cung cấp, tồn kho, đơn giá (dùng khi bán hàng)
CREATE OR ALTER VIEW dbo.v_book_info AS
SELECT b.id, b.code AS ma_sach, b.name AS ten_sach, c.name AS the_loai, s.name AS nha_cung_cap,
       b.unit AS dvt, b.import_price AS gia_nhap, b.sale_price AS don_gia, b.stock AS ton_kho, b.min_stock AS ton_toi_thieu, b.active
FROM dbo.books b
JOIN dbo.categories c ON c.id = b.category_id
JOIN dbo.suppliers  s ON s.id = b.supplier_id;
GO

-- 4.2 Sách sắp hết hoặc hết hàng
CREATE OR ALTER VIEW dbo.v_low_stock AS
SELECT ma_sach, ten_sach, the_loai, nha_cung_cap, ton_kho, ton_toi_thieu
FROM dbo.v_book_info
WHERE active = 1 AND ton_kho <= ton_toi_thieu;
GO

-- 4.3 Báo cáo chi tiết theo tháng (đúng các cột của file Excel). @NhaCungCap = NULL: tất cả nhà cung cấp
CREATE OR ALTER PROCEDURE dbo.sp_BaoCaoThang
    @Thang INT, @Nam INT, @NhaCungCap BIGINT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @s DATE = DATEFROMPARTS(@Nam, @Thang, 1);
    DECLARE @e DATE = DATEADD(MONTH, 1, @s);
    SELECT ROW_NUMBER() OVER (ORDER BY x.code) AS stt, x.code AS ma_sach, x.name AS ten_sach, x.unit AS dvt,
           x.import_price AS don_gia_nhap, x.sale_price AS don_gia_ban,
           x.open_qty AS ton_dau_sl,  x.open_qty * x.import_price AS ton_dau_gt,
           x.imp_qty  AS nhap_sl,     x.imp_qty  * x.import_price AS nhap_gt,
           x.sold_qty AS ban_sl,      x.sale_value AS ban_gia_ban_gt,
           x.sold_qty AS ban_gia_nhap_sl, x.sold_qty * x.import_price AS ban_gia_nhap_gt,
           x.open_qty + x.imp_qty - x.sold_qty AS ton_cuoi_sl,
           (x.open_qty + x.imp_qty - x.sold_qty) * x.import_price AS ton_cuoi_gt,
           x.sale_value - x.sold_qty * x.import_price AS loi_nhuan
    FROM (
        SELECT b.code, b.name, b.unit, b.import_price, b.sale_price,
               COALESCE(SUM(CASE WHEN m.move_date < @s THEN m.qty ELSE 0 END), 0) AS open_qty,
               COALESCE(SUM(CASE WHEN m.move_date >= @s AND m.move_date < @e AND m.move_type NOT IN (N'SALE', N'RETURN') THEN m.qty ELSE 0 END), 0) AS imp_qty,
               COALESCE(SUM(CASE WHEN m.move_date >= @s AND m.move_date < @e AND m.move_type IN (N'SALE', N'RETURN') THEN -m.qty ELSE 0 END), 0) AS sold_qty,
               COALESCE(SUM(CASE WHEN m.move_date >= @s AND m.move_date < @e AND m.move_type IN (N'SALE', N'RETURN') THEN -m.qty * m.sale_price ELSE 0 END), 0) AS sale_value
        FROM dbo.books b
        LEFT JOIN dbo.stock_movements m ON m.book_id = b.id
        WHERE (@NhaCungCap IS NULL OR b.supplier_id = @NhaCungCap)
        GROUP BY b.id, b.code, b.name, b.unit, b.import_price, b.sale_price
        HAVING SUM(CASE WHEN m.move_date < @e THEN 1 ELSE 0 END) > 0
    ) x
    ORDER BY x.code;
END
GO

-- 4.4 Thống kê doanh thu: @Loai = 'DAY' (theo ngày trong tháng), 'MONTH' (theo tháng trong năm), 'YEAR' (theo năm)
CREATE OR ALTER PROCEDURE dbo.sp_ThongKeDoanhThu
    @Loai NVARCHAR(10), @Nam INT, @Thang INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    IF @Loai = N'DAY'
    BEGIN
        SELECT m.move_date AS ngay, SUM(-m.qty) AS so_luong_ban, SUM(-m.qty * m.sale_price) AS doanh_thu
        FROM dbo.stock_movements m
        WHERE m.move_type IN (N'SALE', N'RETURN') AND YEAR(m.move_date) = @Nam AND MONTH(m.move_date) = @Thang
        GROUP BY m.move_date ORDER BY m.move_date;
    END
    ELSE IF @Loai = N'MONTH'
    BEGIN
        SELECT MONTH(m.move_date) AS thang, SUM(-m.qty) AS so_luong_ban, SUM(-m.qty * m.sale_price) AS doanh_thu
        FROM dbo.stock_movements m
        WHERE m.move_type IN (N'SALE', N'RETURN') AND YEAR(m.move_date) = @Nam
        GROUP BY MONTH(m.move_date) ORDER BY MONTH(m.move_date);
    END
    ELSE
    BEGIN
        SELECT YEAR(m.move_date) AS nam, SUM(-m.qty) AS so_luong_ban, SUM(-m.qty * m.sale_price) AS doanh_thu
        FROM dbo.stock_movements m
        WHERE m.move_type IN (N'SALE', N'RETURN')
        GROUP BY YEAR(m.move_date) ORDER BY YEAR(m.move_date);
    END
END
GO

-- 4.5 Top đầu sách bán chạy trong khoảng ngày
CREATE OR ALTER PROCEDURE dbo.sp_TopSachBanChay
    @TuNgay DATE, @DenNgay DATE, @Top INT = 10
AS
BEGIN
    SET NOCOUNT ON;
    SELECT TOP (@Top) b.code AS ma_sach, b.name AS ten_sach, SUM(-m.qty) AS so_luong_ban, SUM(-m.qty * m.sale_price) AS doanh_thu
    FROM dbo.stock_movements m
    JOIN dbo.books b ON b.id = m.book_id
    WHERE m.move_type IN (N'SALE', N'RETURN') AND m.move_date >= @TuNgay AND m.move_date <= @DenNgay
    GROUP BY b.id, b.code, b.name
    ORDER BY SUM(-m.qty) DESC, SUM(-m.qty * m.sale_price) DESC;
END
GO

/* ========================= 5. TRUY VẤN MẪU =========================
-- Tra cứu sách khi bán hàng (mã, thể loại, nhà cung cấp, tồn kho, đơn giá)
SELECT ma_sach, ten_sach, the_loai, nha_cung_cap, ton_kho, don_gia FROM dbo.v_book_info WHERE ma_sach = 'FH0007';

-- Sách sắp hết
SELECT * FROM dbo.v_low_stock ORDER BY ton_kho;

-- Báo cáo chi tiết tháng 09/2026: tất cả / riêng Fahasa (id = 1)
EXEC dbo.sp_BaoCaoThang @Thang = 9, @Nam = 2026;
EXEC dbo.sp_BaoCaoThang @Thang = 9, @Nam = 2026, @NhaCungCap = 1;

-- Doanh thu theo ngày / tháng / năm
EXEC dbo.sp_ThongKeDoanhThu @Loai = N'DAY',   @Nam = 2026, @Thang = 9;
EXEC dbo.sp_ThongKeDoanhThu @Loai = N'MONTH', @Nam = 2026;
EXEC dbo.sp_ThongKeDoanhThu @Loai = N'YEAR',  @Nam = 2026;

-- Top 10 sách bán chạy
EXEC dbo.sp_TopSachBanChay @TuNgay = '2026-09-01', @DenNgay = '2026-09-30', @Top = 10;

-- Kiểm tra tồn kho khớp với sổ kho
SELECT b.code, b.stock, SUM(m.qty) AS so_kho FROM dbo.books b JOIN dbo.stock_movements m ON m.book_id = b.id
GROUP BY b.code, b.stock HAVING b.stock <> SUM(m.qty);
================================================================== */
