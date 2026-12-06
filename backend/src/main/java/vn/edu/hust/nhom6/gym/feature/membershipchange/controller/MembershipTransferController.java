package vn.edu.hust.nhom6.gym.feature.membershipchange.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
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
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateTransferRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.TransferDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.service.MembershipTransferService;

@RestController
@RequestMapping("/api/v1/membership-transfers")
@RequiredArgsConstructor
public class MembershipTransferController {

    private final MembershipTransferService transferService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    public PageResponse<TransferDto> list(
            Authentication auth,
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return transferService.list(CurrentUser.from(auth), status, branchId, page, size);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','RECEPTIONIST')")
    public ResponseEntity<TransferDto> create(Authentication auth, @Valid @RequestBody CreateTransferRequest request) {
        TransferDto created = transferService.create(CurrentUser.from(auth), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
