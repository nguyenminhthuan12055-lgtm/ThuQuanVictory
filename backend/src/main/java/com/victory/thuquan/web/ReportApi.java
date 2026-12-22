package com.victory.thuquan.web;

import com.victory.thuquan.domain.Supplier;
import com.victory.thuquan.repo.SupplierRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.ReportService;
import com.victory.thuquan.service.SettingService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportApi {
    public record RowDto(int stt, String code, String name, String unit, long importPrice, long salePrice,
                         int openQty, long openValue, int impQty, long impValue, int soldQty, long saleValue,
                         long costValue, int closeQty, long closeValue, long profit) {
        static RowDto of(ReportService.Item r) {
            return new RowDto(r.stt(), r.code(), r.name(), r.unit(), r.importPrice(), r.salePrice(),
                    r.openQty(), r.openValue(), r.impQty(), r.impValue(), r.soldQty(), r.saleValue(),
                    r.costValue(), r.closeQty(), r.closeValue(), r.profit());
        }
    }
    public record ReportDto(String title, int month, int year, String supplierName, String lastDay,
                            List<RowDto> rows, ReportService.Totals totals, Map<String, String> header) {}

    private final ReportService reports;
    private final SupplierRepo sups;
    private final SettingService settings;
    private final ActivityLogService activity;

    public ReportApi(ReportService reports, SupplierRepo sups, SettingService settings, ActivityLogService activity) {
        this.reports = reports; this.sups = sups; this.settings = settings; this.activity = activity;
    }

    /** Báo cáo tháng theo mẫu Excel: dùng để xem và in. */
    @GetMapping
    public ReportDto get(@RequestParam int month, @RequestParam int year, @RequestParam(required = false) Long supplierId) {
        ReportService.Report rep = build(month, year, supplierId);
        activity.log(ActivityLogService.REPORT_VIEW, label(rep));
        return new ReportDto(rep.title(), rep.month(), rep.year(), rep.supplierName(), rep.lastDay().toString(),
                rep.rows().stream().map(RowDto::of).toList(), rep.totals(), settings.all());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam int month, @RequestParam int year, @RequestParam(required = false) Long supplierId) {
        ReportService.Report rep = build(month, year, supplierId);
        activity.log(ActivityLogService.REPORT_EXPORT, label(rep));
        byte[] data = reports.toExcel(rep, settings.get("org.parent"), settings.get("org.name"), settings.get("report.place"),
                settings.get("report.preparer"), settings.get("report.director"));
        String name = String.format("BAO_CAO_THU_QUAN_THANG_%02d_%d%s.xlsx", month, year,
                rep.supplierName() == null ? "" : "_" + rep.supplierName().replaceAll("[^A-Za-z0-9]", ""));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }

    private static String label(ReportService.Report rep) {
        return "Báo cáo tháng " + rep.month() + "/" + rep.year() + " | nhà cung cấp: " + (rep.supplierName() == null ? "tất cả" : rep.supplierName());
    }

    private ReportService.Report build(int month, int year, Long supplierId) {
        if (month < 1 || month > 12) throw new IllegalArgumentException("Tháng không hợp lệ");
        String supName = supplierId == null ? null : sups.findById(supplierId).map(Supplier::getName).orElse(null);
        return reports.build(month, year, supName == null ? null : supplierId, supName);
    }
}
