package com.victory.thuquan.service;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Thống kê khối lượng sách bán theo 11 khung giờ trong tuần:
 *  - Thứ 7 - CN: Ca 1 (7h-8h30), Ca 2 (8h30-11h), Ca 3 (13h-15h), Ca 4 (15h-17h): 4 khung
 *  - Ca tối 17h-20h của từng ngày Thứ 2 đến Chủ nhật: 7 khung
 * Tính theo giờ lập hóa đơn (giờ Thành phố Hồ Chí Minh), trừ phần khách đã trả.
 */
@Service
public class SlotService {
    public record Slot(String key, String days, String name, String time, LocalTime from, LocalTime to) {}
    public record Meta(String key, String days, String name, String time) {}
    /** Số quyển của từng khung giờ trong một năm. hasData = năm đó có ít nhất một hóa đơn. */
    public record YearResult(int year, boolean hasData, Map<String, Long> qty, long outside, long total) {}
    public record Response(List<Meta> slots, List<YearResult> years, List<Integer> dataYears) {}

    private static final List<Slot> WEEKEND = List.of(
            new Slot("W1", "Thứ 7 - CN", "Ca 1", "7h00 - 8h30", LocalTime.of(7, 0), LocalTime.of(8, 30)),
            new Slot("W2", "Thứ 7 - CN", "Ca 2", "8h30 - 11h00", LocalTime.of(8, 30), LocalTime.of(11, 0)),
            new Slot("W3", "Thứ 7 - CN", "Ca 3", "13h00 - 15h00", LocalTime.of(13, 0), LocalTime.of(15, 0)),
            new Slot("W4", "Thứ 7 - CN", "Ca 4", "15h00 - 17h00", LocalTime.of(15, 0), LocalTime.of(17, 0)));
    private static final String[] DAY_NAME = {"", "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};
    private static final LocalTime EVE_FROM = LocalTime.of(17, 0), EVE_TO = LocalTime.of(20, 0);

    private final NamedParameterJdbcTemplate jdbc;
    public SlotService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Khung giờ của một thời điểm, hoặc null nếu nằm ngoài các ca. */
    static String keyOf(LocalDateTime t) {
        DayOfWeek d = t.getDayOfWeek();
        LocalTime x = t.toLocalTime();
        if (d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY) {
            for (Slot s : WEEKEND) if (!x.isBefore(s.from()) && x.isBefore(s.to())) return s.key();
        }
        if (!x.isBefore(EVE_FROM) && x.isBefore(EVE_TO)) return "E" + d.getValue();   // 1 = Thứ 2 ... 7 = Chủ nhật
        return null;
    }

    /** Danh sách 11 khung giờ theo thứ tự hiển thị mặc định. */
    private static List<Meta> metas() {
        List<Meta> list = new ArrayList<>();
        for (Slot sl : WEEKEND) list.add(new Meta(sl.key(), sl.days(), sl.name(), sl.time()));
        for (int d = 1; d <= 7; d++) list.add(new Meta("E" + d, DAY_NAME[d], "Ca tối", "17h00 - 20h00"));
        return list;
    }

    /** Số quyển theo 11 khung giờ cho từng năm được yêu cầu (năm không có hóa đơn nào thì hasData = false). */
    public Response compute(List<Integer> requested) {
        Set<Integer> want = new LinkedHashSet<>(requested);
        Map<Integer, Map<String, Long>> qty = new HashMap<>();
        Map<Integer, Long> outside = new HashMap<>();
        Set<Integer> dataYears = new TreeSet<>();
        jdbc.query("SELECT i.created_at AS sold_at, SUM(l.qty - l.returned_qty) AS qty "
                        + "FROM invoices i JOIN invoice_lines l ON l.invoice_id = i.id GROUP BY i.id, i.created_at",
                new MapSqlParameterSource(), (RowCallbackHandler) rs -> {
                    LocalDateTime at = rs.getObject("sold_at", LocalDateTime.class);
                    int y = at.getYear();
                    dataYears.add(y);
                    if (!want.contains(y)) return;
                    long q = rs.getLong("qty");
                    String k = keyOf(at);
                    if (k == null) outside.merge(y, q, Long::sum);
                    else qty.computeIfAbsent(y, x -> new HashMap<>()).merge(k, q, Long::sum);
                });
        List<Meta> metas = metas();
        List<YearResult> years = new ArrayList<>();
        for (int y : want) {
            Map<String, Long> m = new LinkedHashMap<>();
            long sum = 0;
            for (Meta mt : metas) {
                long v = qty.getOrDefault(y, Map.of()).getOrDefault(mt.key(), 0L);
                m.put(mt.key(), v);
                sum += v;
            }
            long out = outside.getOrDefault(y, 0L);
            years.add(new YearResult(y, dataYears.contains(y), m, out, sum + out));
        }
        return new Response(metas, years, new ArrayList<>(dataYears));
    }
}
