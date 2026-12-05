package vn.edu.hust.nhom6.gym.feature.report.dto;

import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;

/** Một dòng doanh thu theo gói tập (BR-F16-04). */
public record PackageReportRow(
        Long packageId,
        String packageCode,
        String packageName,
        PackageType packageType,
        long quantity,
        long grossAmount,
        long discountAmount,
        long revenue) {
}
