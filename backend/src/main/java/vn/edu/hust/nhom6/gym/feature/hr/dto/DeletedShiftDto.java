package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.OffsetDateTime;

/** Phản hồi sau khi xóa mềm ca làm chưa bắt đầu (F13 contracts §4). */
public record DeletedShiftDto(Long id, OffsetDateTime deletedAt) { }
