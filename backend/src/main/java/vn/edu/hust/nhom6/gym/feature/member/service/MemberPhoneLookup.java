package vn.edu.hust.nhom6.gym.feature.member.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;

/**
 * Tra cứu mã hội viên theo số điện thoại trong giao dịch độc lập ({@code REQUIRES_NEW}).
 * Dùng khi {@code saveAndFlush} vừa vi phạm ràng buộc {@code uq_members_phone} khiến phiên Hibernate cũ không thể truy vấn tiếp.
 */
@Service
@RequiredArgsConstructor
public class MemberPhoneLookup {
    private final MemberRepository members;

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<String> findMemberCodeByPhone(String phone) {
        return members.findByPhone(phone).map(Member::getMemberCode);
    }
}
