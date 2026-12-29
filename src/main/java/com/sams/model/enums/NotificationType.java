package com.sams.model.enums;

public enum NotificationType {
    LOW_ATTENDANCE("Low Attendance Alert"),
    LEAVE_REQUEST("Leave Request"),
    LEAVE_DECISION("Leave Decision"),
    QR_SESSION("QR Session"),
    ATTENDANCE_EDIT("Attendance Updated"),
    SYSTEM("System Notice");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
