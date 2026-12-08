package vn.edu.hust.nhom6.gym.feature.branch.entity;

import java.time.LocalTime;

import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalTimeJdbcType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Chi nhánh phòng tập (bảng {@code branches}, V2_01, F18 UC-F18.1 đến UC-F18.3).
 *
 * <p>Chi nhánh không xóa cứng; ngừng hoạt động đặt {@code status = INACTIVE}. Chi nhánh mặc định có mã {@code CN01}
 * (giả định A2, khớp {@code BranchLookupService.DEFAULT_BRANCH_CODE}).
 */
@Entity
@Table(name = "branches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Branch extends BaseEntity {
    public static final String DEFAULT_CODE = "CN01";

    @Column(name = "code", nullable = false, length = 20, unique = true, updatable = false)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "phone", length = 20)
    private String phone;

    /**
     * Giờ mở/đóng cửa theo giờ Việt Nam, cột {@code time} không múi giờ. {@link LocalTimeJdbcType} đọc và ghi đúng
     * nguyên giá trị, tránh lệch múi giờ năm 1970 do {@code hibernate.jdbc.time_zone: UTC} (VD-13).
     */
    @JdbcType(LocalTimeJdbcType.class)
    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @JdbcType(LocalTimeJdbcType.class)
    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    @Column(name = "capacity")
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BranchStatus status;

    public static Branch create(String code, String name, String address, String phone,
            LocalTime openTime, LocalTime closeTime, Integer capacity) {
        Branch branch = new Branch();
        branch.code = code;
        branch.name = name;
        branch.address = address;
        branch.phone = phone;
        branch.openTime = openTime;
        branch.closeTime = closeTime;
        branch.capacity = capacity;
        branch.status = BranchStatus.ACTIVE;
        return branch;
    }

    public void update(String name, String address, String phone,
            LocalTime openTime, LocalTime closeTime, Integer capacity) {
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.capacity = capacity;
    }

    public void deactivate() {
        this.status = BranchStatus.INACTIVE;
    }

    public void activate() {
        this.status = BranchStatus.ACTIVE;
    }

    public boolean isDefaultBranch() {
        return DEFAULT_CODE.equals(code);
    }
}
