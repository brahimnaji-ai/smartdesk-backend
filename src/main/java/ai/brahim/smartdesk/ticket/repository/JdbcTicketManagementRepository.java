package ai.brahim.smartdesk.ticket.repository;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.Types;
import java.io.StringReader;

@Repository
public class JdbcTicketManagementRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcTicketManagementRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void classify(long ticketId, long actorId, long categoryId, String priority, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_CLASSIFICATION.CLASSIFY_TICKET(?, ?, ?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setLong(3, categoryId);
                    statement.setString(4, priority);
                    statement.setString(5, auditContextId);
                });
    }

    public void assign(long ticketId, long actorId, long technicianId, long categoryId,
                       String priority, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.ASSIGN_TICKET(?, ?, ?, ?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setLong(3, technicianId);
                    statement.setLong(4, categoryId);
                    statement.setString(5, priority);
                    statement.setString(6, auditContextId);
                });
    }

    public void reassign(long ticketId, long actorId, long technicianId, String reason, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.REASSIGN_TICKET(?, ?, ?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setLong(3, technicianId);
                    statement.setString(4, reason);
                    statement.setString(5, auditContextId);
                });
    }

    public void start(long ticketId, long actorId, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.START_TICKET(?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setString(3, auditContextId);
                });
    }

    public void resolve(long ticketId, long actorId, String solution, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.RESOLVE_TICKET(?, ?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setCharacterStream(3, new StringReader(solution), solution.length());
                    statement.setString(4, auditContextId);
                });
    }

    public void reject(long ticketId, long actorId, String reason, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.REJECT_RESOLUTION(?, ?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setString(3, reason);
                    statement.setString(4, auditContextId);
                });
    }

    public void accept(long ticketId, long actorId, String auditContextId) {
        execute("{call SMARTDESK_OWNER.PKG_TICKET_MANAGEMENT.CLOSE_TICKET(?, ?, ?)}",
                statement -> {
                    statement.setLong(1, ticketId);
                    statement.setLong(2, actorId);
                    statement.setString(3, auditContextId);
                });
    }

    public long addComment(long ticketId, long actorId, String content) {
        return jdbcTemplate.execute((ConnectionCallback<Long>) connection -> {
            try (CallableStatement statement = connection.prepareCall(
                    "{call SMARTDESK_OWNER.PKG_TICKET_COMMENT_MANAGEMENT.ADD_COMMENT(?, ?, ?, ?)}")) {
                statement.setLong(1, ticketId);
                statement.setLong(2, actorId);
                statement.setCharacterStream(3, new StringReader(content), content.length());
                statement.registerOutParameter(4, Types.NUMERIC);
                statement.execute();
                return statement.getLong(4);
            }
        });
    }

    private void execute(String call, StatementBinder binder) {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (CallableStatement statement = connection.prepareCall(call)) {
                binder.bind(statement);
                statement.execute();
                return null;
            }
        });
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(CallableStatement statement) throws java.sql.SQLException;
    }
}
