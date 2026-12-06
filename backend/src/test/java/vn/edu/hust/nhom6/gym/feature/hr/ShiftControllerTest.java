package vn.edu.hust.nhom6.gym.feature.hr;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.GlobalExceptionHandler;
import vn.edu.hust.nhom6.gym.config.SecurityConfig;
import vn.edu.hust.nhom6.gym.feature.hr.controller.ShiftController;
import vn.edu.hust.nhom6.gym.feature.hr.service.AttendanceService;
import vn.edu.hust.nhom6.gym.feature.hr.service.ShiftService;

@WebMvcTest(ShiftController.class)
@ContextConfiguration(classes = {ShiftController.class, GlobalExceptionHandler.class, SecurityConfig.class})
class ShiftControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ShiftService shiftService;

    @MockitoBean
    AttendanceService attendanceService;

    @ParameterizedTest
    @ValueSource(strings = {"RECEPTIONIST", "TRAINER", "MEMBER", "SUPER_ADMIN"})
    @DisplayName("TC-F13.1.1-09a: Lễ tân, huấn luyện viên, hội viên, chủ chuỗi gọi POST xếp ca bị 403")
    void rejectsForbiddenRolesOnCreateShift(String role) throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(jwt().jwt(j -> j.subject("10"))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"staffId": 2, "date": "2026-12-06", "startTime": "08:00", "endTime": "12:00"}
                                """))
                .andExpect(status().isForbidden());
        verifyNoInteractions(shiftService);
    }

    @Test
    @DisplayName("Chủ chuỗi gọi PUT, DELETE ca và PUT chấm công bị 403")
    void rejectsSuperAdminOnShiftWriteEndpoints() throws Exception {
        var ownerJwt = jwt().jwt(j -> j.subject("1"))
                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));

        mvc.perform(put("/api/v1/hr/shifts/1")
                        .with(ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"staffId": 2, "date": "2026-12-06", "startTime": "08:00", "endTime": "12:00"}
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/hr/shifts/1").with(ownerJwt))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/hr/shifts/1/attendance")
                        .with(ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(shiftService, attendanceService);
    }

    @Test
    @DisplayName("Thiếu trường bắt buộc hoặc sai định dạng HH:mm khi xếp ca trả 400")
    void rejectsInvalidShiftPayload() throws Exception {
        mvc.perform(post("/api/v1/hr/shifts")
                        .with(jwt().jwt(j -> j.subject("2"))
                                .authorities(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"staffId": 2, "date": "2026-12-06", "startTime": "25:00"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        verifyNoInteractions(shiftService);
    }

    @Test
    @DisplayName("TC-F13.3.1-04b: Khoảng ngày quá 31 ngày hoặc from > to khi xem ca chi nhánh trả 422")
    void propagatesUnprocessableEntityForInvalidRange() throws Exception {
        when(shiftService.list(any(), any(), eq(LocalDate.of(2026, 12, 1)), eq(LocalDate.of(2027, 1, 1)), any()))
                .thenThrow(new BusinessRuleException("Khoảng ngày không hợp lệ (tối đa 31 ngày)."));

        mvc.perform(get("/api/v1/hr/shifts")
                        .param("from", "2026-12-01")
                        .param("to", "2027-01-01")
                        .with(jwt().jwt(j -> j.subject("2"))
                                .authorities(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Khoảng ngày không hợp lệ (tối đa 31 ngày)."));
    }
}
