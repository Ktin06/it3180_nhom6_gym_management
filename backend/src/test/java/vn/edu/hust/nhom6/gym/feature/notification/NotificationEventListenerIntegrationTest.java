package vn.edu.hust.nhom6.gym.feature.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.groupclass.BookingFixtures.Account;
import vn.edu.hust.nhom6.gym.feature.groupclass.dto.ClassDtos.SessionTimeRequest;
import vn.edu.hust.nhom6.gym.feature.groupclass.service.ClassSessionService;
import vn.edu.hust.nhom6.gym.feature.notification.service.NotificationService;

/**
 * Kiểm thử tích hợp listener F10 (S2-22, #180): nghe sự kiện {@code ClassSessionChanged} do
 * {@link ClassSessionService} của F8 phát sau khi commit và tạo thông báo độc lập cho từng hội viên.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class NotificationEventListenerIntegrationTest {
    static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 11, 21, 10, 0);
    static final LocalDateTime OLD_START_VN = LocalDateTime.of(2026, 11, 22, 18, 0);
    static final LocalDateTime NEW_START_VN = LocalDateTime.of(2026, 11, 22, 19, 30);

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired ClassSessionService classSessions;
    @MockitoSpyBean NotificationService notificationService;

    NotificationFixtures f;
    CurrentUser manager;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        f = new NotificationFixtures(jdbc, tokens);
        f.reset();
        Long managerUserId = f.bookings.f.user("quan-ly-f10@example.com", UserRole.BRANCH_MANAGER, f.cn01);
        manager = new CurrentUser(managerUserId, UserRole.BRANCH_MANAGER);
    }

    @AfterEach
    void tearDown() {
        reset(notificationService);
    }

    @Test
    @DisplayName("TC-F10.4.1-02a: đổi giờ buổi lớp tạo CLASS_RESCHEDULED (IN_APP và EMAIL) ghi giờ cũ, giờ mới theo giờ VN, không hạn xác nhận lại")
    void rescheduleCreatesNotificationsWithOldAndNewVietnamTimes() {
        Account hv1 = f.account(f.cn01);
        Account hv2 = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        Long booking1 = f.booking(sessionId, hv1.memberId(), "BOOKED");
        Long booking2 = f.booking(sessionId, hv2.memberId(), "BOOKED");

        classSessions.changeTime(manager, sessionId, new SessionTimeRequest(
            NotificationFixtures.utc(NEW_START_VN), NotificationFixtures.utc(NEW_START_VN.plusMinutes(60))));

        assertBookingRows(booking1, hv1.userId(), "CLASS_RESCHEDULED");
        assertBookingRows(booking2, hv2.userId(), "CLASS_RESCHEDULED");
        assertThat(f.rows("class_sessions", sessionId)).isEmpty();

        String content = (String) f.rows("class_bookings", booking1).getFirst().get("content");
        assertThat(content)
            .contains("Yoga")
            .contains("18:00")
            .contains("19:00")
            .contains("19:30")
            .contains("20:30")
            .contains("22/11/2026")
            .doesNotContain("xác nhận lại");
    }

    @Test
    @DisplayName("TC-F10.4.1-01a: đổi phòng buổi lớp tạo CLASS_ROOM_CHANGED ghi phòng cũ và phòng mới")
    void changeRoomCreatesNotificationsWithRoomNames() {
        Account hv = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        Long bookingId = f.booking(sessionId, hv.memberId(), "BOOKED");
        String oldRoomName = jdbc.queryForObject(
            "SELECT r.name FROM class_sessions cs JOIN rooms r ON r.id = cs.room_id WHERE cs.id = ?",
            String.class, sessionId);
        Long newRoomId = f.bookings.f.room(f.cn01, "Phòng Studio Mới", 40);

        classSessions.changeRoom(manager, sessionId, newRoomId);

        List<Map<String, Object>> rows = assertBookingRows(bookingId, hv.userId(), "CLASS_ROOM_CHANGED");
        assertThat(f.rows("class_sessions", sessionId)).isEmpty();
        String content = (String) rows.getFirst().get("content");
        assertThat(content).contains(oldRoomName).contains("Phòng Studio Mới").contains("18:00 ngày 22/11/2026");
    }

    @Test
    @DisplayName("TC-F10.4.1-01b: hủy buổi lớp tạo CLASS_CANCELLED cho mọi hội viên có chỗ vừa bị hủy và có tài khoản")
    void cancelClassCreatesNotifications() {
        Account hv1 = f.account(f.cn01);
        Account hv2 = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        // hv1 từng hủy một lượt cũ rồi đặt lại: thông báo phải gắn với lượt vừa bị hủy cùng buổi, không phải lượt cũ.
        Long oldBooking1 = f.booking(sessionId, hv1.memberId(), "CANCELLED");
        Long booking1 = f.booking(sessionId, hv1.memberId(), "BOOKED");
        Long booking2 = f.booking(sessionId, hv2.memberId(), "BOOKED");

        classSessions.cancel(manager, sessionId);

        assertBookingRows(booking1, hv1.userId(), "CLASS_CANCELLED");
        assertBookingRows(booking2, hv2.userId(), "CLASS_CANCELLED");
        assertThat(f.rows("class_bookings", oldBooking1)).isEmpty();
        assertThat(f.rows("class_sessions", sessionId)).isEmpty();
        assertThat((String) f.rows("class_bookings", booking1).getFirst().get("content"))
            .contains("Yoga")
            .contains("18:00 ngày 22/11/2026");
    }

    @Test
    @DisplayName("TC-F10.4.1-04a, TC-F10.4.1-05a: hội viên không có chỗ BOOKED hoặc chưa có tài khoản không nhận thông báo sự kiện lớp; chỗ của hội viên chưa có tài khoản vẫn giữ BOOKED")
    void nonBookedOrNoAccountMembersReceiveNothing() {
        Account bookedMember = f.account(f.cn01);
        Account cancelledMember = f.account(f.cn01);
        Account unrelatedMember = f.account(f.cn01);
        Long noAccountMemberId = f.memberWithoutAccount(f.cn01);

        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        Long bookedId = f.booking(sessionId, bookedMember.memberId(), "BOOKED");
        Long cancelledId = f.booking(sessionId, cancelledMember.memberId(), "CANCELLED");
        Long noAccountId = f.booking(sessionId, noAccountMemberId, "BOOKED");

        classSessions.changeTime(manager, sessionId, new SessionTimeRequest(
            NotificationFixtures.utc(NEW_START_VN), NotificationFixtures.utc(NEW_START_VN.plusMinutes(60))));

        assertBookingRows(bookedId, bookedMember.userId(), "CLASS_RESCHEDULED");
        assertThat(f.rows("class_bookings", cancelledId)).isEmpty();
        assertThat(f.rows("class_bookings", noAccountId)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT status FROM class_bookings WHERE id = ?", String.class, noAccountId))
            .isEqualTo("BOOKED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications WHERE user_id IN (?, ?)",
            Integer.class, cancelledMember.userId(), unrelatedMember.userId())).isZero();
    }

    @Test
    @DisplayName("TC-F10.4.1-03a: đổi giờ buổi lớp không có chỗ BOOKED nào (chỉ có chỗ đã hủy) thì không tạo dòng thông báo nào")
    void rescheduleWithoutBookedSeatsCreatesNoNotification() {
        Account cancelledMember = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        f.booking(sessionId, cancelledMember.memberId(), "CANCELLED");
        Integer before = jdbc.queryForObject("SELECT count(*) FROM notifications", Integer.class);

        classSessions.changeTime(manager, sessionId, new SessionTimeRequest(
            NotificationFixtures.utc(NEW_START_VN), NotificationFixtures.utc(NEW_START_VN.plusMinutes(60))));

        assertThat(jdbc.queryForObject("SELECT status FROM class_sessions WHERE id = ?", String.class, sessionId))
            .isEqualTo("RESCHEDULED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications", Integer.class)).isEqualTo(before);
    }

    @Test
    @DisplayName("TC-F10.4.1-06a: lỗi khi tạo thông báo không rollback thao tác F8 và không chặn người nhận khác")
    void notificationFailureDoesNotRollbackF8OrBlockOtherRecipients() {
        Account hvFail = f.account(f.cn01);
        Account hvOk = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        Long failBooking = f.booking(sessionId, hvFail.memberId(), "BOOKED");
        Long okBooking = f.booking(sessionId, hvOk.memberId(), "BOOKED");

        doThrow(new RuntimeException("Lỗi giả lập khi lưu thông báo"))
            .when(notificationService).create(eq(hvFail.userId()), any(), any(), any(), any(), any(), any());

        classSessions.changeTime(manager, sessionId, new SessionTimeRequest(
            NotificationFixtures.utc(NEW_START_VN), NotificationFixtures.utc(NEW_START_VN.plusMinutes(60))));

        Map<String, Object> sessionRow = jdbc.queryForMap(
            "SELECT status, start_at FROM class_sessions WHERE id = ?", sessionId);
        assertThat(sessionRow).containsEntry("status", "RESCHEDULED");
        assertThat(NotificationReminderIntegrationTest.instant(sessionRow.get("start_at")))
            .isEqualTo(NotificationFixtures.utc(NEW_START_VN).toInstant());

        assertBookingRows(okBooking, hvOk.userId(), "CLASS_RESCHEDULED");
        assertThat(f.rows("class_bookings", failBooking)).isEmpty();
    }

    @Test
    @DisplayName("TC-F10.4.1-01c: tên lớp trong thông báo sự kiện F8 lấy theo class_sessions.class_type_id dù khung lịch đổi loại lớp")
    void eventNotificationUsesSessionClassTypeNotSchedule() {
        Account hv = f.account(f.cn01);
        Long sessionId = f.session(f.cn01, OLD_START_VN, "SCHEDULED");
        Long bookingId = f.booking(sessionId, hv.memberId(), "BOOKED");
        Long pilatesTypeId = f.bookings.f.classType("Pilates");
        jdbc.update("""
            UPDATE class_schedules SET class_type_id = ?
            WHERE id = (SELECT class_schedule_id FROM class_sessions WHERE id = ?)""",
            pilatesTypeId, sessionId);

        classSessions.changeTime(manager, sessionId, new SessionTimeRequest(
            NotificationFixtures.utc(NEW_START_VN), NotificationFixtures.utc(NEW_START_VN.plusMinutes(60))));

        List<Map<String, Object>> rows = assertBookingRows(bookingId, hv.userId(), "CLASS_RESCHEDULED");
        assertThat((String) rows.getFirst().get("title")).contains("Yoga").doesNotContain("Pilates");
        assertThat((String) rows.getFirst().get("content")).contains("Yoga").doesNotContain("Pilates");
    }

    /**
     * AC-F10.4.1-01: mỗi hội viên có đúng hai dòng (IN_APP, EMAIL) gắn {@code related_entity = class_bookings}
     * và {@code related_id} là mã lượt đặt chỗ của chính người đó.
     */
    private List<Map<String, Object>> assertBookingRows(Long bookingId, Long userId, String type) {
        List<Map<String, Object>> rows = f.rows("class_bookings", bookingId);
        assertThat(rows).extracting(r -> r.get("channel")).containsExactly("IN_APP", "EMAIL");
        assertThat(rows).allSatisfy(r -> assertThat(r)
            .containsEntry("type", type)
            .containsEntry("user_id", userId));
        return rows;
    }
}
