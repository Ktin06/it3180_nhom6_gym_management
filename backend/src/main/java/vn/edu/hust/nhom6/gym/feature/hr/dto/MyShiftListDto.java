package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.LocalDate;
import java.util.List;

/** Phản hồi danh sách ca làm cá nhân của nhân viên đang đăng nhập (F13 contracts §6). */
public record MyShiftListDto(
        LocalDate from,
        LocalDate to,
        List<ShiftDto> shifts) { }
