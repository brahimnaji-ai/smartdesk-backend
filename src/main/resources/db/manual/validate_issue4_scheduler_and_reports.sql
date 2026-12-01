WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

-- Run only as SMARTDESK_OWNER on a disposable FREEPDB1 dataset.
-- RUN_DAILY commits its entire session transaction by design.
DECLARE
    v_category NUMBER;
    v_employee NUMBER;
    v_admin NUMBER;
    v_technician NUMBER;
    v_ticket NUMBER;
    v_work_ticket NUMBER;
    v_status VARCHAR2(20);
    v_resolved_at TIMESTAMP WITH TIME ZONE;
    v_notifications NUMBER;
    v_event_ids NUMBER;
    v_history NUMBER;
    v_workload NUMBER;
BEGIN
    SELECT category_id INTO v_category FROM categories WHERE code = 'NETWORK';
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue4.employee@example.invalid', RPAD('x',60,'x'), 'EMPLOYEE') RETURNING user_id INTO v_employee;
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue4.admin@example.invalid', RPAD('x',60,'x'), 'ADMIN') RETURNING user_id INTO v_admin;
    INSERT INTO users (email, password_hash, role, specialization_category_id) VALUES
        ('issue4.technician@example.invalid', RPAD('x',60,'x'), 'TECHNICIAN', v_category) RETURNING user_id INTO v_technician;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee, 'Issue #4 overdue close', TO_CLOB('Scheduler fixture')) RETURNING ticket_id INTO v_ticket;
    pkg_ticket_management.assign_ticket(v_ticket, v_admin, v_technician, v_category, 'MEDIUM');
    pkg_ticket_management.start_ticket(v_ticket, v_technician);
    pkg_ticket_management.resolve_ticket(v_ticket, v_technician, TO_CLOB('Resolved fixture'));
    UPDATE tickets SET resolved_at = SYSTIMESTAMP - INTERVAL '8' DAY WHERE ticket_id = v_ticket;

    pkg_scheduler_maintenance.run_daily;
    SELECT status INTO v_status FROM tickets WHERE ticket_id = v_ticket;
    IF v_status <> 'CLOSED' THEN RAISE_APPLICATION_ERROR(-20940, 'Overdue resolved ticket did not close'); END IF;
    SELECT COUNT(*), COUNT(DISTINCT event_id) INTO v_notifications, v_event_ids
      FROM notifications WHERE ticket_id = v_ticket AND event_type = 'TICKET_AUTO_CLOSED';
    IF v_notifications <> 2 OR v_event_ids <> 1 THEN
        RAISE_APPLICATION_ERROR(-20941, 'Expected owner/technician notifications sharing one event UUID');
    END IF;
    SELECT COUNT(*) INTO v_history FROM ticket_history
     WHERE ticket_id = v_ticket AND event_type = 'AUTO_CLOSED' AND origin = 'SYSTEM'
       AND audit_context_id = (SELECT MIN(event_id) FROM notifications WHERE ticket_id = v_ticket AND event_type = 'TICKET_AUTO_CLOSED');
    IF v_history <> 1 THEN RAISE_APPLICATION_ERROR(-20942, 'Automatic closure history/context mismatch'); END IF;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee, 'Issue #4 rejected resolution', TO_CLOB('Deadline reset fixture')) RETURNING ticket_id INTO v_ticket;
    pkg_ticket_management.assign_ticket(v_ticket, v_admin, v_technician, v_category, 'LOW');
    pkg_ticket_management.start_ticket(v_ticket, v_technician);
    pkg_ticket_management.resolve_ticket(v_ticket, v_technician, TO_CLOB('First resolution'));
    UPDATE tickets SET resolved_at = SYSTIMESTAMP - INTERVAL '8' DAY WHERE ticket_id = v_ticket;
    pkg_ticket_management.reject_resolution(v_ticket, v_employee, 'Needs more work');
    pkg_ticket_management.start_ticket(v_ticket, v_technician);
    pkg_ticket_management.resolve_ticket(v_ticket, v_technician, TO_CLOB('Re-resolved'));
    SELECT resolved_at INTO v_resolved_at FROM tickets WHERE ticket_id = v_ticket;
    IF v_resolved_at <= SYSTIMESTAMP - INTERVAL '7' DAY THEN
        RAISE_APPLICATION_ERROR(-20943, 'Re-resolution did not restart the deadline');
    END IF;
    pkg_scheduler_maintenance.run_daily;
    SELECT status INTO v_status FROM tickets WHERE ticket_id = v_ticket;
    IF v_status <> 'RESOLVED' THEN RAISE_APPLICATION_ERROR(-20944, 'Fresh resolution closed prematurely'); END IF;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee, 'Issue #4 active workload', TO_CLOB('Workload fixture')) RETURNING ticket_id INTO v_work_ticket;
    pkg_ticket_management.assign_ticket(v_work_ticket, v_admin, v_technician, v_category, 'LOW');
    SELECT active_ticket_count INTO v_workload FROM vw_technician_workload WHERE technician_user_id = v_technician;
    IF v_workload <> 1 THEN RAISE_APPLICATION_ERROR(-20945, 'Dynamic workload did not exclude/retain states as expected'); END IF;
    DBMS_OUTPUT.PUT_LINE('PASS: overdue closure, paired idempotent notifications, correlated system history, renewed deadline, dynamic workload and report views. Fixtures persist; use disposable database.');
END;
/

SELECT * FROM vw_ticket_volume_by_status ORDER BY status;
SELECT * FROM vw_ticket_volume_by_category ORDER BY category_code;
SELECT * FROM vw_ticket_volume_by_priority ORDER BY priority;
SELECT * FROM vw_technician_workload ORDER BY technician_user_id;
SELECT * FROM vw_average_resolution_duration;
SELECT * FROM vw_tickets_handled_per_technician ORDER BY technician_user_id;

