-- Issue #4: Oracle-owned automatic closure, workload, and reports.
-- The Scheduler procedure owns this transaction and commits after processing its batch.

CREATE OR REPLACE PACKAGE pkg_scheduler_maintenance AUTHID DEFINER AS
    PROCEDURE run_daily;
END pkg_scheduler_maintenance;
/

CREATE OR REPLACE PACKAGE BODY pkg_scheduler_maintenance AS
    PROCEDURE run_daily IS
        v_cutoff TIMESTAMP WITH TIME ZONE := SYSTIMESTAMP - INTERVAL '7' DAY;
        v_status tickets.status%TYPE;
        v_resolved_at tickets.resolved_at%TYPE;
        v_owner_user_id tickets.owner_user_id%TYPE;
        v_technician_user_id tickets.assigned_technician_user_id%TYPE;
        v_initial_owner_id tickets.owner_user_id%TYPE;
        v_initial_technician_id tickets.assigned_technician_user_id%TYPE;
        v_locked_user_id users.user_id%TYPE;
        v_event_id notifications.event_id%TYPE;
        v_guid_hex VARCHAR2(32);
        v_now TIMESTAMP WITH TIME ZONE;
    BEGIN
        FOR candidate IN (
            SELECT ticket_id FROM tickets
             WHERE status = 'RESOLVED' AND resolved_at <= v_cutoff
             ORDER BY ticket_id
        ) LOOP
            BEGIN
                -- Follow ADR-001's users-before-tickets order. This avoids a cycle
                -- with account maintenance, which locks a user before dependent tickets.
                SELECT owner_user_id, assigned_technician_user_id
                  INTO v_initial_owner_id, v_initial_technician_id
                  FROM tickets WHERE ticket_id = candidate.ticket_id;
                FOR user_row IN (
                    SELECT user_id FROM users
                     WHERE user_id IN (v_initial_owner_id, v_initial_technician_id)
                     ORDER BY user_id
                ) LOOP
                    SELECT user_id INTO v_locked_user_id FROM users
                     WHERE user_id = user_row.user_id FOR UPDATE WAIT 5;
                END LOOP;

                SELECT status, resolved_at, owner_user_id, assigned_technician_user_id
                  INTO v_status, v_resolved_at, v_owner_user_id, v_technician_user_id
                  FROM tickets WHERE ticket_id = candidate.ticket_id FOR UPDATE WAIT 5;

                -- Revalidate only after acquiring the row lock. A concurrent rejection
                -- or re-resolution is therefore never overwritten by a stale cursor row.
                IF v_status = 'RESOLVED' AND v_resolved_at <= v_cutoff
                   AND v_owner_user_id = v_initial_owner_id
                   AND v_technician_user_id = v_initial_technician_id THEN
                    v_now := SYSTIMESTAMP;
                    v_guid_hex := RAWTOHEX(SYS_GUID());
                    v_event_id := LOWER(SUBSTR(v_guid_hex, 1, 8) || '-' ||
                        SUBSTR(v_guid_hex, 9, 4) || '-' || SUBSTR(v_guid_hex, 13, 4) || '-' ||
                        SUBSTR(v_guid_hex, 17, 4) || '-' || SUBSTR(v_guid_hex, 21, 12));

                    pkg_audit_context.set_event(NULL, 'SYSTEM', 'AUTO_CLOSED', NULL, v_event_id);
                    UPDATE tickets SET status = 'CLOSED', closed_at = v_now
                     WHERE ticket_id = candidate.ticket_id;
                    pkg_audit_context.clear_event;

                    INSERT INTO notifications
                        (ticket_id, recipient_user_id, event_id, event_type, message)
                    VALUES (candidate.ticket_id, v_owner_user_id, v_event_id,
                        'TICKET_AUTO_CLOSED', 'Your ticket was automatically closed after seven days without a response.');
                    INSERT INTO notifications
                        (ticket_id, recipient_user_id, event_id, event_type, message)
                    VALUES (candidate.ticket_id, v_technician_user_id, v_event_id,
                        'TICKET_AUTO_CLOSED', 'The resolved ticket was automatically closed after seven days.');
                END IF;
            EXCEPTION
                WHEN NO_DATA_FOUND THEN
                    NULL; -- Deleted/changed candidate; nothing to close.
                WHEN OTHERS THEN
                    pkg_audit_context.clear_event;
                    IF SQLCODE = -30006 THEN
                        NULL; -- Busy ticket is eligible for the next daily run.
                    ELSE
                        ROLLBACK;
                        RAISE;
                    END IF;
            END;
        END LOOP;
        COMMIT;
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        ROLLBACK;
        RAISE;
    END run_daily;
END pkg_scheduler_maintenance;
/

CREATE OR REPLACE VIEW vw_ticket_volume_by_status AS
SELECT status, COUNT(*) AS ticket_count FROM tickets GROUP BY status;
/

CREATE OR REPLACE VIEW vw_ticket_volume_by_category AS
SELECT NVL(c.code, 'UNCLASSIFIED') AS category_code, COUNT(*) AS ticket_count
  FROM tickets t LEFT JOIN categories c ON c.category_id = t.category_id
 GROUP BY NVL(c.code, 'UNCLASSIFIED');
/

CREATE OR REPLACE VIEW vw_ticket_volume_by_priority AS
SELECT NVL(priority, 'UNSET') AS priority, COUNT(*) AS ticket_count
  FROM tickets GROUP BY NVL(priority, 'UNSET');
/

CREATE OR REPLACE VIEW vw_technician_workload AS
SELECT u.user_id AS technician_user_id, u.email,
       COUNT(t.ticket_id) AS active_ticket_count
  FROM users u
  LEFT JOIN tickets t ON t.assigned_technician_user_id = u.user_id
                     AND t.status IN ('ASSIGNED', 'IN_PROGRESS')
 WHERE u.role = 'TECHNICIAN' AND u.is_active = 'Y'
 GROUP BY u.user_id, u.email;
/

CREATE OR REPLACE VIEW vw_average_resolution_duration AS
SELECT COUNT(*) AS resolved_ticket_count,
       AVG(EXTRACT(DAY FROM (resolved_at - created_at)) * 24
         + EXTRACT(HOUR FROM (resolved_at - created_at))
         + EXTRACT(MINUTE FROM (resolved_at - created_at)) / 60
         + EXTRACT(SECOND FROM (resolved_at - created_at)) / 3600) AS average_resolution_hours
  FROM tickets WHERE status IN ('RESOLVED', 'CLOSED') AND resolved_at IS NOT NULL;
/

CREATE OR REPLACE VIEW vw_tickets_handled_per_technician AS
WITH ticket_technicians AS (
    SELECT ticket_id, previous_technician_user_id AS technician_user_id
      FROM ticket_history WHERE previous_technician_user_id IS NOT NULL
    UNION
    SELECT ticket_id, new_technician_user_id AS technician_user_id
      FROM ticket_history WHERE new_technician_user_id IS NOT NULL
)
SELECT tt.technician_user_id, u.email, COUNT(*) AS tickets_handled
  FROM ticket_technicians tt JOIN users u ON u.user_id = tt.technician_user_id
 GROUP BY tt.technician_user_id, u.email;
/

GRANT SELECT ON vw_ticket_volume_by_status TO smartdesk_runtime_role;
GRANT SELECT ON vw_ticket_volume_by_category TO smartdesk_runtime_role;
GRANT SELECT ON vw_ticket_volume_by_priority TO smartdesk_runtime_role;
GRANT SELECT ON vw_technician_workload TO smartdesk_runtime_role;
GRANT SELECT ON vw_average_resolution_duration TO smartdesk_runtime_role;
GRANT SELECT ON vw_tickets_handled_per_technician TO smartdesk_runtime_role;

BEGIN
    DBMS_SCHEDULER.CREATE_JOB(
        job_name        => 'AUTO_CLOSE_RESOLVED_TICKETS_DAILY',
        job_type        => 'STORED_PROCEDURE',
        job_action      => 'PKG_SCHEDULER_MAINTENANCE.RUN_DAILY',
        start_date      => SYSTIMESTAMP,
        repeat_interval => 'FREQ=DAILY;BYHOUR=2;BYMINUTE=0;BYSECOND=0',
        enabled         => TRUE,
        auto_drop       => FALSE,
        comments        => 'Closes eligible RESOLVED tickets after seven days and records history and notifications.'
    );
END;
/

