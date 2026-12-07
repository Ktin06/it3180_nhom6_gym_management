package vn.edu.hust.nhom6.gym.feature.gamification.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeCatalogService;

/**
 * API quản lý danh mục huy hiệu toàn chuỗi dành cho chủ chuỗi (F19 UC-F19.4, contracts §3–§6).
 */
@RestController
@RequestMapping("/api/v1/badges")
@Validated
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Badges", description = "Quản lý danh mục huy hiệu toàn chuỗi (F19)")
public class BadgeController {
    private static final String POSITIVE_ID = "Mã định danh huy hiệu phải là số dương.";

    private final BadgeCatalogService catalogService;

    @GetMapping
    @Operation(summary = "Xem danh sách huy hiệu toàn chuỗi, có thể lọc theo trạng thái")
    public List<BadgeDto> list(@RequestParam(required = false) BadgeStatus status) {
        return catalogService.list(status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Thêm mới một huy hiệu vào danh mục")
    public BadgeDto create(@Valid @RequestBody BadgeRequest request) {
        return catalogService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin và điều kiện huy hiệu")
    public BadgeDto update(
            @PathVariable @Positive(message = POSITIVE_ID) Long id,
            @Valid @RequestBody BadgeUpdateRequest request) {
        return catalogService.update(id, request);
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Ngừng dùng huy hiệu (giữ nguyên các huy hiệu đã cấp)")
    public BadgeDto deactivate(@PathVariable @Positive(message = POSITIVE_ID) Long id) {
        return catalogService.deactivate(id);
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Mở dùng lại huy hiệu đang ngừng dùng")
    public BadgeDto activate(@PathVariable @Positive(message = POSITIVE_ID) Long id) {
        return catalogService.activate(id);
    }
}
