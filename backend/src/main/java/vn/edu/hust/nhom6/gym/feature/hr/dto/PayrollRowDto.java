package vn.edu.hust.nhom6.gym.feature.hr.dto;

import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.hr.entity.PayrollStatus;

/** Một dòng bảng lương tháng của nhân viên (F13 T047, contracts §9). */
public record PayrollRowDto(
        Long payrollId,
        Long staffId,
        String staffCode,
        String fullName,
        UserRole role,
        int scheduledShifts,
        int absentShifts,
        int lateShifts,
        int earlyLeaveShifts,
        int ptSessionsDone,
        int baseAmount,
        int commissionAmount,
        int deduction,
        int total,
        PayrollStatus status) { }
