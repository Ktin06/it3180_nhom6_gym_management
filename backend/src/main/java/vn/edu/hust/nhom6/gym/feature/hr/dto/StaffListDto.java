package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.util.List;

/** Phản hồi danh sách nhân viên đang hoạt động của chi nhánh (F13 contracts §7). */
public record StaffListDto(HrBranchDto branch, List<StaffSalaryDto> staff) { }
