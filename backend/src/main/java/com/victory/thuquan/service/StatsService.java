package com.victory.thuquan.service;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thống kê doanh thu và số lượng bán, lấy từ sổ kho (gồm cả số liệu bán đã nhập từ Excel).
 * Trả sách (RETURN) được trừ vào doanh thu và số lượng bán.
 */
@Service
public class StatsService {
    /** Điều kiện chung: các biến động kho tính vào bán hàng. */
    private static final String SOLD = "move_type IN ('SALE','RETURN')";

    public record Total(long revenue, long qty) {}
    public record MonthRow(int month, long revenue, long qty) {}
    public record ShareRow(Long id, String name, long value) {}

    private final NamedParameterJdbcTemplate jdbc;
    public StatsService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static MapSqlParameterSource range(LocalDate from, LocalDate to) {
        return new MapSqlParameterSource().addValue("f", from).addValue("t", to);
    }

    /** Doanh thu và số lượng bán trong [from, to). */
    public Total totals(LocalDate from, LocalDate toExclusive) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(-qty * sale_price),0) AS revenue, COALESCE(SUM(-qty),0) AS qty "
                        + "FROM stock_movements WHERE " + SOLD + " AND move_date >= :f AND move_date < :t",
                range(from, toExclusive), (rs, n) -> new Total(rs.getLong("revenue"), rs.getLong("qty")));
    }

    /** Ngày bán hàng đầu tiên trong sổ kho (null nếu chưa có), dùng để biết kỳ so sánh có dữ liệu hay không. */
    public LocalDate firstSaleDate() {
        return jdbc.getJdbcTemplate().query("SELECT MIN(move_date) FROM stock_movements WHERE " + SOLD, rs -> {
            if (!rs.next()) return null;
            java.sql.Date d = rs.getDate(1);
            return d == null ? null : d.toLocalDate();
        });
    }

    /** Trong [from, to) có số liệu bán nhập từ file Excel (không gắn với hóa đơn nào) hay không. */
    public boolean hasImportedSales(LocalDate from, LocalDate toExclusive) {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE move_type = 'SALE' AND invoice_id IS NULL "
                + "AND move_date >= :f AND move_date < :t", range(from, toExclusive), Long.class);
        return n != null && n > 0;
    }

    public long revenue(LocalDate from, LocalDate toExclusive) { return totals(from, toExclusive).revenue(); }

    public long invoiceCount(LocalDate from, LocalDate toExclusive) {
        Long v = jdbc.queryForObject("SELECT COUNT(*) FROM invoices WHERE invoice_date >= :f AND invoice_date < :t",
                range(from, toExclusive), Long.class);
        return v == null ? 0 : v;
    }

    /** Tất cả sách bán được trong khoảng [from, to): mã, tên, số lượng, doanh thu (sắp theo mã sách). */
    public List<Map<String, Object>> soldBooks(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT b.code AS code, b.name AS name, SUM(-m.qty) AS qty, SUM(-m.qty * m.sale_price) AS revenue "
                        + "FROM stock_movements m JOIN books b ON b.id = m.book_id "
                        + "WHERE m." + SOLD + " AND m.move_date >= :f AND m.move_date < :t "
                        + "GROUP BY b.id, b.code, b.name HAVING SUM(-m.qty) <> 0 ORDER BY b.code", range(from, to));
    }

    public List<Map<String, Object>> topBooks(LocalDate from, LocalDate to) {
        return jdbc.queryForList("SELECT TOP 10 b.code AS code, b.name AS name, SUM(-m.qty) AS qty, SUM(-m.qty * m.sale_price) AS revenue "
                        + "FROM stock_movements m JOIN books b ON b.id = m.book_id "
                        + "WHERE m." + SOLD + " AND m.move_date >= :f AND m.move_date < :t "
                        + "GROUP BY b.id, b.code, b.name HAVING SUM(-m.qty) > 0 ORDER BY qty DESC, revenue DESC", range(from, to));
    }

    /**
     * Thị phần theo nhà cung cấp. metric: sold_revenue (doanh thu bán), sold_qty (số lượng bán),
     * import_value (giá trị nhập = số lượng nhập x giá nhập hiện tại), import_qty (số lượng nhập), stock_qty (tồn kho hiện tại).
     * Trừ stock_qty, các chỉ tiêu tính trong khoảng [from, to).
     */
    public List<ShareRow> supplierShare(String metric, LocalDate from, LocalDate to) {
        String sql;
        if ("stock_qty".equals(metric)) {
            sql = "SELECT s.id, s.name, COALESCE(SUM(b.stock),0) AS v FROM suppliers s "
                + "LEFT JOIN books b ON b.supplier_id = s.id AND b.active = 1 GROUP BY s.id, s.name ORDER BY v DESC, s.name";
        } else {
            String cond, expr;
            switch (metric) {
                case "sold_revenue" -> { cond = "m." + SOLD; expr = "-m.qty * m.sale_price"; }
                case "sold_qty" -> { cond = "m." + SOLD; expr = "-m.qty"; }
                case "import_value" -> { cond = "m.move_type = 'IMPORT'"; expr = "m.qty * b.import_price"; }
                case "import_qty" -> { cond = "m.move_type = 'IMPORT'"; expr = "m.qty"; }
                default -> throw new IllegalArgumentException("Chỉ tiêu thống kê không hợp lệ");
            }
            sql = "SELECT s.id, s.name, COALESCE(SUM(" + expr + "),0) AS v FROM suppliers s "
                + "LEFT JOIN books b ON b.supplier_id = s.id "
                + "LEFT JOIN stock_movements m ON m.book_id = b.id AND " + cond + " AND m.move_date >= :f AND m.move_date < :t "
                + "GROUP BY s.id, s.name ORDER BY v DESC, s.name";
        }
        return jdbc.query(sql, range(from, to), (rs, n) -> new ShareRow(rs.getLong("id"), rs.getString("name"), rs.getLong("v")));
    }

    /** Doanh thu và số lượng của 12 tháng trong năm, có thể lọc theo một cuốn sách (bookId = null: tất cả sách). */
    public List<MonthRow> monthly(int year, Long bookId) {
        MapSqlParameterSource p = range(LocalDate.of(year, 1, 1), LocalDate.of(year + 1, 1, 1));
        String sql = "SELECT MONTH(move_date) AS m, COALESCE(SUM(-qty * sale_price),0) AS revenue, COALESCE(SUM(-qty),0) AS qty "
                + "FROM stock_movements WHERE " + SOLD + " AND move_date >= :f AND move_date < :t"
                + (bookId != null ? " AND book_id = :b" : "") + " GROUP BY MONTH(move_date)";
        if (bookId != null) p.addValue("b", bookId);
        Map<Integer, MonthRow> byMonth = new HashMap<>();
        jdbc.query(sql, p, (org.springframework.jdbc.core.RowCallbackHandler) rs ->
                byMonth.put(rs.getInt("m"), new MonthRow(rs.getInt("m"), rs.getLong("revenue"), rs.getLong("qty"))));
        List<MonthRow> out = new ArrayList<>();
        for (int m = 1; m <= 12; m++) out.add(byMonth.getOrDefault(m, new MonthRow(m, 0, 0)));
        return out;
    }
}
