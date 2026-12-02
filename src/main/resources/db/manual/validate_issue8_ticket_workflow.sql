WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

-- Run as SMARTDESK_OWNER on FREEPDB1 after Flyway V6. All fixtures are rolled back.
SAVEPOINT issue8_validation;

DECLARE
    v_category_id NUMBER;
    v_admin_id NUMBER;
    v_employee_id NUMBER;
    v_tech_id NUMBER;
    v_other_tech_id NUMBER;
    v_open_ticket_id NUMBER;
    v_work_ticket_id NUMBER;
    v_comment_id NUMBER;
    v_count NUMBER;
    v_status VARCHAR2(20);
BEGIN
    SELECT category_id INTO v_category_id FROM categories WHERE code = 'NETWORK';
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue8.admin@example.invalid', RPAD('x', 60, 'x'), 'ADMIN') RETURNING user_id INTO v_admin_id;
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue8.employee@example.invalid', RPAD('x', 60, 'x'), 'EMPLOYEE') RETURNING user_id INTO v_employee_id;
    INSERT INTO users (email, password_hash, role, specialization_category_id) VALUES
        ('issue8.tech@example.invalid', RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id) RETURNING user_id INTO v_tech_id;
    INSERT INTO users (email, password_hash, role, specialization_category_id) VALUES
        ('issue8.other-tech@example.invalid', RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id)
        RETURNING user_id INTO v_other_tech_id;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee_id, 'Issue 8 classification', TO_CLOB('Manual workflow validation'))
    RETURNING ticket_id INTO v_open_ticket_id;
    pkg_ticket_classification.classify_ticket(v_open_ticket_id, v_admin_id, v_category_id, 'HIGH');
    SELECT COUNT(*) INTO v_count FROM ticket_history
     WHERE ticket_id = v_open_ticket_id AND event_type = 'CLASSIFIED';
    IF v_count <> 1 THEN RAISE_APPLICATION_ERROR(-20880, 'Classification history missing'); END IF;

    pkg_ticket_comment_management.add_comment(v_open_ticket_id, v_employee_id,
        TO_CLOB('Employee comment'), v_comment_id);
    SELECT COUNT(*) INTO v_count FROM comments
     WHERE comment_id = v_comment_id AND ticket_id = v_open_ticket_id AND author_user_id = v_employee_id;
    IF v_count <> 1 THEN RAISE_APPLICATION_ERROR(-20881, 'Comment was not inserted'); END IF;
    BEGIN
        pkg_ticket_comment_management.add_comment(v_open_ticket_id, v_other_tech_id,
            TO_CLOB('Unauthorized comment'), v_comment_id);
        RAISE_APPLICATION_ERROR(-20882, 'Unassigned technician comment succeeded');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20002 THEN RAISE; END IF;
    END;

    pkg_ticket_management.assign_ticket(v_open_ticket_id, v_admin_id, v_tech_id, v_category_id, 'HIGH');
    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee_id, 'Issue 8 closure', TO_CLOB('Closed-ticket comment validation'))
    RETURNING ticket_id INTO v_work_ticket_id;
    pkg_ticket_management.assign_ticket(v_work_ticket_id, v_admin_id, v_tech_id, v_category_id, 'MEDIUM');
    pkg_ticket_management.start_ticket(v_work_ticket_id, v_tech_id);
    pkg_ticket_management.resolve_ticket(v_work_ticket_id, v_tech_id, TO_CLOB('Resolution details'));
    pkg_ticket_management.close_ticket(v_work_ticket_id, v_employee_id);
    BEGIN
        pkg_ticket_comment_management.add_comment(v_work_ticket_id, v_employee_id,
            TO_CLOB('Must be rejected'), v_comment_id);
        RAISE_APPLICATION_ERROR(-20883, 'Closed-ticket comment succeeded');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20001 THEN RAISE; END IF;
    END;
    SELECT status INTO v_status FROM tickets WHERE ticket_id = v_work_ticket_id;
    IF v_status <> 'CLOSED' THEN RAISE_APPLICATION_ERROR(-20884, 'Closed ticket state changed'); END IF;

    DBMS_OUTPUT.PUT_LINE('PASS: classification audit, authorized comment, denied nonparticipant, and closed-ticket comment rejection.');
END;
/

ROLLBACK TO issue8_validation;
ROLLBACK;
