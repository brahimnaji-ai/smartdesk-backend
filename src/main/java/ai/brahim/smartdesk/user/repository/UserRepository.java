package ai.brahim.smartdesk.user.repository;

import ai.brahim.smartdesk.user.domain.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    boolean existsByUserIdAndRoleAndActive(Long userId, String role, String active);
    List<UserEntity> findAllByRoleAndActiveOrderByUserIdAsc(String role, String active);
}

