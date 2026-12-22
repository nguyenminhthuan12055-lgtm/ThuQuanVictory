package com.victory.thuquan.web;

import com.victory.thuquan.domain.Book;
import com.victory.thuquan.repo.BookRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.BookService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/books")
public class BookApi {
    public record BookDto(Long id, String code, String name, Long categoryId, String categoryName,
                          Long supplierId, String supplierName, String unit,
                          long importPrice, long salePrice, int stock, int minStock) {
        /** withCost=false: ẩn giá nhập (dùng cho nhân viên bán hàng). */
        static BookDto of(Book b, boolean withCost) {
            return new BookDto(b.getId(), b.getCode(), b.getName(), b.getCategory().getId(), b.getCategory().getName(),
                    b.getSupplier().getId(), b.getSupplier().getName(), b.getUnit(),
                    withCost ? b.getImportPrice() : 0, b.getSalePrice(), b.getStock(), b.getMinStock());
        }
    }
    public record BookRequest(String name, Long categoryId, Long supplierId, String unit,
                              Long importPrice, Long salePrice, Integer minStock, Integer initialStock) {}

    private final BookRepo books;
    private final BookService service;
    private final ActivityLogService activity;

    public BookApi(BookRepo books, BookService service, ActivityLogService activity) {
        this.books = books; this.service = service; this.activity = activity;
    }

    /** Tra cứu khi bán hàng: mã, tên, thể loại, nhà cung cấp, tồn kho, đơn giá (mọi vai trò, không có giá nhập). */
    @GetMapping("/search")
    public List<BookDto> search(@RequestParam(defaultValue = "") String q) {
        return books.search(q.trim(), PageRequest.of(0, 20)).stream().map(b -> BookDto.of(b, false)).toList();
    }

    @GetMapping
    public List<BookDto> list(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long cat,
                              @RequestParam(required = false) Long sup) {
        return books.filter(q.trim(), cat, sup).stream().map(b -> BookDto.of(b, true)).toList();
    }

    @GetMapping("/{id}")
    public BookDto get(@PathVariable Long id) {
        return BookDto.of(books.findById(id).orElseThrow(), true);
    }

    @PostMapping
    public BookDto create(@RequestBody BookRequest r) {
        Book b = service.save(null, r.name(), r.categoryId(), r.supplierId(), r.unit(),
                nz(r.importPrice()), nz(r.salePrice()), r.minStock() == null ? 10 : r.minStock(),
                r.initialStock() == null ? 0 : r.initialStock());
        activity.log(ActivityLogService.BOOK_CREATE, b.getCode() + " - " + b.getName() + " | thể loại " + b.getCategory().getName()
                + ", nhà cung cấp " + b.getSupplier().getName() + ", giá nhập " + ActivityLogService.vnd(b.getImportPrice())
                + " đ, giá bán " + ActivityLogService.vnd(b.getSalePrice()) + " đ, tồn ban đầu " + b.getStock());
        return BookDto.of(b, true);
    }

    @PutMapping("/{id}")
    public BookDto update(@PathVariable Long id, @RequestBody BookRequest r) {
        BookDto before = BookDto.of(books.findById(id).orElseThrow(), true);   // chụp lại giá trị cũ để so sánh
        BookDto after = BookDto.of(service.save(id, r.name(), r.categoryId(), r.supplierId(), r.unit(),
                nz(r.importPrice()), nz(r.salePrice()), r.minStock() == null ? 10 : r.minStock(), 0), true);
        activity.log(ActivityLogService.BOOK_UPDATE, after.code() + " - " + before.name() + " | " + changes(before, after));
        return after;
    }

    /** Xóa nếu chưa có giao dịch, ngược lại chuyển sang ngừng kinh doanh. */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        Book b = books.findById(id).orElseThrow();
        String label = b.getCode() + " - " + b.getName();
        boolean removed = service.delete(id);
        activity.log(ActivityLogService.BOOK_DELETE, (removed ? "Xóa hẳn sách " : "Ngừng kinh doanh sách (đã có giao dịch) ") + label);
        return Map.of("removed", removed);
    }

    private static long nz(Long v) { return v == null ? 0 : v; }

    /** Liệt kê các trường đã thay đổi, ví dụ "Giá bán: 25.000 → 26.000". */
    private static String changes(BookDto a, BookDto b) {
        List<String> c = new ArrayList<>();
        if (!Objects.equals(a.name(), b.name())) c.add("Tên: \"" + a.name() + "\" → \"" + b.name() + "\"");
        if (!Objects.equals(a.categoryName(), b.categoryName())) c.add("Thể loại: " + a.categoryName() + " → " + b.categoryName());
        if (!Objects.equals(a.supplierName(), b.supplierName())) c.add("Nhà cung cấp: " + a.supplierName() + " → " + b.supplierName());
        if (!Objects.equals(a.unit(), b.unit())) c.add("ĐVT: " + a.unit() + " → " + b.unit());
        if (a.importPrice() != b.importPrice()) c.add("Giá nhập: " + ActivityLogService.vnd(a.importPrice()) + " → " + ActivityLogService.vnd(b.importPrice()));
        if (a.salePrice() != b.salePrice()) c.add("Giá bán: " + ActivityLogService.vnd(a.salePrice()) + " → " + ActivityLogService.vnd(b.salePrice()));
        if (a.minStock() != b.minStock()) c.add("Tồn tối thiểu: " + a.minStock() + " → " + b.minStock());
        return c.isEmpty() ? "không có thay đổi" : String.join("; ", c);
    }
}
