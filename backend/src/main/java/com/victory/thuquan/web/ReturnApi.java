package com.victory.thuquan.web;

import com.victory.thuquan.domain.BookReturn;
import com.victory.thuquan.repo.BookReturnRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.ReturnService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Trả sách: chỉ ADMIN và MANAGER (cấu hình trong SecurityConfig). */
@RestController
@RequestMapping("/api/returns")
public class ReturnApi {
    public record LineDto(String bookCode, String bookName, int qty, long unitPrice, long amount) {}
    public record ReturnDto(Long id, String code, String returnDate, String createdAt, Long invoiceId, String invoiceNo,
                            String reason, String createdBy, long total, List<LineDto> lines) {
        static ReturnDto of(BookReturn r, boolean withLines) {
            return new ReturnDto(r.getId(), r.getCode(), r.getReturnDate().toString(),
                    r.getCreatedAt() == null ? null : r.getCreatedAt().toString(), r.getInvoice().getId(),
                    r.getInvoice().getSeries() + "-" + r.getInvoice().getNumber(), r.getReason(), r.getCreatedBy(), r.getTotal(),
                    withLines ? r.getLines().stream().map(l -> new LineDto(l.getBookCode(), l.getBookName(), l.getQty(), l.getUnitPrice(), l.getAmount())).toList() : List.of());
        }
    }

    private final BookReturnRepo returns;
    private final ReturnService service;
    private final ActivityLogService activity;

    public ReturnApi(BookReturnRepo returns, ReturnService service, ActivityLogService activity) {
        this.returns = returns; this.service = service; this.activity = activity;
    }

    @GetMapping
    public List<ReturnDto> list() {
        return returns.findAllByOrderByIdDesc(PageRequest.of(0, 200)).stream().map(r -> ReturnDto.of(r, false)).toList();
    }

    @GetMapping("/{id}")
    public ReturnDto get(@PathVariable Long id) { return ReturnDto.of(returns.findById(id).orElseThrow(), true); }

    @PostMapping
    public Map<String, Object> create(@RequestBody ReturnService.Request req, Principal p) {
        BookReturn r = service.create(req, p.getName());
        activity.log(ActivityLogService.RETURN_CREATE, "Phiếu trả " + r.getCode() + " cho hóa đơn " + r.getInvoice().getSeries() + "-" + r.getInvoice().getNumber()
                + " | " + r.getLines().stream().map(l -> l.getBookName() + " x" + l.getQty()).collect(Collectors.joining("; "))
                + " | hoàn " + ActivityLogService.vnd(r.getTotal()) + " đ" + (r.getReason() == null ? "" : " | lý do: " + r.getReason()));
        return Map.of("id", r.getId(), "code", r.getCode());
    }
}
