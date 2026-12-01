-- Issue #3: protected transactional operations and same-transaction ticket history.
-- Never COMMIT here: Java owns the shared datasource transaction.

CREATE OR REPLACE PACKAGE pkg_audit_context AUTHID DEFINER AS
    PROCEDURE set_event(
        p_actor_user_id IN NUMBER,
        p_origin IN VARCHAR2,
        p_event_type IN VARCHAR2,
        p_reason IN VARCHAR2,
        p_audit_context_id IN VARCHAR2
    );
    PROCEDURE clear_event;
END pkg_audit_context;
/

CREATE OR REPLACE PACKAGE BODY pkg_audit_context AS
    PROCEDURE clear_event IS
    BEGIN
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'ACTOR_USER_ID', NULL);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'ORIGIN', NULL);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'EVENT_TYPE', NULL);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'REASON', NULL);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'AUDIT_CONTEXT_ID', NULL);
    END clear_event;

    PROCEDURE set_event(
        p_actor_user_id IN NUMBER,
        p_origin IN VARCHAR2,
        p_event_type IN VARCHAR2,
        p_reason IN VARCHAR2,
        p_audit_context_id IN VARCHAR2
    ) IS
        v_context_id VARCHAR2(36 CHAR);
        v_guid RAW(16);
    BEGIN
        clear_event;
        IF p_origin NOT IN ('USER', 'SYSTEM') OR
           (p_origin = 'USER' AND p_actor_user_id IS NULL) OR
           (p_origin = 'SYSTEM' AND p_actor_user_id IS NOT NULL) THEN
            RAISE_APPLICATION_ERROR(-20021, 'INVALID_AUDIT_ORIGIN');
        END IF;
        v_guid := SYS_GUID();
        v_context_id := NVL(p_audit_context_id, LOWER(SUBSTR(RAWTOHEX(v_guid), 1, 8) || '-' ||
            SUBSTR(RAWTOHEX(v_guid), 9, 4) || '-' || SUBSTR(RAWTOHEX(v_guid), 13, 4) || '-' ||
            SUBSTR(RAWTOHEX(v_guid), 17, 4) || '-' || SUBSTR(RAWTOHEX(v_guid), 21, 12)));
        IF p_audit_context_id IS NOT NULL AND
           NOT REGEXP_LIKE(p_audit_context_id,
             '^[[:xdigit:]]{8}-[[:xdigit:]]{4}-[[:xdigit:]]{4}-[[:xdigit:]]{4}-[[:xdigit:]]{12}$') THEN
            RAISE_APPLICATION_ERROR(-20014, 'INVALID_AUDIT_CONTEXT_ID');
        END IF;
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'ACTOR_USER_ID', TO_CHAR(p_actor_user_id));
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'ORIGIN', p_origin);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'EVENT_TYPE', p_event_type);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'REASON', p_reason);
        DBMS_SESSION.SET_CONTEXT('SMARTDESK_AUDIT_CTX', 'AUDIT_CONTEXT_ID', LOWER(v_context_id));
    END set_event;
END pkg_audit_context;
/

CREATE CONTEXT smartdesk_audit_ctx USING pkg_audit_context;

CREATE OR REPLACE PACKAGE pkg_ticket_management AUTHID DEFINER AS
    PROCEDURE assign_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_technician_user_id IN NUMBER, p_category_id IN NUMBER, p_priority IN VARCHAR2,
        p_audit_context_id IN VARCHAR2 DEFAULT NULL);
    PROCEDURE reassign_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_technician_user_id IN NUMBER, p_reason IN VARCHAR2,
        p_audit_context_id IN VARCHAR2 DEFAULT NULL);
    PROCEDURE start_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_audit_context_id IN VARCHAR2 DEFAULT NULL);
    PROCEDURE resolve_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_solution IN CLOB, p_audit_context_id IN VARCHAR2 DEFAULT NULL);
    PROCEDURE reject_resolution(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_reason IN VARCHAR2, p_audit_context_id IN VARCHAR2 DEFAULT NULL);
    PROCEDURE close_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_audit_context_id IN VARCHAR2 DEFAULT NULL);
END pkg_ticket_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_ticket_management AS
    PROCEDURE lock_user_rows(p_user_a IN NUMBER, p_user_b IN NUMBER DEFAULT NULL) IS
        v_id NUMBER;
    BEGIN
        FOR r IN (SELECT user_id FROM users WHERE user_id IN (p_user_a, p_user_b) ORDER BY user_id) LOOP
            SELECT user_id INTO v_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
    END lock_user_rows;

    PROCEDURE assert_admin(p_actor_user_id IN NUMBER) IS
        v_role users.role%TYPE;
        v_active users.is_active%TYPE;
    BEGIN
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor_user_id;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND');
    END assert_admin;

    PROCEDURE assert_technician(p_user_id IN NUMBER, p_category_id IN NUMBER) IS
        v_role users.role%TYPE;
        v_active users.is_active%TYPE;
        v_specialization users.specialization_category_id%TYPE;
    BEGIN
        SELECT role, is_active, specialization_category_id
          INTO v_role, v_active, v_specialization FROM users WHERE user_id = p_user_id;
        IF v_role <> 'TECHNICIAN' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20003, 'TECHNICIAN_NOT_ELIGIBLE');
        END IF;
        IF v_specialization <> p_category_id THEN
            RAISE_APPLICATION_ERROR(-20003, 'TECHNICIAN_SPECIALIZATION_MISMATCH');
        END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND');
    END assert_technician;

    PROCEDURE assert_owner(p_actor_user_id IN NUMBER, p_ticket_id IN NUMBER) IS
        v_owner_id NUMBER;
        v_role users.role%TYPE;
        v_active users.is_active%TYPE;
    BEGIN
        SELECT owner_user_id INTO v_owner_id FROM tickets WHERE ticket_id = p_ticket_id;
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor_user_id;
        IF v_owner_id <> p_actor_user_id OR v_role <> 'EMPLOYEE' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20010, 'TICKET_OR_ACTOR_NOT_FOUND');
    END assert_owner;

    PROCEDURE set_and_apply(p_actor IN NUMBER, p_event IN VARCHAR2, p_reason IN VARCHAR2,
        p_context IN VARCHAR2, p_ticket IN NUMBER, p_status IN VARCHAR2,
        p_technician IN NUMBER DEFAULT NULL, p_solution IN CLOB DEFAULT NULL) IS
    BEGIN
        pkg_audit_context.set_event(p_actor, 'USER', p_event, p_reason, p_context);
        UPDATE tickets
           SET status = p_status,
               assigned_technician_user_id = NVL(p_technician, assigned_technician_user_id),
               solution = NVL(p_solution, solution),
               resolved_at = CASE WHEN p_status = 'RESOLVED' THEN SYSTIMESTAMP
                                  WHEN p_status = 'IN_PROGRESS' AND status = 'RESOLVED' THEN NULL ELSE resolved_at END,
               closed_at = CASE WHEN p_status = 'CLOSED' THEN SYSTIMESTAMP ELSE NULL END
         WHERE ticket_id = p_ticket;
        pkg_audit_context.clear_event;
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        RAISE;
    END set_and_apply;

    PROCEDURE assign_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_technician_user_id IN NUMBER, p_category_id IN NUMBER, p_priority IN VARCHAR2,
        p_audit_context_id IN VARCHAR2) IS
        v_id NUMBER;
        v_active categories.is_active%TYPE;
        v_status tickets.status%TYPE;
    BEGIN
        SELECT category_id INTO v_id FROM categories WHERE category_id = p_category_id FOR UPDATE WAIT 5;
        SELECT is_active INTO v_active FROM categories WHERE category_id = p_category_id;
        IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        lock_user_rows(p_actor_user_id, p_technician_user_id);
        assert_admin(p_actor_user_id);
        assert_technician(p_technician_user_id, p_category_id);
        SELECT status INTO v_status FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        IF v_status <> 'OPEN' THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;
        IF p_priority IS NULL OR p_priority NOT IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') THEN
            RAISE_APPLICATION_ERROR(-20015, 'INVALID_PRIORITY');
        END IF;
        pkg_audit_context.set_event(p_actor_user_id, 'USER', 'ASSIGNED', NULL, p_audit_context_id);
        UPDATE tickets SET status = 'ASSIGNED', assigned_technician_user_id = p_technician_user_id,
            category_id = p_category_id, priority = p_priority WHERE ticket_id = p_ticket_id;
        pkg_audit_context.clear_event;
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END assign_ticket;

    PROCEDURE reassign_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_technician_user_id IN NUMBER, p_reason IN VARCHAR2, p_audit_context_id IN VARCHAR2) IS
        v_category NUMBER;
        v_active categories.is_active%TYPE;
        v_status tickets.status%TYPE;
        v_old_technician NUMBER;
        v_id NUMBER;
    BEGIN
        IF p_reason IS NULL OR LENGTH(TRIM(p_reason)) = 0 THEN RAISE_APPLICATION_ERROR(-20004, 'REASON_REQUIRED'); END IF;
        IF LENGTH(p_reason) > 1000 THEN RAISE_APPLICATION_ERROR(-20016, 'REASON_TOO_LONG'); END IF;
        SELECT category_id INTO v_category FROM tickets WHERE ticket_id = p_ticket_id;
        SELECT category_id INTO v_id FROM categories WHERE category_id = v_category FOR UPDATE WAIT 5;
        SELECT is_active INTO v_active FROM categories WHERE category_id = v_category;
        IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        lock_user_rows(p_actor_user_id, p_technician_user_id);
        assert_admin(p_actor_user_id);
        assert_technician(p_technician_user_id, v_category);
        SELECT status, assigned_technician_user_id INTO v_status, v_old_technician
          FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        IF v_status NOT IN ('ASSIGNED', 'IN_PROGRESS') THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;
        IF v_old_technician = p_technician_user_id THEN RAISE_APPLICATION_ERROR(-20017, 'SAME_TECHNICIAN'); END IF;
        set_and_apply(p_actor_user_id, 'REASSIGNED', p_reason, p_audit_context_id,
            p_ticket_id, v_status, p_technician_user_id);
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END reassign_ticket;

    PROCEDURE start_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER, p_audit_context_id IN VARCHAR2) IS
        v_technician NUMBER;
        v_category NUMBER;
        v_status tickets.status%TYPE;
        v_category_active categories.is_active%TYPE;
        v_locked_id NUMBER;
    BEGIN
        SELECT assigned_technician_user_id, category_id INTO v_technician, v_category FROM tickets WHERE ticket_id = p_ticket_id;
        SELECT category_id INTO v_locked_id FROM categories WHERE category_id = v_category FOR UPDATE WAIT 5;
        SELECT is_active INTO v_category_active FROM categories WHERE category_id = v_category;
        IF v_category_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        lock_user_rows(p_actor_user_id, v_technician);
        SELECT status, assigned_technician_user_id, category_id INTO v_status, v_technician, v_category
          FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        IF v_status <> 'ASSIGNED' OR v_technician <> p_actor_user_id THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION_OR_ACTOR'); END IF;
        assert_technician(p_actor_user_id, v_category);
        set_and_apply(p_actor_user_id, 'STARTED', NULL, p_audit_context_id, p_ticket_id, 'IN_PROGRESS');
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END start_ticket;

    PROCEDURE resolve_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER, p_solution IN CLOB,
        p_audit_context_id IN VARCHAR2) IS
        v_technician NUMBER;
        v_category NUMBER;
        v_status tickets.status%TYPE;
        v_category_active categories.is_active%TYPE;
        v_locked_id NUMBER;
    BEGIN
        IF p_solution IS NULL OR DBMS_LOB.GETLENGTH(p_solution) = 0 THEN RAISE_APPLICATION_ERROR(-20005, 'SOLUTION_REQUIRED'); END IF;
        SELECT assigned_technician_user_id, category_id INTO v_technician, v_category FROM tickets WHERE ticket_id = p_ticket_id;
        SELECT category_id INTO v_locked_id FROM categories WHERE category_id = v_category FOR UPDATE WAIT 5;
        SELECT is_active INTO v_category_active FROM categories WHERE category_id = v_category;
        IF v_category_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        lock_user_rows(p_actor_user_id, v_technician);
        SELECT status, assigned_technician_user_id, category_id INTO v_status, v_technician, v_category
          FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        IF v_status <> 'IN_PROGRESS' OR v_technician <> p_actor_user_id THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION_OR_ACTOR'); END IF;
        assert_technician(p_actor_user_id, v_category);
        set_and_apply(p_actor_user_id, 'RESOLVED', NULL, p_audit_context_id, p_ticket_id,
            'RESOLVED', NULL, p_solution);
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END resolve_ticket;

    PROCEDURE reject_resolution(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_reason IN VARCHAR2, p_audit_context_id IN VARCHAR2) IS
        v_owner NUMBER;
        v_status tickets.status%TYPE;
        v_id NUMBER;
        v_role users.role%TYPE;
        v_active users.is_active%TYPE;
    BEGIN
        IF p_reason IS NULL OR LENGTH(TRIM(p_reason)) = 0 THEN RAISE_APPLICATION_ERROR(-20004, 'REASON_REQUIRED'); END IF;
        IF LENGTH(p_reason) > 1000 THEN RAISE_APPLICATION_ERROR(-20016, 'REASON_TOO_LONG'); END IF;
        SELECT owner_user_id INTO v_owner FROM tickets WHERE ticket_id = p_ticket_id;
        lock_user_rows(p_actor_user_id, NULL);
        SELECT status, owner_user_id INTO v_status, v_owner FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        assert_owner(p_actor_user_id, p_ticket_id);
        IF v_status <> 'RESOLVED' THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;
        set_and_apply(p_actor_user_id, 'REJECTED', p_reason, p_audit_context_id, p_ticket_id, 'IN_PROGRESS');
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END reject_resolution;

    PROCEDURE close_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER, p_audit_context_id IN VARCHAR2) IS
        v_owner NUMBER;
        v_status tickets.status%TYPE;
    BEGIN
        SELECT owner_user_id INTO v_owner FROM tickets WHERE ticket_id = p_ticket_id;
        lock_user_rows(p_actor_user_id, NULL);
        SELECT status, owner_user_id INTO v_status, v_owner FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        assert_owner(p_actor_user_id, p_ticket_id);
        IF v_status <> 'RESOLVED' THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;
        set_and_apply(p_actor_user_id, 'RESOLUTION_ACCEPTED', NULL, p_audit_context_id, p_ticket_id, 'CLOSED');
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND'); END IF;
        RAISE;
    END close_ticket;
END pkg_ticket_management;
/

CREATE OR REPLACE PACKAGE pkg_user_management AUTHID DEFINER AS
    PROCEDURE create_user(p_actor_user_id IN NUMBER, p_email IN VARCHAR2, p_password_hash IN VARCHAR2,
        p_role IN VARCHAR2, p_specialization_category_id IN NUMBER, p_new_user_id OUT NUMBER);
    PROCEDURE deactivate_user(p_actor_user_id IN NUMBER, p_user_id IN NUMBER);
    PROCEDURE change_specialization(p_actor_user_id IN NUMBER, p_technician_user_id IN NUMBER,
        p_category_id IN NUMBER);
END pkg_user_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_user_management AS
    PROCEDURE require_admin(p_actor NUMBER) IS v_role VARCHAR2(16); v_active CHAR(1);
    BEGIN
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED'); END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND'); END;

    PROCEDURE create_user(p_actor_user_id IN NUMBER, p_email IN VARCHAR2, p_password_hash IN VARCHAR2,
        p_role IN VARCHAR2, p_specialization_category_id IN NUMBER, p_new_user_id OUT NUMBER) IS
        v_id NUMBER;
        v_active CHAR(1);
    BEGIN
        IF p_role IS NULL OR p_role NOT IN ('EMPLOYEE', 'TECHNICIAN', 'ADMIN') OR
           (p_role = 'TECHNICIAN' AND p_specialization_category_id IS NULL) OR
           (p_role <> 'TECHNICIAN' AND p_specialization_category_id IS NOT NULL) THEN
            RAISE_APPLICATION_ERROR(-20018, 'INVALID_ROLE_SPECIALIZATION');
        END IF;
        IF p_email IS NULL OR LENGTH(TRIM(p_email)) = 0 OR p_password_hash IS NULL THEN
            RAISE_APPLICATION_ERROR(-20022, 'INVALID_ACCOUNT_INPUT');
        END IF;
        IF p_role = 'TECHNICIAN' THEN
            SELECT category_id INTO v_id FROM categories WHERE category_id = p_specialization_category_id FOR UPDATE WAIT 5;
            SELECT is_active INTO v_active FROM categories WHERE category_id = p_specialization_category_id;
            IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        END IF;
        SELECT user_id INTO v_id FROM users WHERE user_id = p_actor_user_id FOR UPDATE WAIT 5;
        require_admin(p_actor_user_id);
        INSERT INTO users (email, password_hash, role, specialization_category_id)
        VALUES (LOWER(TRIM(p_email)), p_password_hash, p_role, p_specialization_category_id)
        RETURNING user_id INTO p_new_user_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = -1 THEN RAISE_APPLICATION_ERROR(-20019, 'EMAIL_ALREADY_EXISTS'); END IF;
        RAISE;
    END create_user;

    PROCEDURE deactivate_user(p_actor_user_id IN NUMBER, p_user_id IN NUMBER) IS
        v_id NUMBER;
        v_role VARCHAR2(16);
        v_count PLS_INTEGER;
    BEGIN
        FOR r IN (SELECT user_id FROM users WHERE user_id IN (p_actor_user_id, p_user_id) ORDER BY user_id) LOOP
            SELECT user_id INTO v_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
        require_admin(p_actor_user_id);
        SELECT role INTO v_role FROM users WHERE user_id = p_user_id;
        IF v_role = 'TECHNICIAN' THEN
            FOR t IN (SELECT ticket_id FROM tickets WHERE assigned_technician_user_id = p_user_id AND status <> 'CLOSED' ORDER BY ticket_id) LOOP
                SELECT ticket_id INTO v_id FROM tickets WHERE ticket_id = t.ticket_id FOR UPDATE WAIT 5;
            END LOOP;
            SELECT COUNT(*) INTO v_count FROM tickets WHERE assigned_technician_user_id = p_user_id AND status <> 'CLOSED';
            IF v_count > 0 THEN RAISE_APPLICATION_ERROR(-20009, 'ACTIVE_TICKETS_EXIST'); END IF;
        END IF;
        UPDATE users SET is_active = 'N' WHERE user_id = p_user_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND'); END IF;
        RAISE;
    END deactivate_user;

    PROCEDURE change_specialization(p_actor_user_id IN NUMBER, p_technician_user_id IN NUMBER,
        p_category_id IN NUMBER) IS
        v_id NUMBER;
        v_active CHAR(1);
        v_role VARCHAR2(16);
        v_count PLS_INTEGER;
    BEGIN
        SELECT category_id INTO v_id FROM categories WHERE category_id = p_category_id FOR UPDATE WAIT 5;
        SELECT is_active INTO v_active FROM categories WHERE category_id = p_category_id;
        IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        FOR r IN (SELECT user_id FROM users WHERE user_id IN (p_actor_user_id, p_technician_user_id) ORDER BY user_id) LOOP
            SELECT user_id INTO v_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
        require_admin(p_actor_user_id);
        SELECT role INTO v_role FROM users WHERE user_id = p_technician_user_id;
        IF v_role <> 'TECHNICIAN' THEN RAISE_APPLICATION_ERROR(-20018, 'NOT_A_TECHNICIAN'); END IF;
        FOR t IN (SELECT ticket_id FROM tickets WHERE assigned_technician_user_id = p_technician_user_id AND status <> 'CLOSED' ORDER BY ticket_id) LOOP
            SELECT ticket_id INTO v_id FROM tickets WHERE ticket_id = t.ticket_id FOR UPDATE WAIT 5;
        END LOOP;
        SELECT COUNT(*) INTO v_count FROM tickets WHERE assigned_technician_user_id = p_technician_user_id AND status <> 'CLOSED';
        IF v_count > 0 THEN RAISE_APPLICATION_ERROR(-20009, 'ACTIVE_TICKETS_EXIST'); END IF;
        UPDATE users SET specialization_category_id = p_category_id WHERE user_id = p_technician_user_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_OR_CATEGORY_NOT_FOUND'); END IF;
        RAISE;
    END change_specialization;
END pkg_user_management;
/

CREATE OR REPLACE PACKAGE pkg_category_management AUTHID DEFINER AS
    PROCEDURE deactivate_category(p_actor_user_id IN NUMBER, p_category_id IN NUMBER);
END pkg_category_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_category_management AS
    PROCEDURE deactivate_category(p_actor_user_id IN NUMBER, p_category_id IN NUMBER) IS
        v_id NUMBER;
        v_role VARCHAR2(16);
        v_active CHAR(1);
        v_count PLS_INTEGER;
    BEGIN
        SELECT category_id INTO v_id FROM categories WHERE category_id = p_category_id FOR UPDATE WAIT 5;
        FOR r IN (SELECT user_id FROM users WHERE user_id = p_actor_user_id OR
                    (specialization_category_id = p_category_id AND is_active = 'Y') ORDER BY user_id) LOOP
            SELECT user_id INTO v_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
        FOR t IN (SELECT ticket_id FROM tickets WHERE category_id = p_category_id AND status <> 'CLOSED' ORDER BY ticket_id) LOOP
            SELECT ticket_id INTO v_id FROM tickets WHERE ticket_id = t.ticket_id FOR UPDATE WAIT 5;
        END LOOP;
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor_user_id;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED'); END IF;
        SELECT is_active INTO v_active FROM categories WHERE category_id = p_category_id;
        IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20020, 'CATEGORY_ALREADY_INACTIVE'); END IF;
        SELECT COUNT(*) INTO v_count FROM users WHERE specialization_category_id = p_category_id AND is_active = 'Y';
        IF v_count > 0 THEN RAISE_APPLICATION_ERROR(-20009, 'ACTIVE_TECHNICIANS_EXIST'); END IF;
        SELECT COUNT(*) INTO v_count FROM tickets WHERE category_id = p_category_id AND status <> 'CLOSED';
        IF v_count > 0 THEN RAISE_APPLICATION_ERROR(-20009, 'ACTIVE_TICKETS_EXIST'); END IF;
        UPDATE categories SET is_active = 'N' WHERE category_id = p_category_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20012, 'CATEGORY_OR_ACTOR_NOT_FOUND'); END IF;
        RAISE;
    END deactivate_category;
END pkg_category_management;
/

CREATE OR REPLACE TRIGGER trg_ticket_history_audit
AFTER INSERT OR UPDATE OF status, assigned_technician_user_id, category_id, priority ON tickets
FOR EACH ROW
DECLARE
    v_actor_id NUMBER;
    v_origin VARCHAR2(8);
    v_event VARCHAR2(32);
    v_reason VARCHAR2(1000);
    v_context_id VARCHAR2(36);
BEGIN
    v_origin := NVL(SYS_CONTEXT('SMARTDESK_AUDIT_CTX', 'ORIGIN'), 'USER');
    v_actor_id := TO_NUMBER(SYS_CONTEXT('SMARTDESK_AUDIT_CTX', 'ACTOR_USER_ID'));
    v_event := SYS_CONTEXT('SMARTDESK_AUDIT_CTX', 'EVENT_TYPE');
    v_reason := SYS_CONTEXT('SMARTDESK_AUDIT_CTX', 'REASON');
    v_context_id := SYS_CONTEXT('SMARTDESK_AUDIT_CTX', 'AUDIT_CONTEXT_ID');

    IF INSERTING THEN
        INSERT INTO ticket_history (ticket_id, event_type, origin, actor_user_id, new_status,
            new_technician_user_id, occurred_at, audit_context_id)
        VALUES (:NEW.ticket_id, 'CREATED', 'USER', :NEW.owner_user_id, :NEW.status,
            :NEW.assigned_technician_user_id, SYSTIMESTAMP, v_context_id);
    ELSE
        IF :OLD.status <> :NEW.status OR NVL(:OLD.assigned_technician_user_id, -1) <> NVL(:NEW.assigned_technician_user_id, -1)
           OR NVL(:OLD.category_id, -1) <> NVL(:NEW.category_id, -1) OR NVL(:OLD.priority, '-') <> NVL(:NEW.priority, '-') THEN
            IF v_event IS NULL OR
               (v_origin = 'USER' AND v_actor_id IS NULL) OR
               (v_origin = 'SYSTEM' AND v_actor_id IS NOT NULL) OR
               v_origin NOT IN ('USER', 'SYSTEM') THEN
                RAISE_APPLICATION_ERROR(-20021, 'AUDIT_CONTEXT_REQUIRED');
            END IF;
            IF :OLD.status = 'OPEN' AND :NEW.status = 'ASSIGNED' AND v_event = 'ASSIGNED' THEN NULL;
            ELSIF :OLD.status IN ('ASSIGNED', 'IN_PROGRESS') AND :NEW.status = :OLD.status
                  AND :OLD.assigned_technician_user_id <> :NEW.assigned_technician_user_id AND v_event = 'REASSIGNED' THEN NULL;
            ELSIF :OLD.status = 'ASSIGNED' AND :NEW.status = 'IN_PROGRESS' AND v_event = 'STARTED' THEN NULL;
            ELSIF :OLD.status = 'IN_PROGRESS' AND :NEW.status = 'RESOLVED' AND v_event = 'RESOLVED' THEN NULL;
            ELSIF :OLD.status = 'RESOLVED' AND :NEW.status = 'IN_PROGRESS' AND v_event = 'REJECTED' THEN NULL;
            ELSIF :OLD.status = 'RESOLVED' AND :NEW.status = 'CLOSED' AND
                  ((v_origin = 'USER' AND v_event = 'RESOLUTION_ACCEPTED') OR
                   (v_origin = 'SYSTEM' AND v_event = 'AUTO_CLOSED')) THEN NULL;
            ELSIF :OLD.status = :NEW.status AND v_event = 'CLASSIFIED' THEN NULL;
            ELSE RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION');
            END IF;
            INSERT INTO ticket_history (ticket_id, event_type, origin, actor_user_id, previous_status, new_status,
                previous_technician_user_id, new_technician_user_id, reason, occurred_at, audit_context_id)
            VALUES (:NEW.ticket_id, v_event, v_origin, v_actor_id, :OLD.status, :NEW.status,
                :OLD.assigned_technician_user_id, :NEW.assigned_technician_user_id, v_reason, SYSTIMESTAMP, v_context_id);
        END IF;
    END IF;
END;
/

GRANT EXECUTE ON pkg_ticket_management TO smartdesk_runtime_role;
GRANT EXECUTE ON pkg_user_management TO smartdesk_runtime_role;
GRANT EXECUTE ON pkg_category_management TO smartdesk_runtime_role;

