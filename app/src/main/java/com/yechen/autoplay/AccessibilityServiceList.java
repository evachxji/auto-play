package com.yechen.autoplay;

import java.util.LinkedHashSet;
import java.util.Set;

public final class AccessibilityServiceList {
    private AccessibilityServiceList() {}

    public static String withComponent(String enabledServices, String component) {
        Set<String> services = new LinkedHashSet<>();
        if (enabledServices != null) {
            for (String service : enabledServices.split(":")) {
                if (!service.isEmpty()) services.add(service);
            }
        }
        services.add(component);
        return String.join(":", services);
    }
}
