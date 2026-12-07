package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.math.BigDecimal;

import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/** Một dòng nhân viên kèm lương cứng, tỷ lệ hoa hồng (%) và quyền sửa lương (F13 contracts §7, §8). */
public record StaffSalaryDto(
        Long id,
        String staffCode,
        String fullName,
        UserRole role,
        String phone,
        Integer baseSalary,
        BigDecimal commissionPercent,
        boolean canEditSalary) { }
