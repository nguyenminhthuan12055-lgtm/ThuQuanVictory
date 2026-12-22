package com.victory.thuquan.service;

import com.victory.thuquan.domain.*;
import com.victory.thuquan.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Service
public class BookService {
    private final BookRepo books;
    private final CategoryRepo cats;
    private final SupplierRepo sups;
    private final StockMovementRepo moves;

    public BookService(BookRepo books, CategoryRepo cats, SupplierRepo sups, StockMovementRepo moves) {
        this.books = books; this.cats = cats; this.sups = sups; this.moves = moves;
    }

    public String nextCode(Supplier s) {
        String prefix = s.getCodePrefix() == null || s.getCodePrefix().isBlank() ? "S" : s.getCodePrefix();
        int next = books.findTopByCodeStartingWithOrderByCodeDesc(prefix)
                .map(b -> {
                    String digits = b.getCode().substring(prefix.length());
                    try { return Integer.parseInt(digits) + 1; } catch (NumberFormatException e) { return 1; }
                }).orElse(1);
        return prefix + String.format("%04d", next);
    }

    @Transactional
    public Book save(Long id, String name, Long categoryId, Long supplierId, String unit,
                     long importPrice, long salePrice, int minStock, int initialStock) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên sách không được để trống");
        if (importPrice < 0 || salePrice < 0) throw new IllegalArgumentException("Giá không được âm");
        Category c = cats.findById(categoryId).orElseThrow(() -> new IllegalArgumentException("Chưa chọn thể loại"));
        Supplier s = sups.findById(supplierId).orElseThrow(() -> new IllegalArgumentException("Chưa chọn nhà cung cấp"));
        Book b;
        boolean isNew = id == null;
        if (isNew) {
            b = new Book();
            b.setCode(nextCode(s));
        } else {
            b = books.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách"));
        }
        b.setName(name.trim()); b.setCategory(c); b.setSupplier(s);
        b.setUnit(unit == null || unit.isBlank() ? "Quyển" : unit.trim());
        b.setImportPrice(importPrice); b.setSalePrice(salePrice); b.setMinStock(Math.max(minStock, 0));
        if (isNew && initialStock > 0) b.setStock(initialStock);
        b = books.save(b);
        if (isNew && initialStock > 0) {
            moves.save(StockMovement.of(b.getId(), LocalDate.now(ActivityLogService.VN), "IMPORT", initialStock, 0));
        }
        return b;
    }

    /** Xóa nếu chưa phát sinh giao dịch, ngược lại chỉ ngừng kinh doanh. */
    @Transactional
    public boolean delete(Long id) {
        Book b = books.findById(id).orElseThrow();
        if (moves.existsByBookId(id)) { b.setActive(false); books.save(b); return false; }
        books.delete(b);
        return true;
    }
}
