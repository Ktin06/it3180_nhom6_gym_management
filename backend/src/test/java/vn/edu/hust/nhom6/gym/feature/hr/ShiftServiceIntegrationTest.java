package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ShiftServiceIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    HrFixtures fx;
    StaffAccount ql1;
    StaffAccount lt1;
    StaffAccount lt2;
    StaffAccount inactive1;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 8, 0));
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "QL01", "Quản lý 1", "0901111111", 12_000_000, null, "ACTIVE");
        lt1 = fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT01", "Lễ tân 1", "0902222222", 6_000_000, null, "ACTIVE");
        lt2 = fx.staff("lt2@gym.vn", UserRole.RECEPTIONIST, fx.cn02, "LT02", "Lễ tân 2", "0903333333", 6_000_000, null, "ACTIVE");
        inactive1 = fx.staff("in1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT09", "Lễ tân nghỉ", "0904444444", 6_000_000, null, "INACTIVE");
    }

    @Test
    @DisplayName("TC-F13.1.1-01a: Xếp ca mới lưu giờ UTC, đúng branch_id và created_by")
    void createShiftSavesUtcAndAuditFields() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"06:00\", \"endTime\": \"14:00\"}",
                                lt1.staffId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.staffId").value(lt1.staffId()))
                .andExpect(jsonPath("$.startTime").value("06:00"))
                .andExpect(jsonPath("$.endTime").value("14:00"))
                .andExpect(jsonPath("$.attendance.status").value("NOT_STARTED"));

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT branch_id, created_by, start_at, end_at FROM shifts WHERE staff_id = ?",
                lt1.staffId());
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(fx.cn01);
        assertThat(((Number) row.get("created_by")).longValue()).isEqualTo(ql1.userId());
        assertThat(((java.sql.Timestamp) row.get("start_at")).toInstant().toString()).isEqualTo("2026-12-05T23:00:00Z");
    }

    @Test
    @DisplayName("TC-F13.1.1-02a: Quản lý tự xếp ca cho chính mình thành công")
    void managerCanScheduleShiftForSelf() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                ql1.staffId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.staffId").value(ql1.staffId()));
    }

    @Test
    @DisplayName("TC-F13.1.1-03a: Xếp ca cho nhân viên chi nhánh khác hoặc INACTIVE bị 422")
    void rejectsOtherBranchOrInactiveStaff() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                lt2.staffId())))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                inactive1.staffId())))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.1.1-04a: Giờ kết thúc bằng hoặc nhỏ hơn giờ bắt đầu trả 422")
    void rejectsNonPositiveDuration() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"10:00\", \"endTime\": \"10:00\"}",
                                lt1.staffId())))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"14:00\", \"endTime\": \"10:00\"}",
                                lt1.staffId())))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.1.1-05a: Xếp ca ở thời điểm đã bắt đầu trả 422")
    void rejectsShiftAlreadyStarted() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-05\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                lt1.staffId())))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.1.1-06a: Trùng khung giờ bị 422, ca nối tiếp đúng giờ kết thúc được 201")
    void rejectsOverlappingAllowsAdjacent() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"06:00\", \"endTime\": \"14:00\"}",
                                lt1.staffId())))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"13:00\", \"endTime\": \"18:00\"}",
                                lt1.staffId())))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"14:00\", \"endTime\": \"18:00\"}",
                                lt1.staffId())))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F13.1.1-07a: Ca đã xóa mềm không tính trùng giờ khi xếp ca mới")
    void deletedShiftDoesNotBlockOverlap() throws Exception {
        Long deletedShiftId = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T23:00:00Z"),
                OffsetDateTime.parse("2026-12-06T07:00:00Z"),
                ql1.userId());
        jdbc.update("UPDATE shifts SET deleted_at = NOW() WHERE id = ?", deletedShiftId);

        mvc.perform(post("/api/v1/hr/shifts")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"06:00\", \"endTime\": \"14:00\"}",
                                lt1.staffId())))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F13.1.1-10a: Lọc tuần ẩn ca đã bỏ, ẩn chi nhánh khác và sắp xếp tăng dần")
    void listBranchShiftsFiltersAndSorts() throws Exception {
        Long s2 = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T07:00:00Z"),
                OffsetDateTime.parse("2026-12-06T11:00:00Z"),
                ql1.userId());
        Long s1 = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T23:00:00Z"),
                OffsetDateTime.parse("2026-12-06T07:00:00Z"),
                ql1.userId());
        Long deleted = fx.shift(
                ql1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());
        jdbc.update("UPDATE shifts SET deleted_at = NOW() WHERE id = ?", deleted);
        fx.shift(
                lt2.staffId(),
                fx.cn02,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());

        mvc.perform(get("/api/v1/hr/shifts")
                        .param("from", "2026-12-06")
                        .param("to", "2026-12-07")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts.length()").value(2))
                .andExpect(jsonPath("$.shifts[0].id").value(s1))
                .andExpect(jsonPath("$.shifts[1].id").value(s2));
    }

    @Test
    @DisplayName("TC-F13.1.1-10c: Các ca cùng giờ xếp theo họ tên tiếng Việt, không theo thứ tự xếp ca")
    void sameTimeShiftsAreSortedByVietnameseName() throws Exception {
        var duong = fx.staff("duong@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT03", "Ánh Dương", "0905555551", 6_000_000, null, "ACTIVE");
        var an = fx.staff("an@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT04", "Đỗ An", "0905555552", 6_000_000, null, "ACTIVE");
        for (StaffAccount person : List.of(lt1, an, duong)) {
            fx.shift(
                    person.staffId(),
                    fx.cn01,
                    OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                    OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                    ql1.userId());
        }

        mvc.perform(get("/api/v1/hr/shifts")
                        .param("from", "2026-12-06")
                        .param("to", "2026-12-06")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts.length()").value(3))
                .andExpect(jsonPath("$.shifts[0].staffName").value("Ánh Dương"))
                .andExpect(jsonPath("$.shifts[1].staffName").value("Đỗ An"))
                .andExpect(jsonPath("$.shifts[2].staffName").value("Lễ tân 1"));
    }

    @ParameterizedTest
    @CsvSource({
        "/api/v1/hr/shifts,from", "/api/v1/hr/shifts,to",
        "/api/v1/hr/my-shifts,from", "/api/v1/hr/my-shifts,to",
        "/api/v1/me/shifts,from", "/api/v1/me/shifts,to"
    })
    @DisplayName("TC-F13.3.1-04c: Chỉ gửi một trong hai ngày from, to thì trả 400")
    void rejectsMissingDate(String url, String onlyParam) throws Exception {
        mvc.perform(get(url)
                        .param(onlyParam, "2026-12-06")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F13.1.2-01a: Sửa giờ ca tương lai cập nhật trực tiếp không thêm dòng")
    void updateShiftModifiesInPlace() throws Exception {
        Long id = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());

        mvc.perform(put("/api/v1/hr/shifts/{id}", id)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"09:00\", \"endTime\": \"13:00\"}",
                                lt1.staffId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startTime").value("09:00"))
                .andExpect(jsonPath("$.endTime").value("13:00"));

        assertThat(fx.count("shifts")).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F13.1.2-02a: Đổi ca sang nhân viên bị trùng giờ trả 422 và giữ nguyên ca cũ")
    void updateReassignOverlapPreservesOriginalShift() throws Exception {
        Long targetShift = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());
        fx.shift(
                ql1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T02:00:00Z"),
                OffsetDateTime.parse("2026-12-06T06:00:00Z"),
                ql1.userId());

        mvc.perform(put("/api/v1/hr/shifts/{id}", targetShift)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                ql1.staffId())))
                .andExpect(status().isUnprocessableEntity());

        Long currentOwner = jdbc.queryForObject(
                "SELECT staff_id FROM shifts WHERE id = ?", Long.class, targetShift);
        assertThat(currentOwner).isEqualTo(lt1.staffId());
    }

    @Test
    @DisplayName("TC-F13.1.2-03a: Bỏ ca ghi deleted_at, giữ dòng và ghi audit_logs DELETE shifts")
    void deleteShiftSoftDeletesAndLogsAudit() throws Exception {
        Long id = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());

        mvc.perform(delete("/api/v1/hr/shifts/{id}", id)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.deletedAt").isNotEmpty());

        assertThat(fx.count("shifts")).isEqualTo(1);
        Map<String, Object> audit = jdbc.queryForMap(
                "SELECT action, entity, entity_id, old_value::text FROM audit_logs WHERE entity = 'shifts'");
        assertThat(audit.get("action")).isEqualTo("DELETE");
        assertThat(((Number) audit.get("entity_id")).longValue()).isEqualTo(id);
        assertThat((String) audit.get("old_value")).contains("staffId", "startAt", "endAt");
    }

    @Test
    @DisplayName("TC-F13.1.2-04a: Sửa hoặc bỏ ca đã bắt đầu trả 422")
    void cannotUpdateOrDeleteStartedShift() throws Exception {
        Long id = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T00:00:00Z"),
                OffsetDateTime.parse("2026-12-05T06:00:00Z"),
                ql1.userId());

        mvc.perform(put("/api/v1/hr/shifts/{id}", id)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"staffId\": %d, \"date\": \"2026-12-06\", \"startTime\": \"08:00\", \"endTime\": \"12:00\"}",
                                lt1.staffId())))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(delete("/api/v1/hr/shifts/{id}", id)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.1.2-05a: Sửa hoặc bỏ ca đã xóa mềm trả 404")
    void deletedShiftReturns404() throws Exception {
        Long id = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());
        jdbc.update("UPDATE shifts SET deleted_at = NOW() WHERE id = ?", id);

        mvc.perform(delete("/api/v1/hr/shifts/{id}", id)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F13.1.2-06a: Quản lý sửa hoặc bỏ ca chi nhánh khác trả 403")
    void crossBranchUpdateOrDeleteReturns403() throws Exception {
        Long idCn02 = fx.shift(
                lt2.staffId(),
                fx.cn02,
                OffsetDateTime.parse("2026-12-06T01:00:00Z"),
                OffsetDateTime.parse("2026-12-06T05:00:00Z"),
                ql1.userId());

        mvc.perform(delete("/api/v1/hr/shifts/{id}", idCn02)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isForbidden());
    }
}
