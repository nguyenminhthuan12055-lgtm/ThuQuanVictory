package com.victory.thuquan.web;

import com.victory.thuquan.domain.Receipt;
import com.victory.thuquan.repo.ReceiptRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.ReceiptService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/receipts")
public class ReceiptApi {
    public record LineDto(String bookCode, String bookName, int qty, long importPrice, long amount) {}
    public record ReceiptDto(Long id, String code, String receiptDate, String supplierName, String note,
                             String createdBy, long total, List<LineDto> lines) {
        static ReceiptDto of(Receipt r, boolean withLines) {
            return new ReceiptDto(r.getId(), r.getCode(), r.getReceiptDate().toString(),
                    r.getSupplier() == null ? null : r.getSupplier().getName(), r.getNote(), r.getCreatedBy(), r.getTotal(),
                    withLines ? r.getLines().stream().map(l -> new LineDto(l.getBook().getCode(), l.getBook().getName(),
                            l.getQty(), l.getImportPrice(), l.getAmount())).toList() : List.of());
        }
    }

    private final ReceiptRepo receipts;
    private final ReceiptService service;
    private final ActivityLogService activity;

    public ReceiptApi(ReceiptRepo receipts, ReceiptService service, ActivityLogService activity) {
        this.receipts = receipts; this.service = service; this.activity = activity;
    }

    @GetMapping
    public List<ReceiptDto> list() {
        return receipts.findAllByOrderByIdDesc(PageRequest.of(0, 200)).stream().map(r -> ReceiptDto.of(r, false)).toList();
    }

    @GetMapping("/{id}")
    public ReceiptDto get(@PathVariable Long id) {
        return ReceiptDto.of(receipts.findById(id).orElseThrow(), true);
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody ReceiptService.Request req, Principal p) {
        Receipt r = service.create(req, p.getName());
        activity.log(ActivityLogService.RECEIPT_CREATE, "Phiếu nhập " + r.getCode() + " ngày " + r.getReceiptDate()
                + " | nhà cung cấp: " + (r.getSupplier() == null ? "không chọn" : r.getSupplier().getName())
                + " | " + r.getLines().size() + " mặt hàng: "
                + r.getLines().stream().map(l -> l.getBook().getName() + " x" + l.getQty()).collect(java.util.stream.Collectors.joining("; "))
                + " | tổng " + ActivityLogService.vnd(r.getTotal()) + " đ");
        return Map.of("id", r.getId());
    }
}
