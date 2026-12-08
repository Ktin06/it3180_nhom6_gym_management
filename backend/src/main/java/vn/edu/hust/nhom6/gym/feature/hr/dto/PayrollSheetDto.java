package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.util.List;

import vn.edu.hust.nhom6.gym.feature.hr.entity.PayrollStatus;

/**
 * Phản hồi bảng lương tháng của một chi nhánh (F13 T047, contracts §9–12).
 *
 * <p>{@code status} là {@code null} khi chưa tính; {@code DRAFT} nếu còn dòng {@code DRAFT};
 * {@code CONFIRMED} nếu mọi dòng đã chốt và còn dòng chưa trả; {@code PAID} nếu mọi dòng đã trả.
 */
public record PayrollSheetDto(
        HrBranchDto branch,
        String month,
        PayrollStatus status,
        List<PayrollRowDto> rows,
        PayrollTotalsDto totals) { }
