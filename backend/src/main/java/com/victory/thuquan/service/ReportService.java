package com.victory.thuquan.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

/** Báo cáo "Bảng tổng hợp hoạt động bán sách" theo đúng mẫu Excel của trung tâm. */
@Service
public class ReportService {

    public record Item(int stt, String code, String name, String unit, long importPrice, long salePrice,
                      int openQty, int impQty, int soldQty, long saleValue) {
        public long openValue()  { return openQty * importPrice; }
        public long impValue()   { return impQty * importPrice; }
        public long costValue()  { return soldQty * importPrice; }
        public int  closeQty()   { return openQty + impQty - soldQty; }
        public long closeValue() { return closeQty() * importPrice; }
        public long profit()     { return saleValue - costValue(); }
    }

    public record Totals(long openQty, long openValue, long impQty, long impValue, long soldQty, long saleValue,
                         long costValue, long closeQty, long closeValue, long profit) {}

    public record Report(int month, int year, String supplierName, List<Item> rows, Totals totals) {
        public String title() {
            String who = supplierName == null ? "" : " " + supplierName.toUpperCase();
            return "BẢNG TỔNG HỢP HOẠT ĐỘNG BÁN SÁCH" + who + String.format(" THÁNG %02d/%d", month, year);
        }
        public LocalDate lastDay() { return LocalDate.of(year, month, 1).plusMonths(1).minusDays(1); }
    }

    private final NamedParameterJdbcTemplate jdbc;
    public ReportService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Report build(int month, int year, Long supplierId, String supplierName) {
        LocalDate start = LocalDate.of(year, month, 1), end = start.plusMonths(1);
        String sql = "SELECT b.code, b.name, b.unit, b.import_price, b.sale_price, "
                + "COALESCE(SUM(CASE WHEN m.move_date < :s THEN m.qty ELSE 0 END),0) AS open_qty, "
                + "COALESCE(SUM(CASE WHEN m.move_date >= :s AND m.move_date < :e AND m.move_type NOT IN ('SALE','RETURN') THEN m.qty ELSE 0 END),0) AS imp_qty, "
                + "COALESCE(SUM(CASE WHEN m.move_date >= :s AND m.move_date < :e AND m.move_type IN ('SALE','RETURN') THEN -m.qty ELSE 0 END),0) AS sold_qty, "
                + "COALESCE(SUM(CASE WHEN m.move_date >= :s AND m.move_date < :e AND m.move_type IN ('SALE','RETURN') THEN -m.qty * m.sale_price ELSE 0 END),0) AS sale_value "
                + "FROM books b LEFT JOIN stock_movements m ON m.book_id = b.id "
                + "WHERE 1 = 1 " + (supplierId != null ? "AND b.supplier_id = :sup " : "")
                + "GROUP BY b.id, b.code, b.name, b.unit, b.import_price, b.sale_price "
                + "HAVING SUM(CASE WHEN m.move_date < :e THEN 1 ELSE 0 END) > 0 "
                + "ORDER BY b.code";
        var p = new MapSqlParameterSource().addValue("s", start).addValue("e", end);
        if (supplierId != null) p.addValue("sup", supplierId);
        int[] i = {0};
        List<Item> rows = jdbc.query(sql, p, (rs, n) -> new Item(++i[0], rs.getString("code"), rs.getString("name"),
                rs.getString("unit"), rs.getLong("import_price"), rs.getLong("sale_price"),
                rs.getInt("open_qty"), rs.getInt("imp_qty"), rs.getInt("sold_qty"), rs.getLong("sale_value")));
        Totals t = new Totals(
                rows.stream().mapToLong(Item::openQty).sum(), rows.stream().mapToLong(Item::openValue).sum(),
                rows.stream().mapToLong(Item::impQty).sum(), rows.stream().mapToLong(Item::impValue).sum(),
                rows.stream().mapToLong(Item::soldQty).sum(), rows.stream().mapToLong(Item::saleValue).sum(),
                rows.stream().mapToLong(Item::costValue).sum(),
                rows.stream().mapToLong(Item::closeQty).sum(), rows.stream().mapToLong(Item::closeValue).sum(),
                rows.stream().mapToLong(Item::profit).sum());
        return new Report(month, year, supplierName, rows, t);
    }

    /** Xuất Excel có công thức giống file mẫu (G=F*C, N=F+H-J, P=K-M, dòng tổng dùng SUM). */
    public byte[] toExcel(Report rep, String parent, String center, String place, String preparer, String director) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("BÁO CÁO T" + rep.month());
            Font f = wb.createFont(); f.setFontName("Times New Roman"); f.setFontHeightInPoints((short) 12);
            Font fb = wb.createFont(); fb.setFontName("Times New Roman"); fb.setFontHeightInPoints((short) 12); fb.setBold(true);
            Font ft = wb.createFont(); ft.setFontName("Times New Roman"); ft.setFontHeightInPoints((short) 13); ft.setBold(true);
            DataFormat df = wb.createDataFormat();
            CellStyle title = style(wb, ft, HorizontalAlignment.CENTER, false, false, null);
            CellStyle head = style(wb, fb, HorizontalAlignment.CENTER, true, true, null);
            CellStyle txt = style(wb, f, HorizontalAlignment.LEFT, true, false, null);
            CellStyle ctr = style(wb, f, HorizontalAlignment.CENTER, true, false, null);
            CellStyle numC = style(wb, f, HorizontalAlignment.CENTER, true, false, df.getFormat("#,##0"));
            CellStyle numR = style(wb, f, HorizontalAlignment.RIGHT, true, false, df.getFormat("#,##0"));
            CellStyle numY = style(wb, f, HorizontalAlignment.RIGHT, true, false, df.getFormat("#,##0"));
            numY.setFillForegroundColor(IndexedColors.YELLOW.getIndex()); numY.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle totL = style(wb, fb, HorizontalAlignment.CENTER, true, false, null);
            CellStyle totC = style(wb, fb, HorizontalAlignment.CENTER, true, false, df.getFormat("#,##0"));
            CellStyle totR = style(wb, fb, HorizontalAlignment.RIGHT, true, false, df.getFormat("#,##0"));
            CellStyle plainB = style(wb, fb, HorizontalAlignment.CENTER, false, false, null);
            CellStyle plain = style(wb, f, HorizontalAlignment.CENTER, false, false, null);

            put(sh, 0, 0, parent, plainB); put(sh, 0, 10, "CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", plainB);
            put(sh, 1, 0, center, plainB);  put(sh, 1, 10, "Độc lập - Tự do - Hạnh phúc", plainB);
            sh.addMergedRegion(new CellRangeAddress(0, 0, 0, 4)); sh.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));
            sh.addMergedRegion(new CellRangeAddress(0, 0, 10, 15)); sh.addMergedRegion(new CellRangeAddress(1, 1, 10, 15));
            put(sh, 3, 0, rep.title(), title); sh.addMergedRegion(new CellRangeAddress(3, 3, 0, 15));

            String[] h1 = {"STT", "TÊN SÁCH", "Đơn giá\n nhập", "Đơn giá\n bán", "ĐVT", "TỒN ĐẦU KỲ \n(giá nhập)", "",
                    "Nhập trong kỳ \n(giá nhập)", "", "BÁN TRONG KỲ \n(giá bán)", "", "BÁN TRONG KỲ \n(giá nhập)", "",
                    "TỒN CUỐI KỲ\n (giá nhập)", "", "LỢI NHUẬN"};
            Row r4 = sh.createRow(4); Row r5 = sh.createRow(5);
            r4.setHeightInPoints(45.75f);
            for (int c = 0; c < 16; c++) { put(r4, c, h1[c], head); put(r5, c, "", head); }
            for (int c : new int[]{5, 7, 9, 11, 13}) {
                put(r5, c, "Số lượng", head); put(r5, c + 1, "Giá trị", head);
                sh.addMergedRegion(new CellRangeAddress(4, 4, c, c + 1));
            }
            for (int c : new int[]{0, 1, 2, 3, 4, 15}) sh.addMergedRegion(new CellRangeAddress(4, 5, c, c));

            int first = 7; // dòng Excel (1-based) của sách đầu tiên
            int rn = 6;
            for (ReportService.Item r : rep.rows()) {
                int x = rn + 1; // số dòng Excel 1-based
                Row row = sh.createRow(rn++);
                put(row, 0, r.stt(), ctr); put(row, 1, r.name(), txt);
                put(row, 2, r.importPrice(), numC); put(row, 3, r.salePrice(), numR); put(row, 4, r.unit(), ctr);
                put(row, 5, r.openQty(), numC); formula(row, 6, "F" + x + "*C" + x, numR);
                put(row, 7, r.impQty(), numC);  formula(row, 8, "H" + x + "*C" + x, numR);
                put(row, 9, r.soldQty(), numC); put(row, 10, r.saleValue(), numY);
                formula(row, 11, "J" + x, numC); formula(row, 12, "L" + x + "*C" + x, numR);
                formula(row, 13, "F" + x + "+H" + x + "-J" + x, numC); formula(row, 14, "N" + x + "*C" + x, numR);
                formula(row, 15, "K" + x + "-M" + x, numR);
            }
            int last = rn; // dòng Excel 1-based của sách cuối
            Row tot = sh.createRow(rn++);
            put(tot, 0, "TỔNG CỘNG", totL);
            for (int c = 1; c <= 4; c++) put(tot, c, "", totL);
            sh.addMergedRegion(new CellRangeAddress(tot.getRowNum(), tot.getRowNum(), 0, 4));
            String[] cols = {"F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P"};
            for (int k = 0; k < cols.length; k++) {
                boolean money = k % 2 == 1 || k >= 5 && cols[k].matches("[KMOP]");
                formula(tot, 5 + k, "SUM(" + cols[k] + first + ":" + cols[k] + last + ")", money ? totR : totC);
            }
            LocalDate d = rep.lastDay();
            put(sh, rn + 0, 11, String.format("%s, ngày %02d tháng %02d năm %d", place, d.getDayOfMonth(), d.getMonthValue(), d.getYear()), plain);
            sh.addMergedRegion(new CellRangeAddress(rn, rn, 11, 15));
            put(sh, rn + 1, 0, "LẬP BẢNG", plainB); put(sh, rn + 1, 11, "GIÁM ĐỐC", plainB);
            sh.addMergedRegion(new CellRangeAddress(rn + 1, rn + 1, 0, 3)); sh.addMergedRegion(new CellRangeAddress(rn + 1, rn + 1, 11, 15));
            put(sh, rn + 6, 0, preparer, plainB); put(sh, rn + 6, 11, director, plainB);
            sh.addMergedRegion(new CellRangeAddress(rn + 6, rn + 6, 0, 3)); sh.addMergedRegion(new CellRangeAddress(rn + 6, rn + 6, 11, 15));

            double[] w = {4.4, 38, 9.5, 9.5, 7.5, 7, 12.5, 7, 12.5, 7, 13, 7, 12.5, 7, 13.5, 12.5};
            for (int c = 0; c < w.length; c++) sh.setColumnWidth(c, (int) (w[c] * 256));
            sh.getPrintSetup().setLandscape(true); sh.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
            sh.setFitToPage(true); sh.getPrintSetup().setFitWidth((short) 1); sh.getPrintSetup().setFitHeight((short) 0);
            sh.setRepeatingRows(new CellRangeAddress(4, 5, 0, 15));
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Không xuất được Excel", e);
        }
    }

    private static CellStyle style(Workbook wb, Font f, HorizontalAlignment h, boolean border, boolean wrap, Short fmt) {
        CellStyle s = wb.createCellStyle();
        s.setFont(f); s.setAlignment(h); s.setVerticalAlignment(VerticalAlignment.CENTER); s.setWrapText(wrap);
        if (border) { s.setBorderTop(BorderStyle.THIN); s.setBorderBottom(BorderStyle.THIN); s.setBorderLeft(BorderStyle.THIN); s.setBorderRight(BorderStyle.THIN); }
        if (fmt != null) s.setDataFormat(fmt);
        return s;
    }
    private static void put(Sheet sh, int r, int c, Object v, CellStyle st) {
        Row row = sh.getRow(r) != null ? sh.getRow(r) : sh.createRow(r);
        put(row, c, v, st);
    }
    private static void put(Row row, int c, Object v, CellStyle st) {
        Cell cell = row.createCell(c);
        if (v instanceof Number n) cell.setCellValue(n.doubleValue()); else cell.setCellValue(String.valueOf(v));
        cell.setCellStyle(st);
    }
    private static void formula(Row row, int c, String f, CellStyle st) {
        Cell cell = row.createCell(c); cell.setCellFormula(f); cell.setCellStyle(st);
    }
}
