package vn.edu.hust.nhom6.gym.feature.notification.service;

import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.groupclass.event.ClassSessionChanged;
import vn.edu.hust.nhom6.gym.feature.notification.entity.NotificationRelatedEntity;
import vn.edu.hust.nhom6.gym.feature.notification.entity.NotificationType;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationQueryRepository.BookingRecipient;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationQueryRepository.ClassSessionContext;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationQueryRepository.PtCancelContext;
import vn.edu.hust.nhom6.gym.feature.trainer.event.PtSessionCancelledByManagerEvent;
import vn.edu.hust.nhom6.gym.feature.trainer.event.PtSessionCancelledByPackageEndEvent;

/**
 * Nhận sự kiện thay đổi buổi lớp nhóm ({@link ClassSessionChanged}) do F8 phát sau khi commit
 * ({@code TransactionSynchronization.afterCommit}), tạo thông báo {@code IN_APP} + {@code EMAIL} cho từng
 * hội viên liên quan trong giao dịch mới độc lập ({@code REQUIRES_NEW}) qua
 * {@link NotificationTransactionalCreator}.
 *
 * <p>Theo ADR 0014: không có {@code CLASS_PROMOTED}, không có hạn xác nhận lại. Mọi lỗi khi xử lý sự kiện
 * hoặc lưu thông báo cho một người đều được bắt và ghi log, không bao giờ rollback thao tác F8 hoặc chặn
 * các người nhận còn lại.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_DATE = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy");

    private final NotificationQueryRepository queries;
    private final NotificationTransactionalCreator creator;

    @EventListener
    public void onClassSessionChanged(ClassSessionChanged event) {
        if (event == null || event.affectedMemberIds().isEmpty()) {
            return;
        }
        try {
            switch (event.kind()) {
                case TIME_CHANGED -> handleRescheduled(event);
                case ROOM_CHANGED -> handleRoomChanged(event);
                case CANCELLED -> handleCancelled(event);
            }
        } catch (Exception ex) {
            log.error("Lỗi xử lý sự kiện {} cho buổi lớp sessionId={}", event.kind(), event.sessionId(), ex);
        }
    }

    /** UC-F9.7 (BR-F9.17, AC-F9.7.1-05): quản lý chi nhánh hủy hộ buổi PT → tạo thông báo PT_SESSION_CANCELLED. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPtSessionCancelledByManager(PtSessionCancelledByManagerEvent event) {
        if (event == null || event.memberId() == null) {
            return;
        }
        try {
            PtCancelContext ctx = queries.findPtCancelContext(event.memberId(), event.trainerId(), event.branchId())
                .orElse(null);
            if (ctx == null) {
                return;
            }
            String trainerPart = ctx.trainerName() != null ? " với huấn luyện viên " + ctx.trainerName() : "";
            String branchPart = ctx.branchName() != null ? " tại " + ctx.branchName() : "";
            String reasonPart = event.reason() != null && !event.reason().isBlank()
                ? " Lý do: " + event.reason() + "." : "";
            String title = "Buổi tập PT đã bị hủy";
            String content = "Buổi tập PT lúc " + formatInstantVn(event.startAt()) + trainerPart + branchPart
                + " đã bị quản lý chi nhánh hủy." + reasonPart + " Gói tập của bạn không bị trừ buổi.";

            creator.createInNewTransaction(ctx.userId(), NotificationType.PT_SESSION_CANCELLED, title, content,
                NotificationRelatedEntity.PT_SESSIONS, event.sessionId(), event.branchId());
        } catch (Exception ex) {
            log.error("Lỗi tạo thông báo PT_SESSION_CANCELLED khi quản lý hủy buổi PT sessionId={}",
                event.sessionId(), ex);
        }
    }

    /** Hủy buổi PT tương lai vì gói PT vừa hết buổi mà không có gói nối tiếp đủ điều kiện. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPtSessionCancelledByPackageEnd(PtSessionCancelledByPackageEndEvent event) {
        if (event == null || event.memberId() == null) {
            return;
        }
        try {
            PtCancelContext ctx = queries.findPtCancelContext(event.memberId(), event.trainerId(), event.branchId())
                .orElse(null);
            if (ctx == null) {
                return;
            }
            String trainerPart = ctx.trainerName() != null ? " với huấn luyện viên " + ctx.trainerName() : "";
            String branchPart = ctx.branchName() != null ? " tại " + ctx.branchName() : "";
            String title = "Buổi tập PT đã bị hủy";
            String content = "Buổi tập PT lúc " + formatInstantVn(event.startAt()) + trainerPart + branchPart
                + " đã bị hủy do gói PT của bạn đã hết buổi và không có gói nối tiếp phù hợp.";

            creator.createInNewTransaction(ctx.userId(), NotificationType.PT_SESSION_CANCELLED, title, content,
                NotificationRelatedEntity.PT_SESSIONS, event.sessionId(), event.branchId());
        } catch (Exception ex) {
            log.error("Lỗi tạo thông báo PT_SESSION_CANCELLED khi hết gói PT sessionId={}",
                event.sessionId(), ex);
        }
    }

    /** UC-F10.4 (ADR 0014): đổi giờ buổi lớp → ghi giờ cũ và giờ mới theo giờ Việt Nam, giữ nguyên chỗ. */
    private void handleRescheduled(ClassSessionChanged event) {
        List<BookingRecipient> recipients = queries.findBookedRecipients(event.sessionId(), event.affectedMemberIds());
        if (recipients.isEmpty()) {
            return;
        }
        ClassSessionContext ctx = queries.findClassSessionContext(event.sessionId()).orElse(null);
        String className = ctx != null ? ctx.className() : "lớp nhóm";
        String location = ctx != null ? " tại " + ctx.roomName() + ", " + ctx.branchName() : "";
        String title = "Lịch lớp " + className + " đã đổi giờ";
        String content = "Lớp " + className + location
            + " đã đổi giờ từ " + formatRangeVn(event.before().startAt(), event.before().endAt())
            + " sang " + formatRangeVn(event.after().startAt(), event.after().endAt())
            + ". Chỗ đặt của bạn vẫn được giữ nguyên.";

        notifyEach(recipients, NotificationType.CLASS_RESCHEDULED, title, content, event.branchId());
    }

    /** Đổi phòng buổi lớp → ghi tên phòng cũ, phòng mới và giờ học theo giờ Việt Nam. */
    private void handleRoomChanged(ClassSessionChanged event) {
        List<BookingRecipient> recipients = queries.findBookedRecipients(event.sessionId(), event.affectedMemberIds());
        if (recipients.isEmpty()) {
            return;
        }
        ClassSessionContext ctx = queries.findClassSessionContext(event.sessionId()).orElse(null);
        Map<Long, String> rooms = queries.findRoomNames(List.of(event.before().roomId(), event.after().roomId()));
        String className = ctx != null ? ctx.className() : "lớp nhóm";
        String branchPart = ctx != null ? " tại " + ctx.branchName() : "";
        String oldRoom = rooms.getOrDefault(event.before().roomId(), "phòng cũ");
        String newRoom = rooms.getOrDefault(event.after().roomId(), "phòng mới");
        String title = "Lớp " + className + " đã đổi phòng";
        String content = "Lớp " + className + " lúc " + formatInstantVn(event.after().startAt()) + branchPart
            + " đã đổi từ " + oldRoom + " sang " + newRoom + ". Chỗ đặt của bạn vẫn được giữ nguyên.";

        notifyEach(recipients, NotificationType.CLASS_ROOM_CHANGED, title, content, event.branchId());
    }

    /**
     * Hủy buổi lớp → gửi cho hội viên có tài khoản nằm trong {@code affectedMemberIds}, gắn với lượt đặt
     * vừa bị hủy theo buổi ({@code cancel_reason = SESSION_CANCELLED}).
     */
    private void handleCancelled(ClassSessionChanged event) {
        List<BookingRecipient> recipients =
            queries.findSessionCancelledRecipients(event.sessionId(), event.affectedMemberIds());
        if (recipients.isEmpty()) {
            return;
        }
        ClassSessionContext ctx = queries.findClassSessionContext(event.sessionId()).orElse(null);
        String className = ctx != null ? ctx.className() : "lớp nhóm";
        String location = ctx != null ? " tại " + ctx.roomName() + ", " + ctx.branchName() : "";
        String title = "Buổi lớp " + className + " đã bị hủy";
        String content = "Buổi lớp " + className + " lúc " + formatInstantVn(event.before().startAt()) + location
            + " đã bị hủy. Chỗ đặt của bạn được hủy và không tính vi phạm.";

        notifyEach(recipients, NotificationType.CLASS_CANCELLED, title, content, event.branchId());
    }

    /**
     * AC-F10.4.1-01: mỗi người nhận một cặp thông báo gắn {@code related_entity = class_bookings} và
     * {@code related_id} là mã lượt đặt chỗ của chính người đó. Lỗi của một người không chặn người khác.
     */
    private void notifyEach(
            List<BookingRecipient> recipients,
            NotificationType type,
            String title,
            String content,
            Long branchId) {
        for (BookingRecipient r : recipients) {
            try {
                creator.createInNewTransaction(r.userId(), type, title, content,
                    NotificationRelatedEntity.CLASS_BOOKINGS, r.bookingId(), branchId);
            } catch (Exception ex) {
                log.error("Lỗi tạo thông báo {} cho userId={}, class_bookings={}",
                    type, r.userId(), r.bookingId(), ex);
            }
        }
    }

    private static String formatInstantVn(OffsetDateTime instant) {
        return instant.atZoneSameInstant(VnTime.ZONE).format(TIME_DATE);
    }

    private static String formatRangeVn(OffsetDateTime start, OffsetDateTime end) {
        ZonedDateTime startVn = start.atZoneSameInstant(VnTime.ZONE);
        ZonedDateTime endVn = end.atZoneSameInstant(VnTime.ZONE);
        if (startVn.toLocalDate().equals(endVn.toLocalDate())) {
            return startVn.format(TIME_ONLY) + "–" + endVn.format(TIME_ONLY) + " ngày " + startVn.format(DATE_ONLY);
        }
        return startVn.format(TIME_DATE) + " – " + endVn.format(TIME_DATE);
    }
}
