package vn.edu.hust.nhom6.gym.feature.hr.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollMarkPaidRequest;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollMonthRequest;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollSheetDto;
import vn.edu.hust.nhom6.gym.feature.hr.service.PayrollService;

/**
 * REST controller cho bảng lương tháng: xem, tính, chốt và đánh dấu đã trả (F13 T049, T053, contracts §9–12).
 */
@RestController
@RequestMapping("/api/v1/hr/payrolls")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @GetMapping
    public PayrollSheetDto get(
            Authentication authentication,
            @RequestParam
            @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "Tháng phải đúng định dạng YYYY-MM.")
            String month,
            @RequestParam(required = false) Long branchId) {
        return payrollService.get(CurrentUser.from(authentication), month, branchId);
    }

    @PostMapping("/calculate")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public PayrollSheetDto calculate(
            Authentication authentication,
            @Valid @RequestBody PayrollMonthRequest request) {
        return payrollService.calculate(CurrentUser.from(authentication), request.month());
    }

    @PostMapping("/confirm")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public PayrollSheetDto confirm(
            Authentication authentication,
            @Valid @RequestBody PayrollMonthRequest request) {
        return payrollService.confirm(CurrentUser.from(authentication), request.month());
    }

    @PostMapping("/mark-paid")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public PayrollSheetDto markPaid(
            Authentication authentication,
            @Valid @RequestBody PayrollMarkPaidRequest request) {
        return payrollService.markPaid(
                CurrentUser.from(authentication), request.month(), request.payrollIds());
    }
}
