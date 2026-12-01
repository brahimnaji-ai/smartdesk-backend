-- Issue #6: narrowly scoped account and category administration operations.
-- Existing V1-V4 migrations are immutable. Package procedures never COMMIT.

-- Preserve the approved issue #3 operations while blocking employee deactivation
-- until the frozen specification's open policy decision is resolved.
CREATE OR REPLACE PACKAGE BODY pkg_user_management AS
    PROCEDURE require_admin(p_actor NUMBER) IS v_role VARCHAR2(16); v_active CHAR(1);
    BEGIN
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND');
    END require_admin;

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
            SELECT category_id INTO v_id FROM categories
             WHERE category_id = p_specialization_category_id FOR UPDATE WAIT 5;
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
        IF v_role = 'EMPLOYEE' THEN
            RAISE_APPLICATION_ERROR(-20023, 'EMPLOYEE_DEACTIVATION_UNRESOLVED');
        END IF;
        IF v_role = 'TECHNICIAN' THEN
            FOR t IN (SELECT ticket_id FROM tickets WHERE assigned_technician_user_id = p_user_id
                      AND status <> 'CLOSED' ORDER BY ticket_id) LOOP
                SELECT ticket_id INTO v_id FROM tickets WHERE ticket_id = t.ticket_id FOR UPDATE WAIT 5;
            END LOOP;
            SELECT COUNT(*) INTO v_count FROM tickets
             WHERE assigned_technician_user_id = p_user_id AND status <> 'CLOSED';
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
        FOR r IN (SELECT user_id FROM users WHERE user_id IN (p_actor_user_id, p_technician_user_id)
                  ORDER BY user_id) LOOP
            SELECT user_id INTO v_id FROM users WHERE user_id = r.user_id FOR UPDATE WAIT 5;
        END LOOP;
        require_admin(p_actor_user_id);
        SELECT role INTO v_role FROM users WHERE user_id = p_technician_user_id;
        IF v_role <> 'TECHNICIAN' THEN RAISE_APPLICATION_ERROR(-20018, 'NOT_A_TECHNICIAN'); END IF;
        FOR t IN (SELECT ticket_id FROM tickets WHERE assigned_technician_user_id = p_technician_user_id
                  AND status <> 'CLOSED' ORDER BY ticket_id) LOOP
            SELECT ticket_id INTO v_id FROM tickets WHERE ticket_id = t.ticket_id FOR UPDATE WAIT 5;
        END LOOP;
        SELECT COUNT(*) INTO v_count FROM tickets
         WHERE assigned_technician_user_id = p_technician_user_id AND status <> 'CLOSED';
        IF v_count > 0 THEN RAISE_APPLICATION_ERROR(-20009, 'ACTIVE_TICKETS_EXIST'); END IF;
        UPDATE users SET specialization_category_id = p_category_id WHERE user_id = p_technician_user_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_OR_CATEGORY_NOT_FOUND'); END IF;
        RAISE;
    END change_specialization;
END pkg_user_management;
/

CREATE OR REPLACE PACKAGE pkg_account_admin_management AUTHID DEFINER AS
    PROCEDURE activate_user(p_actor_user_id IN NUMBER, p_user_id IN NUMBER);
    PROCEDURE update_user_email(p_actor_user_id IN NUMBER, p_user_id IN NUMBER, p_email IN VARCHAR2);
END pkg_account_admin_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_account_admin_management AS
    PROCEDURE require_admin(p_actor NUMBER) IS v_role VARCHAR2(16); v_active CHAR(1);
    BEGIN
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND');
    END require_admin;

    PROCEDURE lock_accounts(p_actor NUMBER, p_target NUMBER) IS v_locked NUMBER;
    BEGIN
        FOR u IN (SELECT user_id FROM users WHERE user_id IN (p_actor, p_target) ORDER BY user_id) LOOP
            SELECT user_id INTO v_locked FROM users WHERE user_id = u.user_id FOR UPDATE WAIT 5;
        END LOOP;
    END lock_accounts;

    PROCEDURE activate_user(p_actor_user_id IN NUMBER, p_user_id IN NUMBER) IS
        v_category_id NUMBER;
        v_id NUMBER;
        v_role VARCHAR2(16);
        v_active CHAR(1);
    BEGIN
        SELECT specialization_category_id INTO v_category_id FROM users WHERE user_id = p_user_id;
        IF v_category_id IS NOT NULL THEN
            SELECT category_id INTO v_id FROM categories WHERE category_id = v_category_id FOR UPDATE WAIT 5;
        END IF;
        lock_accounts(p_actor_user_id, p_user_id);
        require_admin(p_actor_user_id);
        SELECT role, specialization_category_id INTO v_role, v_category_id
          FROM users WHERE user_id = p_user_id;
        IF v_role = 'TECHNICIAN' THEN
            SELECT is_active INTO v_active FROM categories WHERE category_id = v_category_id;
            IF v_active <> 'Y' THEN RAISE_APPLICATION_ERROR(-20006, 'CATEGORY_INACTIVE'); END IF;
        END IF;
        UPDATE users SET is_active = 'Y' WHERE user_id = p_user_id;
        IF SQL%ROWCOUNT = 0 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND'); END IF;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND'); END IF;
        RAISE;
    END activate_user;

    PROCEDURE update_user_email(p_actor_user_id IN NUMBER, p_user_id IN NUMBER, p_email IN VARCHAR2) IS
    BEGIN
        IF p_email IS NULL OR LENGTH(TRIM(p_email)) = 0 THEN
            RAISE_APPLICATION_ERROR(-20022, 'INVALID_ACCOUNT_INPUT');
        END IF;
        lock_accounts(p_actor_user_id, p_user_id);
        require_admin(p_actor_user_id);
        UPDATE users SET email = LOWER(TRIM(p_email)) WHERE user_id = p_user_id;
        IF SQL%ROWCOUNT = 0 THEN RAISE_APPLICATION_ERROR(-20011, 'USER_NOT_FOUND'); END IF;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = -1 THEN RAISE_APPLICATION_ERROR(-20019, 'EMAIL_ALREADY_EXISTS'); END IF;
        RAISE;
    END update_user_email;
END pkg_account_admin_management;
/

CREATE OR REPLACE PACKAGE pkg_category_admin_management AUTHID DEFINER AS
    PROCEDURE activate_category(p_actor_user_id IN NUMBER, p_category_id IN NUMBER);
END pkg_category_admin_management;
/

CREATE OR REPLACE PACKAGE BODY pkg_category_admin_management AS
    PROCEDURE activate_category(p_actor_user_id IN NUMBER, p_category_id IN NUMBER) IS
        v_id NUMBER;
        v_role VARCHAR2(16);
        v_active CHAR(1);
    BEGIN
        SELECT category_id INTO v_id FROM categories WHERE category_id = p_category_id FOR UPDATE WAIT 5;
        SELECT user_id INTO v_id FROM users WHERE user_id = p_actor_user_id FOR UPDATE WAIT 5;
        SELECT role, is_active INTO v_role, v_active FROM users WHERE user_id = p_actor_user_id;
        IF v_role <> 'ADMIN' OR v_active <> 'Y' THEN
            RAISE_APPLICATION_ERROR(-20002, 'ACTOR_NOT_AUTHORIZED');
        END IF;
        UPDATE categories SET is_active = 'Y' WHERE category_id = p_category_id;
    EXCEPTION WHEN OTHERS THEN
        IF SQLCODE = -30006 THEN RAISE_APPLICATION_ERROR(-20013, 'RESOURCE_BUSY'); END IF;
        IF SQLCODE = 100 THEN RAISE_APPLICATION_ERROR(-20012, 'CATEGORY_OR_ACTOR_NOT_FOUND'); END IF;
        RAISE;
    END activate_category;
END pkg_category_admin_management;
/

GRANT EXECUTE ON pkg_account_admin_management TO smartdesk_runtime_role;
GRANT EXECUTE ON pkg_category_admin_management TO smartdesk_runtime_role;

