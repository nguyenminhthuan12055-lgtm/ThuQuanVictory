package com.victory.thuquan.service;

import com.victory.thuquan.domain.*;
import com.victory.thuquan.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Khách trả sách: cộng lại tồn kho, ghi sổ kho (RETURN) để doanh thu và số lượng bán được trừ tương ứng. */
@Service
public class ReturnService {
    public record Line(Long invoiceLineId, int qty) {}
    public record Request(Long invoiceId, String reason, List<Line> lines) {}

    private final BookReturnRepo returns;
    private final InvoiceRepo invoices;
    private final BookRepo books;
    private final StockMovementRepo moves;

    public ReturnService(BookReturnRepo returns, InvoiceRepo invoices, BookRepo books, StockMovementRepo moves) {
        this.returns = returns; this.invoices = invoices; this.books = books; this.moves = moves;
    }

    @Transactional
    public BookReturn create(Request req, String username) {
        if (req.invoiceId() == null) throw new IllegalArgumentException("Chưa chọn hóa đơn");
        Invoice inv = invoices.findById(req.invoiceId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn"));
        Map<Long, InvoiceLine> byId = new HashMap<>();
        for (InvoiceLine l : inv.getLines()) byId.put(l.getId(), l);

        // gộp theo dòng hóa đơn, bỏ dòng có số lượng 0
        Map<Long, Integer> want = new LinkedHashMap<>();
        if (req.lines() != null) {
            for (Line l : req.lines()) {
                if (l.qty() < 0) throw new IllegalArgumentException("Số lượng trả không hợp lệ");
                if (l.qty() > 0) want.merge(l.invoiceLineId(), l.qty(), Integer::sum);
            }
        }
        if (want.isEmpty()) throw new IllegalArgumentException("Chưa nhập số lượng sách cần trả");

        // kiểm tra trước khi ghi bất cứ thứ gì
        for (var e : want.entrySet()) {
            InvoiceLine il = byId.get(e.getKey());
            if (il == null) throw new IllegalArgumentException("Có dòng không thuộc hóa đơn này");
            int remain = il.getQty() - il.getReturnedQty();
            if (e.getValue() > remain)
                throw new IllegalStateException("\"" + il.getBookName() + "\" chỉ còn trả được " + remain + " (đã bán " + il.getQty() + ", đã trả " + il.getReturnedQty() + ")");
        }

        LocalDate today = LocalDate.now(ActivityLogService.VN);
        BookReturn r = new BookReturn();
        r.setReturnDate(today); r.setCreatedAt(LocalDateTime.now(ActivityLogService.VN));
        r.setInvoice(inv); r.setReason(req.reason() == null || req.reason().isBlank() ? null : req.reason().trim());
        r.setCreatedBy(username);
        r = returns.save(r);

        // khóa sách theo thứ tự id để tránh deadlock
        List<Map.Entry<Long, Integer>> ordered = new ArrayList<>(want.entrySet());
        ordered.sort(Comparator.comparing(e -> byId.get(e.getKey()).getBookId()));
        long total = 0;
        for (var e : ordered) {
            InvoiceLine il = byId.get(e.getKey());
            int q = e.getValue();
            Book b = books.lockById(il.getBookId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách"));
            b.setStock(b.getStock() + q);
            books.save(b);
            il.setReturnedQty(il.getReturnedQty() + q);

            BookReturnLine rl = new BookReturnLine();
            rl.setBookReturn(r); rl.setInvoiceLineId(il.getId()); rl.setBookId(il.getBookId());
            rl.setBookCode(il.getBookCode()); rl.setBookName(il.getBookName());
            rl.setQty(q); rl.setUnitPrice(il.getUnitPrice()); rl.setAmount(q * il.getUnitPrice());
            r.getLines().add(rl);
            total += rl.getAmount();

            StockMovement m = StockMovement.of(il.getBookId(), today, "RETURN", q, il.getUnitPrice());
            m.setInvoiceId(inv.getId());
            moves.save(m);
        }
        r.setTotal(total);
        r.setCode(String.format("TS%05d", r.getId()));
        return returns.save(r);
    }
}
