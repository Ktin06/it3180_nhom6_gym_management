package vn.edu.hust.nhom6.gym.feature.branch;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử giờ mở/đóng cửa mới của chi nhánh áp dụng ngay cho check-in F4 (F18 T014, AC-F18.2.1-05).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BranchHoursCheckinTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 21, 30));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE checkins, audit_logs RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE', open_time = '06:00', close_time = '22:00' WHERE code = 'CN02'");
    }

    @AfterEach
    void tearDown() {
        jdbc.update("UPDATE branches SET status = 'ACTIVE', open_time = '06:00', close_time = '22:00' WHERE code = 'CN02'");
    }

    @Test
    @DisplayName("TC-F18.2.1-05a: chủ chuỗi sửa giờ đóng cửa CN02 thành 21:00 thì lễ tân CN02 check-in lúc 21:30 bị từ chối 422")
    void updatedCloseTimeAppliesImmediatelyToCheckin() throws Exception {
        Long owner = sale.staff("cc.bh@example.com", UserRole.SUPER_ADMIN, null);
        Long receptionistCn02 = sale.staff("lt.cn02.bh@example.com", UserRole.RECEPTIONIST, sale.cn02);
        Long member = sale.member("HV818205", "0988180205", sale.cn02, "ACTIVE");
        Long pkg = sale.pkg("PKBH1", "TIME", null, 500_000, sale.cn02, "ACTIVE");
        sale.membership(member, pkg, "TIME", sale.cn02, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

        mvc.perform(put("/api/v1/branches/{id}", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Chi nhánh 2","openTime":"06:00","closeTime":"21:00"}"""))
            .andExpect(status().isOk());

        mvc.perform(post("/api/v1/checkins")
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":" + member + "}"))
            .andExpect(status().isUnprocessableContent());
    }
}
