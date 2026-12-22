package com.victory.thuquan.web;

import com.victory.thuquan.domain.AppUser;
import com.victory.thuquan.domain.Invoice;
import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.repo.InvoiceRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.InvoiceService;
import com.victory.thuquan.service.SettingService;
import com.victory.thuquan.service.VnWords;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hóa đơn. Mọi tài khoản được lập hóa đơn (POST) và xem / in hóa đơn do chính mình lập (GET /{id});
 * danh sách hóa đơn chỉ ADMIN và MANAGER xem được (cấu hình trong SecurityConfig).
 */
@RestController
@RequestMapping("/api/invoices")
public class InvoiceApi {
    public record LineDto(Long id, Long bookId, String bookCode, String bookName, String unit, int qty, int returnedQty,
                          long unitPrice, long amount) {}
    public record InvoiceDto(Long id, String series, int number, String invoiceDate, String createdAt, String buyerName, String buyerUnit,
                             String buyerTaxCode, String buyerAddress, String buyerPhone, String paymentMethod,
                             String buyerAccount, long total, String totalInWords, String createdBy, String sellerName,
                             List<LineDto> lines, Map<String, String> seller) {
        /** names: tên đăng nhập -> họ tên, dùng cho hóa đơn cũ chưa lưu sẵn tên người bán. */
        static InvoiceDto of(Invoice i, boolean withLines, Map<String, String> seller, Map<String, String> names) {
            String sellerName = i.getSellerName() != null ? i.getSellerName() : names.getOrDefault(i.getCreatedBy(), i.getCreatedBy());
            return new InvoiceDto(i.getId(), i.getSeries(), i.getNumber(), i.getInvoiceDate().toString(),
                    i.getCreatedAt() == null ? null : i.getCreatedAt().toString(), i.getBuyerName(),
                    i.getBuyerUnit(), i.getBuyerTaxCode(), i.getBuyerAddress(), i.getBuyerPhone(), i.getPaymentMethod(),
                    i.getBuyerAccount(), i.getTotal(), VnWords.money(i.getTotal()), i.getCreatedBy(), sellerName,
                    withLines ? i.getLines().stream().map(l -> new LineDto(l.getId(), l.getBookId(), l.getBookCode(), l.getBookName(),
                            l.getUnit(), l.getQty(), l.getReturnedQty(), l.getUnitPrice(), l.getAmount())).toList() : List.of(),
                    seller);
        }
    }

    private final InvoiceRepo invoices;
    private final InvoiceService service;
    private final SettingService settings;
    private final ActivityLogService activity;
    private final AppUserRepo users;

    public InvoiceApi(InvoiceRepo invoices, InvoiceService service, SettingService settings,
                      ActivityLogService activity, AppUserRepo users) {
        this.invoices = invoices; this.service = service; this.settings = settings; this.activity = activity; this.users = users;
    }

    private Map<String, String> names() {
        Map<String, String> m = new HashMap<>();
        for (AppUser u : users.findAll()) m.put(u.getUsername(), u.getFullName());
        return m;
    }

    @GetMapping
    public List<InvoiceDto> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate today = ActivityLogService.today();
        if (from == null) from = today.withDayOfMonth(1);
        if (to == null) to = today;
        Map<String, String> names = names();
        return invoices.between(from, to).stream().map(i -> InvoiceDto.of(i, false, Map.of(), names)).toList();
    }

    /** Chi tiết hóa đơn kèm thông tin người bán và số tiền bằng chữ (dùng cho trang in). */
    @GetMapping("/{id}")
    public InvoiceDto get(@PathVariable Long id, Authentication auth) {
        Invoice inv = invoices.findById(id).orElseThrow();
        boolean staff = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        if (staff && !auth.getName().equals(inv.getCreatedBy())) {   // nhân viên bán hàng chỉ xem hóa đơn do mình lập
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        activity.log(ActivityLogService.INVOICE_VIEW, "Hóa đơn " + inv.getSeries() + "-" + inv.getNumber()
                + " | tổng " + ActivityLogService.vnd(inv.getTotal()) + " đ");
        return InvoiceDto.of(inv, true, settings.all(), names());
    }

    /** Thanh toán: lập hóa đơn, trừ tồn kho, ghi sổ kho. */
    @PostMapping
    public Map<String, Object> checkout(@RequestBody InvoiceService.Request req, Principal p) {
        Invoice inv = service.checkout(req, p.getName());
        String buyer = inv.getBuyerUnit() != null ? inv.getBuyerUnit() : inv.getBuyerName() != null ? inv.getBuyerName() : "khách lẻ";
        activity.log(ActivityLogService.INVOICE_CREATE, "Hóa đơn " + inv.getSeries() + "-" + inv.getNumber() + " | người mua: " + buyer
                + " | " + inv.getLines().size() + " mặt hàng: "
                + inv.getLines().stream().map(l -> l.getBookName() + " x" + l.getQty()).collect(java.util.stream.Collectors.joining("; "))
                + " | tổng " + ActivityLogService.vnd(inv.getTotal()) + " đ (" + inv.getPaymentMethod() + ")");
        return Map.of("id", inv.getId(), "number", inv.getNumber(), "total", inv.getTotal());
    }
}
