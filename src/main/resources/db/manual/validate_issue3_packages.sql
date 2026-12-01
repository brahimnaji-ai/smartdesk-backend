WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

-- Run as SMARTDESK_OWNER against FREEPDB1 after Flyway V3. All fixtures are rolled back.
SAVEPOINT issue3_validation;

DECLARE
    v_category_id NUMBER;
    v_admin_id NUMBER;
    v_employee_id NUMBER;
    v_tech_id NUMBER;
    v_created_tech_id NUMBER;
    v_ticket_id NUMBER;
    v_system_ticket_id NUMBER;
    v_history_count NUMBER;
    v_user_count NUMBER;
    v_status VARCHAR2(20);
    v_origin VARCHAR2(8);
    v_resolved_at TIMESTAMP WITH TIME ZONE;
    v_active CHAR(1);
BEGIN
    SELECT category_id INTO v_category_id FROM categories WHERE code = 'NETWORK' FOR UPDATE;
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue3.admin@example.invalid', RPAD('x', 60, 'x'), 'ADMIN') RETURNING user_id INTO v_admin_id;
    INSERT INTO users (email, password_hash, role) VALUES
        ('issue3.employee@example.invalid', RPAD('x', 60, 'x'), 'EMPLOYEE') RETURNING user_id INTO v_employee_id;
    INSERT INTO users (email, password_hash, role, specialization_category_id) VALUES
        ('issue3.technician@example.invalid', RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id) RETURNING user_id INTO v_tech_id;

    pkg_user_management.create_user(v_admin_id, ' ISSUE3.CREATED@example.invalid ',
        RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id, v_created_tech_id);
    SELECT COUNT(*) INTO v_user_count FROM users WHERE user_id = v_created_tech_id AND email = 'issue3.created@example.invalid';
    IF v_user_count <> 1 THEN
        RAISE_APPLICATION_ERROR(-20990, 'User package did not normalize/create account');
    END IF;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee_id, 'Issue #3 validation', TO_CLOB('package validation'))
    RETURNING ticket_id INTO v_ticket_id;
    pkg_ticket_management.assign_ticket(v_ticket_id, v_admin_id, v_tech_id, v_category_id, 'MEDIUM');

    SELECT COUNT(*) INTO v_history_count FROM ticket_history
     WHERE ticket_id = v_ticket_id AND event_type IN ('CREATED', 'ASSIGNED');
    IF v_history_count <> 2 THEN RAISE_APPLICATION_ERROR(-20991, 'Creation/assignment history is incomplete'); END IF;

    BEGIN
        pkg_ticket_management.start_ticket(v_ticket_id, v_admin_id);
        RAISE_APPLICATION_ERROR(-20992, 'Invalid actor started ticket');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20001 AND SQLCODE <> -20002 THEN RAISE; END IF;
    END;
    SELECT status INTO v_status FROM tickets WHERE ticket_id = v_ticket_id;
    IF v_status <> 'ASSIGNED' THEN RAISE_APPLICATION_ERROR(-20993, 'Failed operation left a partial status update'); END IF;

    BEGIN
        pkg_user_management.change_specialization(v_admin_id, v_tech_id, v_category_id);
        RAISE_APPLICATION_ERROR(-20989, 'Technician specialization changed with active work');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20009 THEN RAISE; END IF;
    END;
    BEGIN
        pkg_user_management.deactivate_user(v_admin_id, v_tech_id);
        RAISE_APPLICATION_ERROR(-20988, 'Technician deactivated with active work');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20009 THEN RAISE; END IF;
    END;

    BEGIN
        pkg_ticket_management.reassign_ticket(v_ticket_id, v_admin_id, v_created_tech_id, NULL);
        RAISE_APPLICATION_ERROR(-20994, 'Reassignment without reason succeeded');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20004 THEN RAISE; END IF;
    END;
    pkg_ticket_management.reassign_ticket(v_ticket_id, v_admin_id, v_created_tech_id, 'Workload balancing');
    pkg_ticket_management.start_ticket(v_ticket_id, v_created_tech_id);
    pkg_ticket_management.resolve_ticket(v_ticket_id, v_created_tech_id, TO_CLOB('First solution'));
    pkg_ticket_management.reject_resolution(v_ticket_id, v_employee_id, 'Still failing');
    SELECT status, resolved_at INTO v_status, v_resolved_at FROM tickets WHERE ticket_id = v_ticket_id;
    IF v_status <> 'IN_PROGRESS' OR v_resolved_at IS NOT NULL THEN
        RAISE_APPLICATION_ERROR(-20995, 'Rejection did not clear resolved_at atomically');
    END IF;
    pkg_ticket_management.start_ticket(v_ticket_id, v_created_tech_id);
    pkg_ticket_management.resolve_ticket(v_ticket_id, v_created_tech_id, TO_CLOB('Corrected solution'));
    SELECT resolved_at INTO v_resolved_at FROM tickets WHERE ticket_id = v_ticket_id;
    IF v_resolved_at IS NULL THEN RAISE_APPLICATION_ERROR(-20996, 'Resolution timestamp was not reset'); END IF;
    pkg_ticket_management.close_ticket(v_ticket_id, v_employee_id);
    SELECT status INTO v_status FROM tickets WHERE ticket_id = v_ticket_id;
    IF v_status <> 'CLOSED' THEN RAISE_APPLICATION_ERROR(-20997, 'Employee acceptance did not close ticket'); END IF;

    SELECT COUNT(*) INTO v_history_count FROM ticket_history
     WHERE ticket_id = v_ticket_id AND event_type IN ('CREATED', 'ASSIGNED', 'STARTED', 'RESOLVED', 'REJECTED', 'RESOLUTION_ACCEPTED');
    IF v_history_count <> 9 THEN RAISE_APPLICATION_ERROR(-20998, 'Expected nine lifecycle history rows'); END IF;

    BEGIN
        pkg_category_management.deactivate_category(v_admin_id, v_category_id);
        RAISE_APPLICATION_ERROR(-20999, 'Category with active technicians was deactivated');
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE <> -20009 THEN RAISE; END IF;
    END;
    SELECT is_active INTO v_active FROM categories WHERE category_id = v_category_id;
    IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20890, 'Rejected category operation was not atomic'); END IF;

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee_id, 'Issue #3 system audit validation', TO_CLOB('system audit validation'))
    RETURNING ticket_id INTO v_system_ticket_id;
    pkg_ticket_management.assign_ticket(v_system_ticket_id, v_admin_id, v_tech_id, v_category_id, 'LOW');
    pkg_ticket_management.start_ticket(v_system_ticket_id, v_tech_id);
    pkg_ticket_management.resolve_ticket(v_system_ticket_id, v_tech_id, TO_CLOB('System close fixture'));
    pkg_audit_context.set_event(NULL, 'SYSTEM', 'AUTO_CLOSED', NULL, NULL);
    UPDATE tickets SET status = 'CLOSED', closed_at = SYSTIMESTAMP WHERE ticket_id = v_system_ticket_id;
    pkg_audit_context.clear_event;
    SELECT origin INTO v_origin FROM ticket_history
     WHERE ticket_id = v_system_ticket_id AND event_type = 'AUTO_CLOSED';
    IF v_origin <> 'SYSTEM' THEN RAISE_APPLICATION_ERROR(-20891, 'Automatic history origin was not SYSTEM'); END IF;

    DBMS_OUTPUT.PUT_LINE('PASS: user creation/normalization, assignment/reassignment, start, resolution/rejection/re-resolution, user/category dependency checks, closure, user/system history and rollback.');
END;
/

ROLLBACK TO issue3_validation;
ROLLBACK;

