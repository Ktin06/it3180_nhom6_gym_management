package vn.edu.hust.nhom6.gym.feature.checkin.event;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Sự kiện miền được phát ra sau khi một lượt check-in tại quầy được lưu thành công.
 *
 * <p>Sự kiện được phát bên trong transaction {@code @Transactional} của quá trình check-in.
 * Các module lắng nghe (như F19 chuỗi ngày tập và thành tích) phải đăng ký bằng
 * {@code @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)} để chỉ xử lý sau
 * khi lượt check-in đã commit bền vững vào cơ sở dữ liệu và tránh làm rollback giao dịch
 * check-in nếu phần xử lý phía sau gặp lỗi.
 *
 * @param checkinId id bản ghi {@code checkins}
 * @param memberId id hội viên check-in
 * @param branchId id chi nhánh nơi hội viên check-in
 * @param checkinDate ngày check-in theo giờ Việt Nam (giá trị lưu trong {@code checkins.checkin_date})
 * @param checkedInAt thời điểm check-in thực tế
 */
public record CheckinRecordedEvent(
    Long checkinId,
    Long memberId,
    Long branchId,
    LocalDate checkinDate,
    OffsetDateTime checkedInAt
) {
}
