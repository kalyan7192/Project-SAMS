package com.sams.model.enums;

public enum AttendanceSource {
    MANUAL("Manual Entry"),
    QR("QR Code Scan"),
    BULK_EDIT("Bulk Update");

    private final String displayName;

    AttendanceSource(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
