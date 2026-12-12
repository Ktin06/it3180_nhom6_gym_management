package vn.edu.hust.nhom6.gym.feature.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import vn.edu.hust.nhom6.gym.common.mail.EmailSender;
import vn.edu.hust.nhom6.gym.feature.notification.entity.Notification;
import vn.edu.hust.nhom6.gym.feature.notification.entity.NotificationRelatedEntity;
import vn.edu.hust.nhom6.gym.feature.notification.entity.NotificationStatus;
import vn.edu.hust.nhom6.gym.feature.notification.entity.NotificationType;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.notification.repository.NotificationRepository;
import vn.edu.hust.nhom6.gym.feature.notification.service.EmailDispatchService.DispatchResult;

/** Kiểm thử đơn vị {@link EmailDispatchService}: lỗi trước bước gửi phải đánh dấu FAILED ở giao dịch riêng. */
class EmailDispatchServiceTest {

    @Test
    @DisplayName("TC-F10.1.1-07l: lỗi trước bước gửi email đánh dấu FAILED trong giao dịch riêng để không kẹt PENDING")
    void errorBeforeSendMarksFailedInSeparateTransaction() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        NotificationQueryRepository queries = mock(NotificationQueryRepository.class);
        EmailSender emailSender = mock(EmailSender.class);
        OffsetDateTime now = OffsetDateTime.of(2026, 11, 21, 3, 0, 0, 0, ZoneOffset.UTC);

        Notification row = Notification.email(10L, NotificationType.CLASS_REMINDER, "Nhắc lớp", "Nội dung",
            NotificationRelatedEntity.CLASS_BOOKINGS, 1L, now);
        when(queries.findDueEmailIds(now, EmailDispatchService.BATCH_SIZE)).thenReturn(List.of(99L));
        when(notifications.lockPendingEmail(99L)).thenReturn(Optional.of(row));
        when(queries.findEmailTarget(99L, now)).thenThrow(new IllegalStateException("Dữ liệu hỏng"));

        int[] txCommits = {0};
        int[] txRollbacks = {0};
        AbstractPlatformTransactionManager txManager = new AbstractPlatformTransactionManager() {
            @Override
            protected Object doGetTransaction() {
                return new Object();
            }

            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
            }

            @Override
            protected void doCommit(DefaultTransactionStatus status) {
                txCommits[0]++;
            }

            @Override
            protected void doRollback(DefaultTransactionStatus status) {
                txRollbacks[0]++;
            }
        };

        EmailDispatchService service = new EmailDispatchService(
            notifications, queries, emailSender, txManager, new MockEnvironment());

        DispatchResult result = service.dispatchDue(now);

        assertThat(result).isEqualTo(new DispatchResult(0, 1, 0));
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(txRollbacks[0]).isEqualTo(1);
        assertThat(txCommits[0]).isEqualTo(1);
        verifyNoInteractions(emailSender);
    }
}
