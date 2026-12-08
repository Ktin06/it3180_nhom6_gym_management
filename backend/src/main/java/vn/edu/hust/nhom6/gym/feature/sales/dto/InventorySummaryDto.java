package vn.edu.hust.nhom6.gym.feature.sales.dto;

/** Thống kê số sản phẩm cần nhập của một chi nhánh ({@code GET /api/v1/inventories/summary}). */
public record InventorySummaryDto(
        Long branchId,
        long lowCount,
        long outCount,
        long needRestockCount
) {}
