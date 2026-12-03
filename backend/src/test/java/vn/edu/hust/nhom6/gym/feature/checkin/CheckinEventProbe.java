package vn.edu.hust.nhom6.gym.feature.checkin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import vn.edu.hust.nhom6.gym.feature.checkin.event.CheckinRecordedEvent;

/**
 * Bộ lắng nghe kiểm thử {@link CheckinRecordedEvent} ở pha {@link TransactionPhase#AFTER_COMMIT}.
 *
 * <p>Xác minh sự kiện chỉ được giao cho listener sau khi transaction check-in đã commit bền vững.
 */
@TestConfiguration
public class CheckinEventProbe {
    @Bean
    Recorder checkinEventRecorder() {
        return new Recorder();
    }

    public static class Recorder {
        private final List<CheckinRecordedEvent> events = new CopyOnWriteArrayList<>();

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        public void onCheckinRecorded(CheckinRecordedEvent event) {
            events.add(event);
        }

        public void reset() {
            events.clear();
        }

        public List<CheckinRecordedEvent> events() {
            return List.copyOf(events);
        }
    }
}
