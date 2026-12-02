-- Ticket classification and locked comment writes for issue #8.
-- Procedures participate in the caller's transaction and never COMMIT.

CREATE OR REPLACE PACKAGE pkg_ticket_classification AUTHID DEFINER AS
    PROCEDURE classify_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_category_id IN NUMBER, p_priority IN VARCHAR2, p_audit_context_id IN VARCHAR2 DEFAULT NULL);
END pkg_ticket_classification;
/

CREATE OR REPLACE PACKAGE BODY pkg_ticket_classification AS
    PROCEDURE classify_ticket(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_category_id IN NUMBER, p_priority IN VARCHAR2, p_audit_context_id IN VARCHAR2) IS
        v_locked_id NUMBER;
        v_active categories.is_active%TYPE;
        v_role users.role%TYPE;
        v_user_active users.is_active%TYPE;
        v_status tickets.status%TYPE;
    BEGIN
        BEGIN
            SELECT category_id INTO v_locked_id FROM categories
             WHERE category_id = p_category_id FOR UPDATE WAIT 5;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20012, 'CATEGORY_NOT_FOUND');
        END;
        SELECT is_active INTO v_active FROM categories WHERE category_id = p_category_id;
        IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;

        BEGIN
            SELECT user_id INTO v_locked_id FROM users WHERE user_id = p_actor_user_id FOR UPDATE WAIT 5;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND');
        END;
        SELECT role, is_active INTO v_role, v_user_active FROM users WHERE user_id = p_actor_user_id;
        IF v_role <> 'ADMIN' OR v_user_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
        IF p_priority IS NULL OR p_priority NOT IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') THEN
            RAISE_APPLICATION_ERROR(-20015, 'INVALID_PRIORITY');
        END IF;

        BEGIN
            SELECT status INTO v_status FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND');
        END;
        IF v_status <> 'OPEN' THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;

        pkg_audit_context.set_event(p_actor_user_id, 'USER', 'CLASSIFIED', NULL, p_audit_context_id);
        UPDATE tickets SET category_id = p_category_id, priority = p_priority WHERE ticket_id = p_ticket_id;
        pkg_audit_context.clear_event;
    EXCEPTION WHEN OTHERS THEN
        pkg_audit_context.clear_event;
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        RAISE;
    END classify_ticket;
END pkg_ticket_classification;
/

CREATE OR REPLACE PACKAGE pkg_ticket_comment_management AUTHID DEFINER AS
    PROCEDURE add_comment(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_content IN CLOB, p_comment_id OUT NUMBER);
END pkg_ticket_comment_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_ticket_comment_management AS
    PROCEDURE add_comment(p_ticket_id IN NUMBER, p_actor_user_id IN NUMBER,
        p_content IN CLOB, p_comment_id OUT NUMBER) IS
        v_owner_id NUMBER;
        v_technician_id NUMBER;
        v_locked_id NUMBER;
        v_status tickets.status%TYPE;
        v_role users.role%TYPE;
        v_active users.is_active%TYPE;
        v_authorized BOOLEAN := FALSE;
    BEGIN
        IF p_content IS NULL OR DBMS_LOB.GETLENGTH(p_content) = 0 THEN
            RAISE_APPLICATION_ERROR(-20022, 'COMMENT_REQUIRED');
        END IF;

        BEGIN
            SELECT owner_user_id, assigned_technician_user_id
              INTO v_owner_id, v_technician_id FROM tickets WHERE ticket_id = p_ticket_id;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND');
        END;
        FOR r IN (
            SELECT user_id FROM users
             WHERE user_id IN (p_actor_user_id, v_owner_id, v_technician_id)
             ORDER BY user_id
        ) LOOP
            SELECT user_id INTO v_locked_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
        BEGIN
            SELECT status, owner_user_id, assigned_technician_user_id
              INTO v_status, v_owner_id, v_technician_id
              FROM tickets WHERE ticket_id = p_ticket_id FOR UPDATE WAIT 5;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20010, 'TICKET_NOT_FOUND');
        END;
        IF v_status = 'CLOSED' THEN RAISE_APPLICATION_ERROR(-20001, 'INVALID_TRANSITION'); END IF;

        BEGIN
            SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor_user_id;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END;
        IF v_active = 'Y' THEN
            v_authorized := (v_role = 'ADMIN')
                OR (v_role = 'EMPLOYEE' AND p_actor_user_id = v_owner_id)
                OR (v_role = 'TECHNICIAN' AND p_actor_user_id = v_technician_id);
        END IF;
        IF NOT v_authorized THEN RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED'); END IF;

        INSERT INTO comments (ticket_id, author_user_id, content)
        VALUES (p_ticket_id, p_actor_user_id, p_content)
        RETURNING comment_id INTO p_comment_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        RAISE;
    END add_comment;
END pkg_ticket_comment_management;
/

-- Serialize comment insertion with ticket closure; APP must use the locking package.
REVOKE INSERT ON comments FROM smartdesk_runtime_role;
GRANT EXECUTE ON pkg_ticket_classification TO smartdesk_runtime_role;
GRANT EXECUTE ON pkg_ticket_comment_management TO smartdesk_runtime_role;
