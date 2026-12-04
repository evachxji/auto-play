package com.yechen.autoplay;

public final class ConfigValidator {
    private ConfigValidator() {}

    public static String validateAddress(String address) {
        return address == null || address.trim().isEmpty() ? "请选择蓝牙音箱" : null;
    }

    public static String displayDeviceName(String name, String address) {
        if (name != null && !name.trim().isEmpty()) return name;
        return address == null || address.trim().isEmpty() ? "未配置" : address;
    }
}
