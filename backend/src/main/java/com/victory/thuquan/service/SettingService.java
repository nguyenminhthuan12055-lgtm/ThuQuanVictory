package com.victory.thuquan.service;

import com.victory.thuquan.domain.Setting;
import com.victory.thuquan.repo.SettingRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SettingService {
    /** key -> {nhãn, giá trị mặc định} */
    public static final Map<String, String[]> DEFS = new LinkedHashMap<>();
    static {
        DEFS.put("org.parent",     new String[]{"Đơn vị chủ quản (đầu báo cáo)", "ĐẠI HỌC TRÀ VINH"});
        DEFS.put("org.name",       new String[]{"Tên trung tâm (đầu báo cáo)", "TRUNG TÂM NN - TH VICTORY"});
        DEFS.put("report.place",   new String[]{"Địa danh ghi ngày tháng báo cáo", "Vĩnh Long"});
        DEFS.put("report.preparer",new String[]{"Người lập bảng", "Trầm Ngọc Trân"});
        DEFS.put("report.director",new String[]{"Giám đốc", "Cao Thị Hồng Cẩm"});
        DEFS.put("seller.name",    new String[]{"Hóa đơn - Đơn vị bán hàng", "TRUNG TÂM NN - TH VICTORY (ĐẠI HỌC TRÀ VINH)"});
        DEFS.put("seller.taxCode", new String[]{"Hóa đơn - Mã số thuế", "2100234326"});
        DEFS.put("seller.address", new String[]{"Hóa đơn - Địa chỉ", "126, Nguyễn Thiện Thành, Khóm 4, Phường Hòa Thuận, Tỉnh Vĩnh Long"});
        DEFS.put("seller.phone",   new String[]{"Hóa đơn - Điện thoại", ""});
        DEFS.put("seller.account", new String[]{"Hóa đơn - Số tài khoản", ""});
        DEFS.put("seller.bank",    new String[]{"Hóa đơn - Ngân hàng", ""});
        DEFS.put("invoice.series", new String[]{"Hóa đơn - Ký hiệu", "1C26TVV"});
        DEFS.put("invoice.taxAuthorityCode", new String[]{"Hóa đơn - Mã của cơ quan thuế (để trống nếu không có)", ""});
        DEFS.put("invoice.provider", new String[]{"Hóa đơn - Dòng 'Đơn vị cung cấp' ở chân trang", "Hệ thống quản lý thư quán - Trung tâm NN - TH Victory"});
    }
    public static final String COUNTER = "invoice.counter";

    private final SettingRepo repo;
    public SettingService(SettingRepo repo) { this.repo = repo; }

    @Transactional
    public void ensureDefaults() {
        DEFS.forEach((k, v) -> { if (!repo.existsById(k)) repo.save(new Setting(k, v[1])); });
        if (!repo.existsById(COUNTER)) repo.save(new Setting(COUNTER, "0"));
    }

    public Map<String, String> all() {
    Map<String, String> db = new HashMap<>();
    repo.findAll().forEach(s -> db.put(s.getId(), s.getVal()));
    Map<String, String> m = new LinkedHashMap<>();
    DEFS.forEach((k, v) -> m.put(k, db.getOrDefault(k, v[1])));
    return m;
}

    public String get(String key) {
        return repo.findById(key).map(Setting::getVal).orElseGet(() -> DEFS.containsKey(key) ? DEFS.get(key)[1] : "");
    }

    @Transactional
    public void save(Map<String, String> values) {
        values.forEach((k, v) -> { if (DEFS.containsKey(k)) repo.save(new Setting(k, v == null ? "" : v.trim())); });
    }
}
