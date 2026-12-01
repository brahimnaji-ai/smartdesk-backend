package ai.brahim.smartdesk.category.repository;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;

@Repository
public class JdbcCategoryManagementRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcCategoryManagementRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void deactivateCategory(Long actorId, Long categoryId) {
        execute("{call SMARTDESK_OWNER.PKG_CATEGORY_MANAGEMENT.DEACTIVATE_CATEGORY(?, ?)}", actorId, categoryId);
    }

    public void activateCategory(Long actorId, Long categoryId) {
        execute("{call SMARTDESK_OWNER.PKG_CATEGORY_ADMIN_MANAGEMENT.ACTIVATE_CATEGORY(?, ?)}", actorId, categoryId);
    }

    private void execute(String call, Long actorId, Long categoryId) {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (CallableStatement statement = connection.prepareCall(call)) {
                statement.setLong(1, actorId);
                statement.setLong(2, categoryId);
                statement.execute();
                return null;
            }
        });
    }
}

