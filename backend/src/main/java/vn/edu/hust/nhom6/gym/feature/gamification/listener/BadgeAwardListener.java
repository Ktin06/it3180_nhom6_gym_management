package vn.edu.hust.nhom6.gym.feature.gamification.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import vn.edu.hust.nhom6.gym.feature.checkin.event.CheckinRecordedEvent;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeAwardService;

/**
 * Bộ lắng nghe sự kiện {@link CheckinRecordedEvent} từ F4 sau khi giao dịch check-in đã commit (UC-F19.1, research R3).
 *
 * <p>Giao dịch {@code REQUIRES_NEW} nằm trên {@link BadgeAwardService#awardAfterCheckin}, nằm bên trong khối
 * {@code try/catch} này, để mọi lỗi khi xét hoặc rollback giao dịch huy hiệu đều được ghi log {@code WARN} và
 * không bao giờ lan ngược làm hỏng phản hồi check-in (AC-F19.1.1-08).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BadgeAwardListener {
    private final BadgeAwardService badgeAwardService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCheckinRecorded(CheckinRecordedEvent event) {
        try {
            badgeAwardService.awardAfterCheckin(event.memberId(), event.checkedInAt());
        } catch (Exception ex) {
            log.warn("Không thể xét cấp huy hiệu sau check-in id={} cho hội viên id={}: {}",
                event.checkinId(), event.memberId(), ex.getMessage(), ex);
        }
    }
}
