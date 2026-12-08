package vn.edu.hust.nhom6.gym.feature.report.dto;

/** Một dòng báo cáo hoạt động huấn luyện viên (BR-F16-06, BR-F16-07). */
public record TrainerReportRow(
        Long trainerId,
        String staffCode,
        String fullName,
        long ptDone,
        long ptNoShow,
        long ptUnconfirmed,
        long commission,
        long classSessions,
        long classAttendances) {
}
