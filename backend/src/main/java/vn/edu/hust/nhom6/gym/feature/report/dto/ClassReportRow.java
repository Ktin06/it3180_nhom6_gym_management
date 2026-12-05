package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.math.BigDecimal;

/** Một dòng báo cáo theo loại lớp (BR-F16-08). */
public record ClassReportRow(
        Long classTypeId,
        String classTypeName,
        long sessions,
        long cancelledSessions,
        long capacity,
        long bookings,
        long attended,
        long noShow,
        BigDecimal fillRate,
        BigDecimal attendanceRate) {
}
