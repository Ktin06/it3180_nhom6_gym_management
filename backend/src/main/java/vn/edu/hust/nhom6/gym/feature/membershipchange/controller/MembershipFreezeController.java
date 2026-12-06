package vn.edu.hust.nhom6.gym.feature.membershipchange.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateFreezeRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeCancelDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeDecisionDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.service.MembershipFreezeQueryService;
import vn.edu.hust.nhom6.gym.feature.membershipchange.service.MembershipFreezeService;

@RestController
@RequestMapping("/api/v1/membership-freezes")
@RequiredArgsConstructor
public class MembershipFreezeController {

    private final MembershipFreezeService freezeService;
    private final MembershipFreezeQueryService freezeQueryService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    public PageResponse<FreezeDto> list(
            Authentication auth,
            @RequestParam(required = false) FreezeStatus status,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return freezeQueryService.list(CurrentUser.from(auth), status, memberId, branchId, page, size);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','RECEPTIONIST')")
    public ResponseEntity<FreezeDto> create(Authentication auth, @Valid @RequestBody CreateFreezeRequest request) {
        FreezeDto created = freezeService.create(CurrentUser.from(auth), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    public FreezeDecisionDto approve(Authentication auth, @PathVariable Long id) {
        return freezeService.approve(CurrentUser.from(auth), id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    public FreezeDecisionDto reject(Authentication auth, @PathVariable Long id) {
        return freezeService.reject(CurrentUser.from(auth), id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    public FreezeCancelDto cancel(Authentication auth, @PathVariable Long id) {
        return freezeService.cancel(CurrentUser.from(auth), id);
    }
}
