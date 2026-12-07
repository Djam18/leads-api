package com.djam.leadsapi.common.util;

public final class PiiMasker {

    private PiiMasker() {
    }

    public static String maskPhoneE164(String phoneE164) {
        if (phoneE164 == null || phoneE164.length() < 8) {
            return "***";
        }
        String prefix = phoneE164.substring(0, Math.min(4, phoneE164.length() - 4));
        String suffix = phoneE164.substring(phoneE164.length() - 4);
        return prefix + "******" + suffix;
    }
}
