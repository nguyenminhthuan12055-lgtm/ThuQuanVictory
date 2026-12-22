package com.victory.thuquan.web;

import com.victory.thuquan.domain.Category;
import com.victory.thuquan.domain.Supplier;
import com.victory.thuquan.repo.BookRepo;
import com.victory.thuquan.repo.CategoryRepo;
import com.victory.thuquan.repo.SupplierRepo;
import com.victory.thuquan.service.ActivityLogService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/** Thể loại sách và nhà cung cấp. */
@RestController
@RequestMapping("/api")
public class CatalogApi {
    public record Item(Long id, String name, String prefix, boolean used) {}
    public record NameRequest(String name, String prefix) {}

    private final CategoryRepo cats;
    private final SupplierRepo sups;
    private final BookRepo books;
    private final ActivityLogService activity;

    public CatalogApi(CategoryRepo cats, SupplierRepo sups, BookRepo books, ActivityLogService activity) {
        this.cats = cats; this.sups = sups; this.books = books; this.activity = activity;
    }

    // ----- Thể loại -----
    @GetMapping("/categories")
    public List<Item> categories() {
        return cats.findAllByOrderByNameAsc().stream().map(c -> new Item(c.getId(), c.getName(), null, books.existsByCategoryId(c.getId()))).toList();
    }

    @PostMapping("/categories")
    public Item addCategory(@RequestBody NameRequest r) {
        String name = need(r.name());
        if (cats.findByNameIgnoreCase(name).isPresent()) throw new IllegalArgumentException("Thể loại này đã tồn tại");
        Category c = new Category(); c.setName(name); c = cats.save(c);
        activity.log(ActivityLogService.CATEGORY_ADD, "Thêm thể loại \"" + c.getName() + "\"");
        return new Item(c.getId(), c.getName(), null, false);
    }

    @PutMapping("/categories/{id}")
    public Item renameCategory(@PathVariable Long id, @RequestBody NameRequest r) {
        Category c = cats.findById(id).orElseThrow();
        String old = c.getName();
        c.setName(need(r.name())); c = cats.save(c);
        activity.log(ActivityLogService.CATEGORY_RENAME, "Đổi tên thể loại \"" + old + "\" thành \"" + c.getName() + "\"");
        return new Item(c.getId(), c.getName(), null, books.existsByCategoryId(id));
    }

    @DeleteMapping("/categories/{id}")
    public Map<String, Object> deleteCategory(@PathVariable Long id) {
        Category c = cats.findById(id).orElseThrow();
        if (books.existsByCategoryId(id)) throw new IllegalStateException("Đang có sách thuộc thể loại này nên không thể xóa");
        String name = c.getName();
        cats.deleteById(id);
        activity.log(ActivityLogService.CATEGORY_DELETE, "Xóa thể loại \"" + name + "\"");
        return Map.of("ok", true);
    }

    // ----- Nhà cung cấp -----
    @GetMapping("/suppliers")
    public List<Item> suppliers() {
        return sups.findAllByOrderByNameAsc().stream().map(s -> new Item(s.getId(), s.getName(), s.getCodePrefix(), books.existsBySupplierId(s.getId()))).toList();
    }

    @PostMapping("/suppliers")
    public Item addSupplier(@RequestBody NameRequest r) {
        String name = need(r.name());
        if (sups.findByNameIgnoreCase(name).isPresent()) throw new IllegalArgumentException("Nhà cung cấp này đã tồn tại");
        Supplier s = new Supplier(); s.setName(name); s.setCodePrefix(prefix(r.prefix())); s = sups.save(s);
        activity.log(ActivityLogService.SUPPLIER_ADD, "Thêm nhà cung cấp \"" + s.getName() + "\" (mã " + s.getCodePrefix() + ")");
        return new Item(s.getId(), s.getName(), s.getCodePrefix(), false);
    }

    @PutMapping("/suppliers/{id}")
    public Item renameSupplier(@PathVariable Long id, @RequestBody NameRequest r) {
        Supplier s = sups.findById(id).orElseThrow();
        String old = s.getName();
        s.setName(need(r.name())); s = sups.save(s);
        activity.log(ActivityLogService.SUPPLIER_RENAME, "Đổi tên nhà cung cấp \"" + old + "\" thành \"" + s.getName() + "\"");
        return new Item(s.getId(), s.getName(), s.getCodePrefix(), books.existsBySupplierId(id));
    }

    @DeleteMapping("/suppliers/{id}")
    public Map<String, Object> deleteSupplier(@PathVariable Long id) {
        Supplier s = sups.findById(id).orElseThrow();
        if (books.existsBySupplierId(id)) throw new IllegalStateException("Đang có sách của nhà cung cấp này nên không thể xóa");
        String name = s.getName();
        sups.deleteById(id);
        activity.log(ActivityLogService.SUPPLIER_DELETE, "Xóa nhà cung cấp \"" + name + "\"");
        return Map.of("ok", true);
    }

    private static String need(String s) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException("Tên không được để trống");
        return s.trim();
    }
    private static String prefix(String p) {
        String x = p == null ? "" : p.trim().toUpperCase().replaceAll("[^A-Z]", "");
        return x.isEmpty() ? "S" : x;
    }
}
