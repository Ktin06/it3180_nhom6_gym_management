package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.LocalDate;
import java.util.List;

/** Phản hồi danh sách ca làm theo tuần/khoảng ngày của chi nhánh (F13 contracts §1). */
public record ShiftListDto(
        HrBranchDto branch,
        LocalDate from,
        LocalDate to,
        List<ShiftDto> shifts) { }
