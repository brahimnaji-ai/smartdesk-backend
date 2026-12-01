package ai.brahim.smartdesk.user.repository;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.Types;

@Repository
public class JdbcUserManagementRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcUserManagementRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long createUser(Long actorId, String email, String passwordHash, String role, Long categoryId) {
        return jdbcTemplate.execute((ConnectionCallback<Long>) connection -> {
            try (CallableStatement statement = connection.prepareCall(
                    "{call SMARTDESK_OWNER.PKG_USER_MANAGEMENT.CREATE_USER(?, ?, ?, ?, ?, ?)}")) {
                statement.setLong(1, actorId);
                statement.setString(2, email);
                statement.setString(3, passwordHash);
                statement.setString(4, role);
                if (categoryId == null) statement.setNull(5, Types.NUMERIC);
                else statement.setLong(5, categoryId);
                statement.registerOutParameter(6, Types.NUMERIC);
                statement.execute();
                return statement.getLong(6);
            }
        });
    }

    public void deactivateUser(Long actorId, Long userId) {
        execute("{call SMARTDESK_OWNER.PKG_USER_MANAGEMENT.DEACTIVATE_USER(?, ?)}", actorId, userId);
    }

    public void changeSpecialization(Long actorId, Long technicianId, Long categoryId) {
        execute("{call SMARTDESK_OWNER.PKG_USER_MANAGEMENT.CHANGE_SPECIALIZATION(?, ?, ?)}",
                actorId, technicianId, categoryId);
    }

    public void activateUser(Long actorId, Long userId) {
        execute("{call SMARTDESK_OWNER.PKG_ACCOUNT_ADMIN_MANAGEMENT.ACTIVATE_USER(?, ?)}", actorId, userId);
    }

    public void updateEmail(Long actorId, Long userId, String email) {
        execute("{call SMARTDESK_OWNER.PKG_ACCOUNT_ADMIN_MANAGEMENT.UPDATE_USER_EMAIL(?, ?, ?)}",
                actorId, userId, email);
    }

    private void execute(String call, Object... parameters) {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (CallableStatement statement = connection.prepareCall(call)) {
                for (int index = 0; index < parameters.length; index++) {
                    Object parameter = parameters[index];
                    if (parameter instanceof Long number) statement.setLong(index + 1, number);
                    else statement.setString(index + 1, (String) parameter);
                }
                statement.execute();
                return null;
            }
        });
    }
}

