package com.victory.thuquan.service;

import com.victory.thuquan.security.ClientIp;
import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Nhật ký hoạt động: ghi lại ai làm gì, lúc nào (giờ Thành phố Hồ Chí Minh). */
@Service
public class ActivityLogService {
    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    public static final String LOGIN = "Đăng nhập", LOGIN_FAIL = "Đăng nhập thất bại", LOGOUT = "Đăng xuất",
            INVOICE_CREATE = "Lập hóa đơn", INVOICE_VIEW = "Xem / in hóa đơn", RETURN_CREATE = "Trả sách",
            BOOK_CREATE = "Thêm sách", BOOK_UPDATE = "Sửa sách", BOOK_DELETE = "Xóa sách",
            RECEIPT_CREATE = "Lập phiếu nhập kho",
            CATEGORY_ADD = "Thêm thể loại", CATEGORY_RENAME = "Sửa thể loại", CATEGORY_DELETE = "Xóa thể loại",
            SUPPLIER_ADD = "Thêm nhà cung cấp", SUPPLIER_RENAME = "Sửa nhà cung cấp", SUPPLIER_DELETE = "Xóa nhà cung cấp",
            REPORT_VIEW = "Xem báo cáo", REPORT_EXPORT = "Xuất báo cáo Excel",
            USER_CREATE = "Tạo tài khoản", USER_UPDATE = "Sửa tài khoản", SETTINGS_UPDATE = "Sửa cấu hình";

    public record LogRow(Long id, LocalDateTime createdAt, String username, String role, String action, String detail, String ip) {}
    public record DayRow(String date, long logins, long users, long actions) {}
    public record Traffic(long loginsToday, long usersToday, long actionsToday, List<DayRow> days) {}

    private final NamedParameterJdbcTemplate jdbc;

    public ActivityLogService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public static LocalDateTime now() { return LocalDateTime.now(VN); }
    public static LocalDate today() { return LocalDate.now(VN); }

    /** Số tiền dạng 1.234.000 */
    public static String vnd(long n) { return String.format(Locale.GERMANY, "%,d", n); }

    /** Tạo bảng nếu chưa có (bảng này cũng nằm trong database/database.sql). */
    @PostConstruct
    void ensureTable() {
        try {
            var t = jdbc.getJdbcTemplate();
            t.execute("IF OBJECT_ID(N'dbo.activity_logs', N'U') IS NULL "
                    + "CREATE TABLE dbo.activity_logs ("
                    + "id BIGINT IDENTITY(1,1) CONSTRAINT pk_activity_logs PRIMARY KEY, "
                    + "created_at DATETIME2 NOT NULL, username NVARCHAR(50) NOT NULL, role NVARCHAR(20) NOT NULL, "
                    + "action NVARCHAR(60) NOT NULL, detail NVARCHAR(2000) NOT NULL, ip NVARCHAR(64) NOT NULL)");
            t.execute("IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_activity_created' AND object_id = OBJECT_ID(N'dbo.activity_logs')) "
                    + "CREATE INDEX ix_activity_created ON dbo.activity_logs(created_at)");
        } catch (Exception e) {
            System.err.println("[ActivityLog] Không tạo được bảng activity_logs: " + e.getMessage());
        }
    }

    /** Ghi nhật ký cho người đang đăng nhập (lấy từ phiên hiện tại). */
    public void log(String action, String detail) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        String user = a == null ? "" : a.getName();
        String role = a == null ? "" : a.getAuthorities().stream().map(g -> g.getAuthority().replace("ROLE_", "")).findFirst().orElse("");
        logAs(user, role, action, detail);
    }

    /** Ghi nhật ký với tên người dùng chỉ định (dùng khi đăng nhập). Không bao giờ làm hỏng thao tác chính. */
    public void logAs(String username, String role, String action, String detail) {
        try {
            String ip = "";
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes sra) ip = ClientIp.of(sra.getRequest());
            jdbc.update("INSERT INTO activity_logs (created_at, username, role, action, detail, ip) "
                            + "VALUES (:t, :u, :r, :a, :d, :ip)",
                    new MapSqlParameterSource().addValue("t", now())
                            .addValue("u", cut(username, 50)).addValue("r", cut(role, 20))
                            .addValue("a", cut(action, 60)).addValue("d", cut(detail, 2000)).addValue("ip", cut(ip, 64)));
        } catch (Exception e) {
            System.err.println("[ActivityLog] Không ghi được nhật ký: " + e.getMessage());
        }
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    public Map<String, Object> query(String user, String action, LocalDate from, LocalDate to, String q, int page, int size) {
        StringBuilder w = new StringBuilder(" WHERE 1 = 1");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(user)) { w.append(" AND username = :u"); p.addValue("u", user.trim()); }
        if (has(action)) { w.append(" AND action = :a"); p.addValue("a", action.trim()); }
        if (from != null) { w.append(" AND created_at >= :f"); p.addValue("f", from.atStartOfDay()); }
        if (to != null) { w.append(" AND created_at < :t"); p.addValue("t", to.plusDays(1).atStartOfDay()); }
        if (has(q)) { w.append(" AND (detail LIKE :q OR action LIKE :q OR username LIKE :q)"); p.addValue("q", "%" + q.trim() + "%"); }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM activity_logs" + w, p, Long.class);
        int sz = Math.min(Math.max(size, 1), 200), pg = Math.max(page, 1);
        p.addValue("off", (pg - 1) * sz).addValue("size", sz);
        List<LogRow> items = jdbc.query("SELECT id, created_at, username, role, action, detail, ip FROM activity_logs" + w
                        + " ORDER BY created_at DESC, id DESC OFFSET :off ROWS FETCH NEXT :size ROWS ONLY", p,
                (rs, n) -> new LogRow(rs.getLong("id"), rs.getObject("created_at", LocalDateTime.class),
                        rs.getString("username"), rs.getString("role"), rs.getString("action"),
                        rs.getString("detail"), rs.getString("ip")));
        Map<String, Object> out = new HashMap<>();
        out.put("items", items); out.put("total", total == null ? 0 : total); out.put("page", pg); out.put("size", sz);
        return out;
    }

    /** Số lần từng loại thao tác trong bộ lọc (dùng khi xem riêng một tài khoản). */
    public List<Map<String, Object>> summary(String user, LocalDate from, LocalDate to) {
        StringBuilder w = new StringBuilder(" WHERE 1 = 1");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (has(user)) { w.append(" AND username = :u"); p.addValue("u", user.trim()); }
        if (from != null) { w.append(" AND created_at >= :f"); p.addValue("f", from.atStartOfDay()); }
        if (to != null) { w.append(" AND created_at < :t"); p.addValue("t", to.plusDays(1).atStartOfDay()); }
        return jdbc.queryForList("SELECT action, COUNT(*) AS cnt FROM activity_logs" + w + " GROUP BY action ORDER BY cnt DESC, action", p);
    }

    public List<String> actions() {
        return jdbc.getJdbcTemplate().queryForList("SELECT DISTINCT action FROM activity_logs ORDER BY action", String.class);
    }

    /** Lượt đăng nhập, số người dùng và số thao tác: hôm nay và 7 ngày gần nhất (giờ Việt Nam). */
    public Traffic traffic() {
        LocalDate today = today(), first = today.minusDays(6);
        MapSqlParameterSource p = new MapSqlParameterSource().addValue("login", LOGIN).addValue("logout", LOGOUT)
                .addValue("fail", LOGIN_FAIL).addValue("f", first.atStartOfDay()).addValue("t", today.plusDays(1).atStartOfDay());
        Map<LocalDate, DayRow> byDay = new HashMap<>();
        jdbc.query("SELECT CAST(created_at AS date) AS d, "
                + "SUM(CASE WHEN action = :login THEN 1 ELSE 0 END) AS logins, "
                + "COUNT(DISTINCT CASE WHEN action = :login THEN username END) AS users, "
                + "SUM(CASE WHEN action NOT IN (:login, :logout, :fail) THEN 1 ELSE 0 END) AS actions "
                + "FROM activity_logs WHERE created_at >= :f AND created_at < :t GROUP BY CAST(created_at AS date)", p,
                (RowCallbackHandler) rs -> {
                    LocalDate d = rs.getObject("d", LocalDate.class);
                    byDay.put(d, new DayRow(d.toString(), rs.getLong("logins"), rs.getLong("users"), rs.getLong("actions")));
                });
        List<DayRow> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {   // ngày mới nhất ở đầu danh sách
            LocalDate d = today.minusDays(i);
            days.add(byDay.getOrDefault(d, new DayRow(d.toString(), 0, 0, 0)));
        }
        DayRow t = days.get(0);
        return new Traffic(t.logins(), t.users(), t.actions(), days);
    }
}
