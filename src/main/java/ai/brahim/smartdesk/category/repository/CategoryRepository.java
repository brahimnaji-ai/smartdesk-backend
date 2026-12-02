package ai.brahim.smartdesk.category.repository;

import ai.brahim.smartdesk.category.domain.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {
    Optional<CategoryEntity> findByCode(String code);
    List<CategoryEntity> findByActiveOrderByCodeAsc(String active);
}

