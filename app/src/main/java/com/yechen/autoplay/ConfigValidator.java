package com.yechen.autoplay;

public final class ConfigValidator {
    private ConfigValidator() {}

    public static String validateAddress(String address) {
        return address == null || address.trim().isEmpty() ? "请选择蓝牙音箱" : null;
    }
}
