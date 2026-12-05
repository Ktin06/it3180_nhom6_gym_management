package vn.edu.hust.nhom6.gym.feature.hr.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffListDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryRequest;
import vn.edu.hust.nhom6.gym.feature.hr.service.StaffSalaryService;

/**
 * REST controller cho danh sách nhân viên và cấu hình lương/hoa hồng (F13).
 */
@RestController
@RequestMapping("/api/v1/hr/staff")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
public class StaffSalaryController {

    private final StaffSalaryService staffSalaryService;

    public StaffSalaryController(StaffSalaryService staffSalaryService) {
        this.staffSalaryService = staffSalaryService;
    }

    @GetMapping
    public StaffListDto list(
            Authentication authentication,
            @RequestParam(required = false) Long branchId) {
        return staffSalaryService.list(CurrentUser.from(authentication), branchId);
    }

    @PutMapping("/{id}/salary")
    public StaffSalaryDto updateSalary(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody StaffSalaryRequest request) {
        return staffSalaryService.update(CurrentUser.from(authentication), id, request);
    }
}
