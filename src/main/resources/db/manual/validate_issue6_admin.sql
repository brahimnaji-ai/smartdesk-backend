-- Issue #6 Oracle package validation.
-- Run after Flyway V5 as SMARTDESK_OWNER for the successful package calls.
-- Use disposable fixtures only. Replace IDs with an active ADMIN, a TECHNICIAN,
-- an EMPLOYEE, and seeded categories in the target PDB. Roll back each test.

SET SERVEROUTPUT ON;

DECLARE
    v_admin_id NUMBER := &active_admin_user_id;
    v_employee_id NUMBER := &employee_user_id;
    v_technician_id NUMBER := &technician_user_id;
    v_category_id NUMBER := &active_category_id;
    v_new_user_id NUMBER;
BEGIN
    SAVEPOINT issue6_start;

    -- Creation enforces the role/specialization pairing; the supplied hash is
    -- a test-only 60-character placeholder and must never be used to log in.
    SMARTDESK_OWNER.PKG_USER_MANAGEMENT.CREATE_USER(
        v_admin_id, 'issue6-' || LOWER(RAWTOHEX(SYS_GUID())) || '@example.test',
        RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id, v_new_user_id);
    DBMS_OUTPUT.PUT_LINE('Created test technician ' || v_new_user_id);

    -- This employee deactivation must fail with ORA-20023 until the open policy
    -- decision is approved. Uncomment to verify the deliberate rejection.
    -- SMARTDESK_OWNER.PKG_USER_MANAGEMENT.DEACTIVATE_USER(v_admin_id, v_employee_id);

    -- Specialization and account/category activation must complete atomically.
    SMARTDESK_OWNER.PKG_USER_MANAGEMENT.CHANGE_SPECIALIZATION(
        v_admin_id, v_technician_id, v_category_id);
    SMARTDESK_OWNER.PKG_ACCOUNT_ADMIN_MANAGEMENT.UPDATE_USER_EMAIL(
        v_admin_id, v_technician_id, 'issue6-renamed-' || v_technician_id || '@example.test');
    SMARTDESK_OWNER.PKG_ACCOUNT_ADMIN_MANAGEMENT.ACTIVATE_USER(v_admin_id, v_technician_id);
    SMARTDESK_OWNER.PKG_CATEGORY_ADMIN_MANAGEMENT.ACTIVATE_CATEGORY(v_admin_id, v_category_id);

    ROLLBACK TO issue6_start;
    DBMS_OUTPUT.PUT_LINE('Issue #6 package calls completed; fixture changes rolled back.');
END;
/

-- Run the following negative cases separately and verify their stable tokens:
-- * invalid role/specialization on CREATE_USER -> INVALID_ROLE_SPECIALIZATION
-- * duplicate normalized email -> EMAIL_ALREADY_EXISTS
-- * inactive category for technician -> CATEGORY_INACTIVE
-- * technician with non-closed assigned ticket deactivation/specialization -> DEPENDENCIES_EXIST
-- * category with active technician or non-closed ticket deactivation -> DEPENDENCIES_EXIST
-- * employee deactivation -> EMPLOYEE_DEACTIVATION_UNRESOLVED
-- * non-admin actor -> ACTOR_NOT_AUTHORIZED

