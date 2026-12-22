package com.victory.thuquan.web;

import com.victory.thuquan.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsApi {
    private final StatsService stats;
    public StatsApi(StatsService stats) { this.stats = stats; }

    /**
     * type = day   : một ngày (year, month, day)
     *        month : một tháng (year, month)
     *        year  : một năm (year)
     * Trả về tổng doanh thu, tất cả sách bán được trong kỳ và Top 10 sách bán chạy trong kỳ.
     */
    @GetMapping
    public Map<String, Object> get(@RequestParam(defaultValue = "day") String type,
                                   @RequestParam(required = false) Integer year,
                                   @RequestParam(required = false) Integer month,
                                   @RequestParam(required = false) Integer day) {
        LocalDate now = com.victory.thuquan.service.ActivityLogService.today();
        int y = year == null ? now.getYear() : year;
        int mo = Math.min(Math.max(month == null ? now.getMonthValue() : month, 1), 12);
        int d = Math.min(Math.max(day == null ? now.getDayOfMonth() : day, 1), YearMonth.of(y, mo).lengthOfMonth());
        if (!List.of("day", "month", "year").contains(type)) type = "day";

        LocalDate from, to;
        switch (type) {
            case "day" -> { from = LocalDate.of(y, mo, d); to = from.plusDays(1); }
            case "month" -> { from = LocalDate.of(y, mo, 1); to = from.plusMonths(1); }
            default -> { from = LocalDate.of(y, 1, 1); to = from.plusYears(1); }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("type", type); out.put("year", y); out.put("month", mo); out.put("day", d);
        out.put("total", stats.revenue(from, to));
        out.put("products", stats.soldBooks(from, to));
        out.put("top", stats.topBooks(from, to));
        return out;
    }
}
