package ai.brahim.smartdesk.security.persistence;

import ai.brahim.smartdesk.security.domain.UserCredentials;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcUserCredentialsRepository implements UserCredentialsRepository {
    private static final String FIND_BY_EMAIL = """
            SELECT user_id, email, password_hash, role, is_active, must_change_password
              FROM SMARTDESK_OWNER.USERS
             WHERE email = ?
            """;
    private static final String UPDATE_PASSWORD = """
            UPDATE SMARTDESK_OWNER.USERS
               SET password_hash = ?, must_change_password = 'N'
             WHERE user_id = ? AND is_active = 'Y'
            """;

    private static final String RESET_PASSWORD = """
            UPDATE SMARTDESK_OWNER.USERS
               SET password_hash = ?, must_change_password = 'Y'
             WHERE user_id = ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcUserCredentialsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<UserCredentials> findByNormalizedEmail(String email) {
        List<UserCredentials> rows = jdbcTemplate.query(FIND_BY_EMAIL, (resultSet, rowNumber) ->
                new UserCredentials(
                        resultSet.getLong("user_id"),
                        resultSet.getString("email"),
                        resultSet.getString("password_hash"),
                        resultSet.getString("role"),
                        "Y".equals(resultSet.getString("is_active")),
                        "Y".equals(resultSet.getString("must_change_password"))), email);
        return rows.stream().findFirst();
    }

    @Override
    public boolean updatePassword(Long userId, String passwordHash) {
        return jdbcTemplate.update(UPDATE_PASSWORD, passwordHash, userId) == 1;
    }

    @Override
    public boolean resetPassword(Long userId, String passwordHash) {
        return jdbcTemplate.update(RESET_PASSWORD, passwordHash, userId) == 1;
    }
}
