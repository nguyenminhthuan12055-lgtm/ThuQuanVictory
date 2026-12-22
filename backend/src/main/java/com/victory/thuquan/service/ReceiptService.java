package com.victory.thuquan.service;

import com.victory.thuquan.domain.*;
import com.victory.thuquan.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReceiptService {
    public record Line(Long bookId, int qty, long importPrice) {}
    public record Request(Long supplierId, String receiptDate, String note, List<Line> lines) {}

    private final ReceiptRepo receipts;
    private final BookRepo books;
    private final SupplierRepo sups;
    private final StockMovementRepo moves;

    public ReceiptService(ReceiptRepo receipts, BookRepo books, SupplierRepo sups, StockMovementRepo moves) {
        this.receipts = receipts; this.books = books; this.sups = sups; this.moves = moves;
    }

    @Transactional
    public Receipt create(Request req, String username) {
        if (req.lines() == null || req.lines().isEmpty()) throw new IllegalArgumentException("Phiếu nhập chưa có sách nào");
        LocalDate date = (req.receiptDate() == null || req.receiptDate().isBlank()) ? LocalDate.now(ActivityLogService.VN) : LocalDate.parse(req.receiptDate());
        Receipt r = new Receipt();
        r.setReceiptDate(date);
        r.setNote(req.note());
        r.setCreatedBy(username);
        if (req.supplierId() != null) r.setSupplier(sups.findById(req.supplierId()).orElse(null));
        r = receipts.save(r);
        long total = 0;
        for (Line l : req.lines().stream().sorted(java.util.Comparator.comparing(Line::bookId)).toList()) {
            if (l.qty() <= 0) throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0");
            if (l.importPrice() < 0) throw new IllegalArgumentException("Giá nhập không được âm");
            Book b = books.lockById(l.bookId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách"));
            b.setStock(b.getStock() + l.qty());
            b.setImportPrice(l.importPrice());
            books.save(b);
            ReceiptLine rl = new ReceiptLine();
            rl.setReceipt(r); rl.setBook(b); rl.setQty(l.qty()); rl.setImportPrice(l.importPrice());
            r.getLines().add(rl);
            StockMovement m = StockMovement.of(b.getId(), date, "IMPORT", l.qty(), 0);
            m.setReceiptId(r.getId());
            moves.save(m);
            total += rl.getAmount();
        }
        r.setTotal(total);
        r.setCode(String.format("PN%05d", r.getId()));
        return receipts.save(r);
    }
}
