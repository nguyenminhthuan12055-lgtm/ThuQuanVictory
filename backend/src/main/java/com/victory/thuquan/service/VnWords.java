package com.victory.thuquan.service;

import java.util.ArrayList;
import java.util.List;

/** Đọc số tiền thành chữ tiếng Việt: 14628000 -> "Mười bốn triệu sáu trăm hai mươi tám nghìn đồng". */
public final class VnWords {
    private static final String[] DIGIT = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
    private static final String[] UNIT = {"", "nghìn", "triệu", "tỷ", "nghìn tỷ", "triệu tỷ", "tỷ tỷ"};

    private VnWords() {}

    public static String money(long n) {
        if (n == 0) return "Không đồng";
        boolean neg = n < 0;
        long v = Math.abs(n);
        List<Integer> groups = new ArrayList<>();
        while (v > 0) { groups.add((int) (v % 1000)); v /= 1000; }
        List<String> parts = new ArrayList<>();
        boolean first = true;
        for (int i = groups.size() - 1; i >= 0; i--) {
            int g = groups.get(i);
            if (g == 0) continue;
            parts.add(triple(g, !first));
            if (!UNIT[i].isEmpty()) parts.add(UNIT[i]);
            first = false;
        }
        String s = String.join(" ", parts).trim();
        if (neg) s = "âm " + s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1) + " đồng";
    }

    private static String triple(int g, boolean full) {
        int h = g / 100, t = (g / 10) % 10, u = g % 10;
        List<String> p = new ArrayList<>();
        if (h > 0 || full) p.add(DIGIT[h] + " trăm");
        if (t == 0) {
            if (u > 0 && (h > 0 || full)) p.add("lẻ");
        } else if (t == 1) {
            p.add("mười");
        } else {
            p.add(DIGIT[t] + " mươi");
        }
        if (u > 0) {
            if (t > 1 && u == 1) p.add("mốt");
            else if (t >= 1 && u == 5) p.add("lăm");
            else p.add(DIGIT[u]);
        }
        return String.join(" ", p);
    }
}
