package vn.edu.hust.nhom6.gym.feature.hr.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.hr.dto.AttendanceRequest;
import vn.edu.hust.nhom6.gym.feature.hr.dto.DeletedShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftListDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftRequest;
import vn.edu.hust.nhom6.gym.feature.hr.service.AttendanceService;
import vn.edu.hust.nhom6.gym.feature.hr.service.ShiftService;

/**
 * REST controller cho lịch làm việc và chấm công (F13).
 */
@RestController
@RequestMapping("/api/v1/hr/shifts")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
public class ShiftController {

    private final ShiftService shiftService;
    private final AttendanceService attendanceService;

    public ShiftController(ShiftService shiftService, AttendanceService attendanceService) {
        this.shiftService = shiftService;
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public ShiftListDto list(
            Authentication authentication,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long staffId) {
        return shiftService.list(CurrentUser.from(authentication), branchId, from, to, staffId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public ShiftDto create(
            Authentication authentication,
            @RequestParam(required = false) Long branchId,
            @Valid @RequestBody ShiftRequest request) {
        return shiftService.create(CurrentUser.from(authentication), branchId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public ShiftDto update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ShiftRequest request) {
        return shiftService.update(CurrentUser.from(authentication), id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public DeletedShiftDto delete(
            Authentication authentication,
            @PathVariable Long id) {
        return shiftService.delete(CurrentUser.from(authentication), id);
    }

    @PutMapping("/{id}/attendance")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public ShiftDto recordAttendance(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody AttendanceRequest request) {
        return attendanceService.record(CurrentUser.from(authentication), id, request);
    }
}
