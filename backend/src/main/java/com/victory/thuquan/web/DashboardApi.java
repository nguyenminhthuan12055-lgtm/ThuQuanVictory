package com.victory.thuquan.web;

import com.victory.thuquan.domain.Book;
import com.victory.thuquan.repo.BookRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.SlotService;
import com.victory.thuquan.service.StatsService;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dashboard: chỉ ADMIN và MANAGER (cấu hình trong SecurityConfig: /api/dashboard/**). */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardApi {
    public record LowBook(String code, String name, int stock) {
        static LowBook of(Book b) { return new LowBook(b.getCode(), b.getName(), b.getStock()); }
    }
    public record Compare(String label, long revenue, long qty, boolean hasData) {}
    public record Period(String key, String label, String from, String to, long revenue, long qty, boolean imported, List<Compare> compares) {}

    private final StatsService stats;
    private final SlotService slots;
    private final BookRepo books;

    public DashboardApi(StatsService stats, SlotService slots, BookRepo books) {
        this.stats = stats; this.slots = slots; this.books = books;
    }

    /** Kỳ so sánh có dữ liệu thật khi kết thúc sau tháng đầu tiên có số liệu bán hàng; ngược lại là "chưa có dữ liệu", không phải số 0. */
    private Compare compare(String label, LocalDate from, LocalDate toExclusive, LocalDate dataStart) {
        StatsService.Total t = stats.totals(from, toExclusive);
        boolean hasData = dataStart != null && toExclusive.isAfter(dataStart);
        return new Compare(label, t.revenue(), t.qty(), hasData);
    }

    /** Khoảng [from, from + days) nhưng không vượt quá hết tháng chứa from (để so sánh cùng kỳ khi tháng ngắn hơn). */
    private static LocalDate capMonth(LocalDate from, int days) {
        LocalDate end = from.plusDays(days), monthEnd = from.plusMonths(1);
        return end.isAfter(monthEnd) ? monthEnd : end;
    }

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");

    /**
     * Tình trạng tại ngày được chọn (mặc định hôm nay) và so sánh cùng kỳ: chính ngày đó,
     * tháng chứa ngày đó (từ ngày 1 đến ngày đó) và năm chứa ngày đó (từ 1/1 đến ngày đó).
     */
    @GetMapping
    public Map<String, Object> summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate today = ActivityLogService.today();
        LocalDate ref = date == null ? today : date;
        boolean isToday = ref.equals(today);
        LocalDate next = ref.plusDays(1);
        LocalDate firstSale = stats.firstSaleDate();
        LocalDate dataStart = firstSale == null ? null : firstSale.withDayOfMonth(1);

        // Ngày: so với ngày hôm trước và cùng thứ của tuần trước
        StatsService.Total d = stats.totals(ref, next);
        Period day = new Period("day", isToday ? "Hôm nay" : "Ngày " + ref.format(DMY), ref.toString(), ref.toString(),
                d.revenue(), d.qty(), stats.hasImportedSales(ref, next), List.of(
                compare(isToday ? "Hôm qua" : "Ngày hôm trước (" + ref.minusDays(1).format(DMY) + ")", ref.minusDays(1), ref, dataStart),
                compare("Cùng thứ tuần trước", ref.minusWeeks(1), ref.minusWeeks(1).plusDays(1), dataStart)));

        // Tháng (từ ngày 1 đến ngày được chọn): so với cùng kỳ tháng trước và cùng kỳ năm trước
        LocalDate mStart = ref.withDayOfMonth(1);
        int mDays = ref.getDayOfMonth();
        StatsService.Total m = stats.totals(mStart, next);
        LocalDate pm = mStart.minusMonths(1), ly = mStart.minusYears(1);
        Period month = new Period("month",
                isToday ? "Tháng này (từ ngày 1 đến nay)" : "Tháng " + ref.getMonthValue() + "/" + ref.getYear() + " (từ ngày 1 đến ngày " + ref.format(DM) + ")",
                mStart.toString(), ref.toString(), m.revenue(), m.qty(), stats.hasImportedSales(mStart, next), List.of(
                compare("Cùng kỳ tháng trước", pm, capMonth(pm, mDays), dataStart),
                compare("Cùng kỳ năm trước", ly, capMonth(ly, mDays), dataStart)));

        // Năm (từ 1/1 đến ngày được chọn): so với cùng kỳ năm trước
        LocalDate yStart = ref.withDayOfYear(1);
        StatsService.Total y = stats.totals(yStart, next);
        LocalDate lyStart = yStart.minusYears(1);
        Period year = new Period("year",
                isToday ? "Năm nay (từ 1/1 đến nay)" : "Năm " + ref.getYear() + " (từ 1/1 đến ngày " + ref.format(DM) + ")",
                yStart.toString(), ref.toString(), y.revenue(), y.qty(), stats.hasImportedSales(yStart, next), List.of(
                compare("Cùng kỳ năm trước", lyStart, ref.minusYears(1).plusDays(1), dataStart)));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ref", ref.toString());
        out.put("isToday", isToday);
        out.put("periods", List.of(day, month, year));
        out.put("dataFrom", firstSale == null ? null : String.format("%02d/%d", firstSale.getMonthValue(), firstSale.getYear()));
        out.put("invoicesOnDate", stats.invoiceCount(ref, next));
        out.put("bookCount", books.countByActiveTrue());
        out.put("lowCount", books.countLowStock());
        out.put("lowBooks", books.lowStock(PageRequest.of(0, 8)).stream().map(LowBook::of).toList());
        return out;
    }

    /** Doanh thu, số lượng và danh sách sách đã bán trong một ngày bất kỳ. */
    @GetMapping("/day")
    public Map<String, Object> day(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate d = date == null ? ActivityLogService.today() : date;
        StatsService.Total t = stats.totals(d, d.plusDays(1));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("date", d.toString());
        out.put("revenue", t.revenue());
        out.put("qty", t.qty());
        out.put("invoices", stats.invoiceCount(d, d.plusDays(1)));
        out.put("imported", stats.hasImportedSales(d, d.plusDays(1)));
        out.put("products", stats.soldBooks(d, d.plusDays(1)));
        return out;
    }

    /** Biểu đồ 12 tháng: doanh thu và số lượng, lọc theo năm và theo sách. */
    @GetMapping("/monthly")
    public Map<String, Object> monthly(@RequestParam(required = false) Integer year, @RequestParam(required = false) Long bookId) {
        int y = year == null ? ActivityLogService.today().getYear() : year;
        List<StatsService.MonthRow> months = stats.monthly(y, bookId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("year", y);
        out.put("bookId", bookId);
        out.put("months", months);
        out.put("totalRevenue", months.stream().mapToLong(StatsService.MonthRow::revenue).sum());
        out.put("totalQty", months.stream().mapToLong(StatsService.MonthRow::qty).sum());
        return out;
    }

    private static final Map<String, String[]> SHARE_METRICS = Map.of(
            "sold_revenue", new String[]{"Doanh thu bán ra", "đ"},
            "sold_qty", new String[]{"Số lượng bán ra", "quyển"},
            "import_value", new String[]{"Giá trị nhập kho", "đ"},
            "import_qty", new String[]{"Số lượng nhập kho", "quyển"},
            "stock_qty", new String[]{"Tồn kho hiện tại", "quyển"});

    /** Thị phần theo nhà cung cấp. period: all (toàn bộ), year (một năm) hoặc month (một tháng). */
    @GetMapping("/supplier-share")
    public Map<String, Object> supplierShare(@RequestParam(defaultValue = "sold_revenue") String metric,
                                             @RequestParam(defaultValue = "year") String period,
                                             @RequestParam(required = false) Integer year,
                                             @RequestParam(required = false) Integer month) {
        String[] info = SHARE_METRICS.get(metric);
        if (info == null) throw new IllegalArgumentException("Chỉ tiêu thống kê không hợp lệ");
        LocalDate today = ActivityLogService.today();
        int y = year == null ? today.getYear() : year;
        int mo = Math.min(Math.max(month == null ? today.getMonthValue() : month, 1), 12);
        LocalDate from, to;
        switch (period) {
            case "month" -> { from = LocalDate.of(y, mo, 1); to = from.plusMonths(1); }
            case "all" -> { from = LocalDate.of(2000, 1, 1); to = LocalDate.of(2100, 1, 1); }
            default -> { period = "year"; from = LocalDate.of(y, 1, 1); to = from.plusYears(1); }
        }
        List<StatsService.ShareRow> items = stats.supplierShare(metric, from, to);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("metric", metric); out.put("label", info[0]); out.put("unit", info[1]);
        out.put("period", period); out.put("year", y); out.put("month", mo);
        out.put("total", items.stream().mapToLong(StatsService.ShareRow::value).sum());
        out.put("items", items);
        return out;
    }

    /** Khối lượng sách bán theo 11 khung giờ trong tuần, theo từng năm (mặc định: năm hiện tại). */
    @GetMapping("/slots")
    public SlotService.Response slots(@RequestParam(required = false) List<Integer> years) {
        List<Integer> ys = (years == null || years.isEmpty())
                ? List.of(ActivityLogService.today().getYear())
                : years.stream().distinct().limit(8).toList();
        return slots.compute(ys);
    }
}
