package vn.edu.hust.nhom6.gym.feature.hr.controller;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.hr.dto.MyShiftListDto;
import vn.edu.hust.nhom6.gym.feature.hr.service.ShiftService;

/**
 * REST controller cho nhân viên xem lịch ca cá nhân (F13).
 */
@RestController
@PreAuthorize("hasAnyRole('BRANCH_MANAGER', 'RECEPTIONIST', 'TRAINER')")
public class MyShiftController {

    private final ShiftService shiftService;

    public MyShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping({"/api/v1/hr/my-shifts", "/api/v1/me/shifts"})
    public MyShiftListDto listMine(
            Authentication authentication,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return shiftService.listMine(CurrentUser.from(authentication), from, to);
    }
}
