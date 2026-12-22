package com.victory.thuquan.service;

import com.victory.thuquan.domain.*;
import com.victory.thuquan.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
public class InvoiceService {
    public record Line(Long bookId, int qty) {}
    public record Request(String buyerName, String buyerUnit, String buyerTaxCode, String buyerAddress,
                          String buyerPhone, String paymentMethod, String buyerAccount, List<Line> lines) {}

    private final InvoiceRepo invoices;
    private final BookRepo books;
    private final StockMovementRepo moves;
    private final SettingRepo settings;
    private final SettingService settingService;
    private final AppUserRepo users;

    public InvoiceService(InvoiceRepo invoices, BookRepo books, StockMovementRepo moves,
                          SettingRepo settings, SettingService settingService, AppUserRepo users) {
        this.invoices = invoices; this.books = books; this.moves = moves;
        this.settings = settings; this.settingService = settingService; this.users = users;
    }

    @Transactional
    public Invoice checkout(Request req, String username) {
        if (req.lines() == null || req.lines().isEmpty()) throw new IllegalArgumentException("Giỏ hàng đang trống");
        // gộp các dòng trùng sách, giữ nguyên thứ tự thêm vào giỏ
        Map<Long, Integer> wanted = new LinkedHashMap<>();
        for (Line l : req.lines()) {
            if (l.qty() <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
            wanted.merge(l.bookId(), l.qty(), Integer::sum);
        }
        // khóa theo thứ tự id để tránh deadlock
        Map<Long, Book> locked = new HashMap<>();
        for (Long id : new TreeSet<>(wanted.keySet())) {
            Book b = books.lockById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách (id " + id + ")"));
            if (!b.isActive()) throw new IllegalArgumentException("Sách \"" + b.getName() + "\" đã ngừng kinh doanh");
            if (b.getStock() < wanted.get(id))
                throw new IllegalStateException("Sách \"" + b.getName() + "\" chỉ còn " + b.getStock() + " " + b.getUnit().toLowerCase() + " trong kho");
            locked.put(id, b);
        }
        var counter = settings.findWithLockById(SettingService.COUNTER)
                .orElseGet(() -> settings.save(new Setting(SettingService.COUNTER, "0")));
        int number = Integer.parseInt(counter.getVal().trim()) + 1;
        counter.setVal(String.valueOf(number));
        settings.save(counter);

        LocalDate today = LocalDate.now(ActivityLogService.VN);
        Invoice inv = new Invoice();
        inv.setSeries(settingService.get("invoice.series"));
        inv.setNumber(number);
        inv.setInvoiceDate(today);
        inv.setBuyerName(clean(req.buyerName())); inv.setBuyerUnit(clean(req.buyerUnit()));
        inv.setBuyerTaxCode(clean(req.buyerTaxCode())); inv.setBuyerAddress(clean(req.buyerAddress()));
        inv.setBuyerPhone(clean(req.buyerPhone()));
        inv.setPaymentMethod(clean(req.paymentMethod()) == null ? "TM/CK" : clean(req.paymentMethod()));
        inv.setBuyerAccount(clean(req.buyerAccount()));
        inv.setCreatedBy(username);
        inv.setSellerName(users.findByUsername(username).map(AppUser::getFullName).orElse(username));
        long total = 0;
        for (var e : wanted.entrySet()) {
            Book b = locked.get(e.getKey());
            int q = e.getValue();
            InvoiceLine il = new InvoiceLine();
            il.setInvoice(inv); il.setBookId(b.getId()); il.setBookCode(b.getCode()); il.setBookName(b.getName());
            il.setUnit(b.getUnit().toLowerCase()); il.setQty(q); il.setUnitPrice(b.getSalePrice());
            il.setAmount(q * b.getSalePrice());
            inv.getLines().add(il);
            total += il.getAmount();
            b.setStock(b.getStock() - q);
            books.save(b);
        }
        inv.setTotal(total);
        inv = invoices.save(inv);
        for (InvoiceLine il : inv.getLines()) {
            StockMovement m = StockMovement.of(il.getBookId(), today, "SALE", -il.getQty(), il.getUnitPrice());
            m.setInvoiceId(inv.getId());
            moves.save(m);
        }
        return inv;
    }

    private static String clean(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
