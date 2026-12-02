package com.bryan.banking.util;

import java.util.List;

public final class SuggestedTags {

    public static final String SUSPICIOUS_ACTIVITY = "suspicious-activity";
    public static final String RESOLVED = "resolved";

    public static final List<String> STARTER = List.of(
            "general",
            SUSPICIOUS_ACTIVITY,
            "customer-request",
            "wire-transfer",
            "identity-verified",
            "fraud-review",
            "account-frozen",
            "account-unfrozen",
            "large-deposit",
            "large-withdrawal",
            "customer-contact",
            "address-change",
            "complaint",
            "follow-up-required",
            RESOLVED);

    private SuggestedTags() {
    }
}
