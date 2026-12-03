package com.dc.tracker.model;

import java.util.List;

/** Built-in systems. The live list is kept in the workbook's "Systems" sheet and managed from the app. */
public final class Systems {

    /** Fallback system: cannot be removed; rows with an unknown system land here. */
    public static final String OTHERS = "Others";

    /** Used when a new workbook is created, or an old workbook has no Systems sheet. */
    public static final List<String> DEFAULTS = List.of(
            "Main Switch", "WePay", "Prime", "Google Pay", "Capex", "Check-Deposit", "API-Server", OTHERS);

    private Systems() {
    }
}
