package com.victory.thuquan.domain;

public enum Role {
    ADMIN("Quản trị viên"), MANAGER("Quản lý / Thủ kho"), STAFF("Nhân viên bán hàng");
    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
}
