package com.victory.thuquan.service;

import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Nâng cấp CSDL đã có sang phiên bản mới khi backend khởi động (chạy lại nhiều lần vẫn an toàn).
 * Nội dung tương đương phần "Nâng cấp" trong database/database.sql.
 */
@Component
public class SchemaMigration {
    private final JdbcTemplate jdbc;
    public SchemaMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostConstruct
    void migrate() {
        String[] steps = {
            // tên người bán in trên hóa đơn
            "IF COL_LENGTH('dbo.invoices', 'seller_name') IS NULL ALTER TABLE dbo.invoices ADD seller_name NVARCHAR(100) NULL",
            // số lượng khách đã trả trên từng dòng hóa đơn
            "IF COL_LENGTH('dbo.invoice_lines', 'returned_qty') IS NULL "
                + "ALTER TABLE dbo.invoice_lines ADD returned_qty INT NOT NULL CONSTRAINT df_il_returned DEFAULT 0",
            // cho phép loại biến động kho RETURN (trả sách)
            "IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'ck_mv_type' AND definition NOT LIKE N'%RETURN%') "
                + "BEGIN "
                + "ALTER TABLE dbo.stock_movements DROP CONSTRAINT ck_mv_type; "
                + "ALTER TABLE dbo.stock_movements ADD CONSTRAINT ck_mv_type CHECK (move_type IN (N'OPENING', N'IMPORT', N'SALE', N'RETURN')); "
                + "END",
            "IF OBJECT_ID(N'dbo.book_returns', N'U') IS NULL "
                + "CREATE TABLE dbo.book_returns ("
                + "id BIGINT IDENTITY(1,1) CONSTRAINT pk_book_returns PRIMARY KEY, code NVARCHAR(30) NULL, "
                + "return_date DATE NOT NULL, created_at DATETIME2 NULL, "
                + "invoice_id BIGINT NOT NULL CONSTRAINT fk_br_invoice REFERENCES dbo.invoices(id), "
                + "reason NVARCHAR(500) NULL, created_by NVARCHAR(50) NULL, total BIGINT NOT NULL CONSTRAINT df_br_total DEFAULT 0)",
            "IF OBJECT_ID(N'dbo.book_return_lines', N'U') IS NULL "
                + "CREATE TABLE dbo.book_return_lines ("
                + "id BIGINT IDENTITY(1,1) CONSTRAINT pk_book_return_lines PRIMARY KEY, "
                + "return_id BIGINT NOT NULL CONSTRAINT fk_brl_return REFERENCES dbo.book_returns(id) ON DELETE CASCADE, "
                + "invoice_line_id BIGINT NOT NULL CONSTRAINT fk_brl_il REFERENCES dbo.invoice_lines(id), "
                + "book_id BIGINT NOT NULL CONSTRAINT fk_brl_book REFERENCES dbo.books(id), "
                + "book_code NVARCHAR(20) NULL, book_name NVARCHAR(300) NULL, "
                + "qty INT NOT NULL CONSTRAINT ck_brl_qty CHECK (qty > 0), unit_price BIGINT NOT NULL, amount BIGINT NOT NULL)"
        };
        for (String s : steps) {
            try { jdbc.execute(s); }
            catch (Exception e) { System.err.println("[SchemaMigration] Bỏ qua một bước nâng cấp: " + e.getMessage()); }
        }
    }
}
