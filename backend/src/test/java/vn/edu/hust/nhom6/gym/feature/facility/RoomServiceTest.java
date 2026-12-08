package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.facility.dto.RoomDto;
import vn.edu.hust.nhom6.gym.feature.facility.repository.RoomQueryRepository;
import vn.edu.hust.nhom6.gym.feature.facility.service.FacilityScope;
import vn.edu.hust.nhom6.gym.feature.facility.service.RoomService;

/** Kiểm thử đơn vị cho {@link RoomService} (F11 T007, BR-F11-13). */
class RoomServiceTest {

    FacilityScope scope;
    RoomQueryRepository rooms;
    RoomService service;

    @BeforeEach
    void setUp() {
        scope = mock(FacilityScope.class);
        rooms = mock(RoomQueryRepository.class);
        service = new RoomService(scope, rooms);
    }

    @Test
    @DisplayName("BR-F11-13: RoomService ủy quyền xác định chi nhánh cho FacilityScope và truyền cờ includeInactive cho RoomQueryRepository")
    void delegatesScopeAndQuery() {
        CurrentUser receptionist = new CurrentUser(11L, UserRole.RECEPTIONIST);
        List<RoomDto> expected = List.of(new RoomDto(2L, 1L, "Khu Gym", "GYM_FLOOR", 100, "ACTIVE"));
        when(scope.resolveBranch(receptionist, 2L)).thenReturn(1L);
        when(rooms.findAll(1L, false)).thenReturn(expected);

        assertThat(service.list(receptionist, 2L, false)).isEqualTo(expected);
        verify(scope).resolveBranch(receptionist, 2L);
        verify(rooms).findAll(1L, false);
    }
}
