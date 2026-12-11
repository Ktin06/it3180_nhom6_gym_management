package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PayrollServiceIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    @Autowired
    VnTime vnTime;

    HrFixtures fx;
    Long owner;
    Long memberUser;
    StaffAccount ql1;
    StaffAccount lt1;
    StaffAccount hlv1;
    StaffAccount hlvCn2;
    Long memberId;
    Long membershipId;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 8, 0));
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        owner = fx.owner("owner@gym.vn");
        memberUser = fx.memberUser("member@gym.vn");
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "NV001", "Lê Thu Hà", "0901111111", 12_000_000, null, "ACTIVE");
        lt1 = fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "NV002", "Nguyễn Bình", "0902222222", 5_000_000, null, "ACTIVE");
        hlv1 = fx.staff("hlv1@gym.vn", UserRole.TRAINER, fx.cn01, "NV004", "Trần Văn An", "0903333333", 6_000_000, new BigDecimal("0.1000"), "ACTIVE");
        hlvCn2 = fx.staff("hlv2@gym.vn", UserRole.TRAINER, fx.cn02, "NV005", "Phạm Cường", "0904444444", 7_000_000, new BigDecimal("0.1000"), "ACTIVE");

        memberId = jdbc.queryForObject("""
                INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
                VALUES (?, 'HV000100', 'Hội viên PT', '0909000100', 'ACTIVE') RETURNING id""",
                Long.class, fx.cn01);
        Long pkgId = jdbc.queryForObject("""
                INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
                VALUES (?, 'PT20', 'Gói PT 20', 'PT', 90, 20, 6000000, 'ACTIVE') RETURNING id""",
                Long.class, fx.cn01);
        membershipId = jdbc.queryForObject("""
                INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id,
                    start_date, end_date, total_sessions, remaining_sessions, status)
                VALUES (?, ?, 'PT', ?, ?, '2026-10-01', '2027-01-30', 20, 10, 'ACTIVE') RETURNING id""",
                Long.class, memberId, pkgId, fx.cn01, fx.cn01);
    }

    @Test
    @DisplayName("TC-F13.5.1-01a: Tính đúng công thức lương cứng, hoa hồng PT, khấu trừ ca vắng và số đếm hiển thị")
    void calculatesFullPayrollFormulaAndCounts() throws Exception {
        for (int day = 1; day <= 24; day++) {
            Long shiftId = insertShift(hlv1.staffId(), fx.cn01, LocalDate.of(2026, 11, day), LocalTime.of(8, 0), LocalTime.of(12, 0));
            if (day == 1 || day == 2) {
                insertAttendance(hlv1.staffId(), shiftId, "ABSENT", null, null);
            } else if (day == 3) {
                insertAttendance(hlv1.staffId(), shiftId, "LATE",
                        vnTime.at(LocalDate.of(2026, 11, 3), LocalTime.of(8, 15)), null);
            }
        }
        for (int day = 1; day <= 10; day++) {
            insertPtSession(hlv1.staffId(), fx.cn01,
                    vnTime.at(LocalDate.of(2026, 11, day), LocalTime.of(14, 0)),
                    vnTime.at(LocalDate.of(2026, 11, day), LocalTime.of(15, 0)),
                    "DONE", 30_000,
                    vnTime.at(LocalDate.of(2026, 11, day), LocalTime.of(15, 5)));
        }
        insertPtSession(hlv1.staffId(), fx.cn01,
                vnTime.at(LocalDate.of(2026, 11, 15), LocalTime.of(16, 0)),
                vnTime.at(LocalDate.of(2026, 11, 15), LocalTime.of(17, 0)),
                "NO_SHOW", null, null);

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-11"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.rows.length()").value(3))
                .andExpect(jsonPath("$.rows[2].staffId").value(hlv1.staffId()))
                .andExpect(jsonPath("$.rows[2].scheduledShifts").value(24))
                .andExpect(jsonPath("$.rows[2].absentShifts").value(2))
                .andExpect(jsonPath("$.rows[2].lateShifts").value(1))
                .andExpect(jsonPath("$.rows[2].earlyLeaveShifts").value(0))
                .andExpect(jsonPath("$.rows[2].ptSessionsDone").value(10))
                .andExpect(jsonPath("$.rows[2].baseAmount").value(6_000_000))
                .andExpect(jsonPath("$.rows[2].commissionAmount").value(300_000))
                .andExpect(jsonPath("$.rows[2].deduction").value(500_000))
                .andExpect(jsonPath("$.rows[2].total").value(5_800_000))
                .andExpect(jsonPath("$.rows[2].status").value("DRAFT"));
    }

    @Test
    @DisplayName("TC-F13.5.1-02a: Hoa hồng tính theo ngày tập giờ Việt Nam, không theo ngày xác nhận")
    void commissionUsesSessionStartDateInVnTime() throws Exception {
        // Buổi 18:00 ngày 30/11 VN, xác nhận 01/12 -> vào tháng 11
        insertPtSession(hlv1.staffId(), fx.cn01,
                vnTime.at(LocalDate.of(2026, 11, 30), LocalTime.of(18, 0)),
                vnTime.at(LocalDate.of(2026, 11, 30), LocalTime.of(19, 0)),
                "DONE", 30_000,
                vnTime.at(LocalDate.of(2026, 12, 1), LocalTime.of(9, 0)));

        // Buổi 00:30 ngày 01/12 VN (= 30/11 17:30Z) -> không vào tháng 11
        insertPtSession(hlv1.staffId(), fx.cn01,
                OffsetDateTime.parse("2026-11-30T17:30:00Z"),
                OffsetDateTime.parse("2026-11-30T18:30:00Z"),
                "DONE", 30_000,
                OffsetDateTime.parse("2026-11-30T18:35:00Z"));

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[2].staffId").value(hlv1.staffId()))
                .andExpect(jsonPath("$.rows[2].ptSessionsDone").value(1))
                .andExpect(jsonPath("$.rows[2].commissionAmount").value(30_000));
    }

    @Test
    @DisplayName("TC-F13.5.1-04b: Nhân viên không có ca, không có buổi PT nhận đủ lương cứng, khấu trừ 0, hoa hồng 0")
    void staffWithoutShiftsOrPtSessionsGetsBaseSalary() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].staffId").value(ql1.staffId()))
                .andExpect(jsonPath("$.rows[0].commissionAmount").value(0))
                .andExpect(jsonPath("$.rows[0].deduction").value(0))
                .andExpect(jsonPath("$.rows[0].total").value(12_000_000))
                .andExpect(jsonPath("$.rows[1].staffId").value(lt1.staffId()))
                .andExpect(jsonPath("$.rows[1].scheduledShifts").value(0))
                .andExpect(jsonPath("$.rows[1].commissionAmount").value(0))
                .andExpect(jsonPath("$.rows[1].deduction").value(0))
                .andExpect(jsonPath("$.rows[1].total").value(5_000_000));
    }

    @Test
    @DisplayName("TC-F13.5.1-06a: Ca đã bỏ và ca tháng khác không tính; ca 22:00 ngày 30/11 giờ Việt Nam được tính vào tháng 11")
    void excludesDeletedAndOtherMonthShiftsIncludesLateNightVnShift() throws Exception {
        // 23 ca bình thường trong tháng 11
        for (int day = 1; day <= 23; day++) {
            insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, day), LocalTime.of(8, 0), LocalTime.of(12, 0));
        }
        // Ca thứ 24: 22:00–23:30 ngày 30/11 giờ VN (15:00–16:30Z 30/11)
        insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 30), LocalTime.of(22, 0), LocalTime.of(23, 30));

        // 1 ca đã bỏ trong tháng 11 (không tính)
        Long deletedShift = insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 25), LocalTime.of(8, 0), LocalTime.of(12, 0));
        jdbc.update("UPDATE shifts SET deleted_at = now() WHERE id = ?", deletedShift);

        // 1 ca ngày 01/12 ghi ABSENT (không tính vào tháng 11)
        Long decShift = insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 12, 1), LocalTime.of(8, 0), LocalTime.of(12, 0));
        insertAttendance(lt1.staffId(), decShift, "ABSENT", null, null);

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[1].staffId").value(lt1.staffId()))
                .andExpect(jsonPath("$.rows[1].scheduledShifts").value(24))
                .andExpect(jsonPath("$.rows[1].absentShifts").value(0))
                .andExpect(jsonPath("$.rows[1].deduction").value(0));
    }

    @Test
    @DisplayName("TC-F13.5.1-07a: Tính lại ghi đè bản nháp theo chấm công mới và không trùng dòng")
    void recalculateOverwritesDraftWithoutDuplicate() throws Exception {
        Long s1 = insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 10), LocalTime.of(8, 0), LocalTime.of(12, 0));
        insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 11), LocalTime.of(8, 0), LocalTime.of(12, 0));

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[1].deduction").value(0));

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", s1)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ABSENT\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[1].deduction").value(2_500_000))
                .andExpect(jsonPath("$.rows[1].total").value(2_500_000));

        assertThat(fx.count("payrolls")).isEqualTo(3);
    }

    @Test
    @DisplayName("TC-F13.5.1-08a: Tính lại không làm thay đổi các dòng đã CONFIRMED dù lương cứng đã đổi")
    void recalculateDoesNotTouchConfirmedRows() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        jdbc.update("UPDATE staff SET base_salary = 9999999 WHERE id = ?", hlv1.staffId());

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.rows[2].staffId").value(hlv1.staffId()))
                .andExpect(jsonPath("$.rows[2].baseAmount").value(6_000_000))
                .andExpect(jsonPath("$.rows[2].status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("TC-F13.5.1-09a: Chỉ tính lương cho tháng đã kết thúc; tháng hiện tại và tương lai trả 422")
    void rejectsCurrentAndFutureMonths() throws Exception {
        for (String month : new String[]{"2026-12", "2027-01"}) {
            mvc.perform(post("/api/v1/hr/payrolls/calculate")
                            .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"month\": \"" + month + "\"}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.detail").value("Chỉ tính lương cho tháng đã kết thúc."));
        }
    }

    @Test
    @DisplayName("TC-F13.5.1-10a: Chép branch_id từ staff vào payrolls và cô lập theo chi nhánh")
    void copiesBranchIdAndIsolatesByBranch() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT branch_id FROM payrolls WHERE staff_id = ? AND month = '2026-11'", hlv1.staffId());
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(fx.cn01);

        // Chi nhánh 2 không thấy bảng lương chi nhánh 1
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .param("branchId", String.valueOf(fx.cn02))
                        .with(fx.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").isEmpty())
                .andExpect(jsonPath("$.rows.length()").value(0));

        // Quản lý chi nhánh 1 cố xem chi nhánh 2 bị 403
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .param("branchId", String.valueOf(fx.cn02))
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F13.5.1-11a: Lễ tân, huấn luyện viên, hội viên không xem và không tính được bảng lương (403)")
    void rejectsReceptionistTrainerAndMember() throws Exception {
        for (StaffAccount acc : new StaffAccount[]{lt1, hlv1}) {
            UserRole role = acc == lt1 ? UserRole.RECEPTIONIST : UserRole.TRAINER;
            mvc.perform(get("/api/v1/hr/payrolls")
                            .param("month", "2026-11")
                            .with(fx.bearer(acc.userId(), role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/hr/payrolls/calculate")
                            .with(fx.bearer(acc.userId(), role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"month\": \"2026-11\"}"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .with(fx.bearer(memberUser, UserRole.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F13.5.2-01a: Chốt bảng lương chuyển mọi dòng DRAFT sang CONFIRMED")
    void confirmLocksAllDraftRows() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.rows[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$.rows[1].status").value("CONFIRMED"))
                .andExpect(jsonPath("$.rows[2].status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("TC-F13.5.2-02a: Chốt tự tính lại số mới nhất sau khi chấm công thay đổi mà không cần bấm tính lại")
    void confirmRecalculatesLatestAttendanceBeforeLocking() throws Exception {
        Long s1 = insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 10), LocalTime.of(8, 0), LocalTime.of(12, 0));
        insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 11), LocalTime.of(8, 0), LocalTime.of(12, 0));

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[1].deduction").value(0));

        insertAttendance(lt1.staffId(), s1, "ABSENT", null, null);

        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.rows[1].staffId").value(lt1.staffId()))
                .andExpect(jsonPath("$.rows[1].deduction").value(2_500_000))
                .andExpect(jsonPath("$.rows[1].total").value(2_500_000))
                .andExpect(jsonPath("$.rows[1].status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("TC-F13.5.2-03a: Chặn chốt khi còn 2 buổi PT BOOKED trong tháng và giữ nguyên DRAFT")
    void confirmBlockedWhenBookedPtSessionsRemain() throws Exception {
        insertPtSession(hlv1.staffId(), fx.cn01,
                vnTime.at(LocalDate.of(2026, 11, 20), LocalTime.of(9, 0)),
                vnTime.at(LocalDate.of(2026, 11, 20), LocalTime.of(10, 0)),
                "BOOKED", null, null);
        insertPtSession(hlv1.staffId(), fx.cn01,
                vnTime.at(LocalDate.of(2026, 11, 21), LocalTime.of(9, 0)),
                vnTime.at(LocalDate.of(2026, 11, 21), LocalTime.of(10, 0)),
                "BOOKED", null, null);

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(
                        "Còn 2 buổi PT trong tháng 11/2026 chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương."));

        long stillDraft = jdbc.queryForObject(
                "SELECT count(*) FROM payrolls WHERE month = '2026-11' AND status = 'DRAFT'", Long.class);
        assertThat(stillDraft).isEqualTo(3);
    }

    @Test
    @DisplayName("TC-F13.5.2-04a: Chốt tháng chưa tính trả 422 đúng thông báo")
    void confirmWithoutCalculateReturns422() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-10\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Chưa tính lương tháng 10/2026."));
    }

    @Test
    @DisplayName("TC-F13.5.2-05a: Đánh dấu đã trả chuyển mọi dòng CONFIRMED sang PAID và giữ nguyên số tiền")
    void markPaidTransitionsConfirmedToPaid() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/mark-paid")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\", \"payrollIds\": " + payrollIds() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.rows[0].status").value("PAID"))
                .andExpect(jsonPath("$.rows[1].status").value("PAID"))
                .andExpect(jsonPath("$.rows[2].status").value("PAID"))
                .andExpect(jsonPath("$.totals.total").value(23_000_000));
    }

    @Test
    @DisplayName("TC-F13.5.2-10a: Đánh dấu đã trả theo bảng cũ bị từ chối, không dòng nào đổi trạng thái")
    void markPaidWithStaleRowSetReturns422() throws Exception {
        calculateAndConfirmNovember();
        String seen = payrollIds();
        fx.staff("lt9@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "NV009", "Phạm Văn Mới", "0909999999", 4_000_000, null, "ACTIVE");
        calculateAndConfirmNovember();

        mvc.perform(post("/api/v1/hr/payrolls/mark-paid")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\", \"payrollIds\": " + seen + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(
                        "Bảng lương tháng 11/2026 đã thay đổi. Kiểm tra lại bảng rồi đánh dấu đã trả."));
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject("SELECT count(*) FROM payrolls WHERE status = 'PAID'", Long.class))
                .isZero();
    }

    private void calculateAndConfirmNovember() throws Exception {
        for (String path : new String[]{"/api/v1/hr/payrolls/calculate", "/api/v1/hr/payrolls/confirm"}) {
            mvc.perform(post(path)
                            .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"month\": \"2026-11\"}"))
                    .andExpect(status().isOk());
        }
    }

    private String payrollIds() {
        return jdbc.queryForList("SELECT id FROM payrolls WHERE month = '2026-11' ORDER BY id", Long.class)
                .toString();
    }

    @Test
    @DisplayName("TC-F13.5.2-06a: Đánh dấu đã trả khi mới DRAFT hoặc chưa tính trả 422")
    void markPaidWhenNotConfirmedReturns422() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/hr/payrolls/mark-paid")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\", \"payrollIds\": [1]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Bảng lương tháng 11/2026 chưa chốt."));
    }

    @Test
    @DisplayName("TC-F13.5.2-08a: Chủ chuỗi xem bảng lương cùng số liệu với quản lý, ba API ghi trả 403")
    void ownerCanViewSamePayrollButCannotMutate() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .param("branchId", String.valueOf(fx.cn01))
                        .with(fx.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.rows.length()").value(3))
                .andExpect(jsonPath("$.totals.total").value(23_000_000));

        for (String path : new String[]{"/api/v1/hr/payrolls/calculate", "/api/v1/hr/payrolls/confirm", "/api/v1/hr/payrolls/mark-paid"}) {
            mvc.perform(post(path)
                            .with(fx.bearer(owner, UserRole.SUPER_ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"month\": \"2026-11\", \"payrollIds\": [1]}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-F13.5.2-09a: Xem bảng lương trả dòng tổng cộng chính xác các cột tiền của nhiều nhân viên")
    void sheetTotalsAggregateAllRowsAccurately() throws Exception {
        Long s1 = insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 5), LocalTime.of(8, 0), LocalTime.of(12, 0));
        insertShift(lt1.staffId(), fx.cn01, LocalDate.of(2026, 11, 6), LocalTime.of(8, 0), LocalTime.of(12, 0));
        insertAttendance(lt1.staffId(), s1, "ABSENT", null, null);

        insertPtSession(hlv1.staffId(), fx.cn01,
                vnTime.at(LocalDate.of(2026, 11, 10), LocalTime.of(9, 0)),
                vnTime.at(LocalDate.of(2026, 11, 10), LocalTime.of(10, 0)),
                "DONE", 200_000,
                vnTime.at(LocalDate.of(2026, 11, 10), LocalTime.of(10, 5)));

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        // Base: 12M + 5M + 6M = 23M; Commission: 200k; Deduction: 2.5M; Total: 20.7M
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows.length()").value(3))
                .andExpect(jsonPath("$.totals.baseAmount").value(23_000_000))
                .andExpect(jsonPath("$.totals.commissionAmount").value(200_000))
                .andExpect(jsonPath("$.totals.deduction").value(2_500_000))
                .andExpect(jsonPath("$.totals.total").value(20_700_000));
    }

    @Test
    @DisplayName("F13 (T063 / #443): Tính lương ở chi nhánh mới không ghi đè dòng DRAFT của chi nhánh cũ sau khi chuyển chi nhánh")
    void calculateAtNewBranchDoesNotOverwriteOldBranchDraftAfterTransfer() throws Exception {
        StaffAccount ql2 = fx.staff(
                "ql2@gym.vn", UserRole.BRANCH_MANAGER, fx.cn02, "NV006", "Đỗ Minh", "0905555555",
                11_000_000, null, "ACTIVE");

        // Bước 1: CN01 tính lương nháp tháng 2026-11 -> tạo dòng DRAFT cho lt1 (branch_id = CN01, base = 5M)
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        // Bước 2: Chuyển lt1 sang CN02 và đổi mức lương cơ bản để kiểm chứng dòng DRAFT cũ không bị ghi đè
        jdbc.update("UPDATE staff SET branch_id = ?, base_salary = 9000000 WHERE id = ?", fx.cn02, lt1.staffId());

        // Bước 3: CN02 tính lương tháng 2026-11 -> chỉ trả nhân viên thuộc bảng lương CN02 (ql2, hlvCn2)
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql2.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows.length()").value(2))
                .andExpect(jsonPath("$.totals.total").value(18_000_000));

        // Dòng DRAFT của lt1 thuộc CN01 giữ nguyên branch_id và số tiền ban đầu
        var oldRow = jdbc.queryForMap(
                "SELECT branch_id, base_amount, total, status FROM payrolls WHERE staff_id = ? AND month = '2026-11'",
                lt1.staffId());
        assertThat(((Number) oldRow.get("branch_id")).longValue()).isEqualTo(fx.cn01);
        assertThat(((Number) oldRow.get("base_amount")).intValue()).isEqualTo(5_000_000);
        assertThat(((Number) oldRow.get("total")).intValue()).isEqualTo(5_000_000);
        assertThat(oldRow.get("status")).isEqualTo("DRAFT");
    }

    private Long insertShift(Long staffId, Long branchId, LocalDate date, LocalTime start, LocalTime end) {
        return fx.shift(staffId, branchId, vnTime.at(date, start), vnTime.at(date, end), ql1.userId());
    }

    private void insertAttendance(
            Long staffId, Long shiftId, String status, OffsetDateTime checkInAt, OffsetDateTime checkOutAt) {
        jdbc.update("""
                INSERT INTO attendances (staff_id, shift_id, status, check_in_at, check_out_at)
                VALUES (?, ?, ?, ?, ?)""",
                staffId, shiftId, status, checkInAt, checkOutAt);
    }

    private void insertPtSession(
            Long trainerId,
            Long branchId,
            OffsetDateTime startAt,
            OffsetDateTime endAt,
            String status,
            Integer commissionAmount,
            OffsetDateTime confirmedAt) {
        jdbc.update("""
                INSERT INTO pt_sessions (membership_id, member_id, trainer_id, branch_id, start_at, end_at,
                    status, commission_amount, confirmed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                membershipId, memberId, trainerId, branchId, startAt, endAt, status, commissionAmount, confirmedAt);
    }
}
