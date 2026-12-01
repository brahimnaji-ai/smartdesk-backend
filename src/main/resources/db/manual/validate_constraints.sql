WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

-- Connect as SMARTDESK_OWNER to FREEPDB1. All successful test data is rolled back.
SAVEPOINT smartdesk_constraint_validation;

DECLARE
    v_employee_id NUMBER;
    v_technician_id NUMBER;
    v_category_id NUMBER;
    v_ticket_id NUMBER;
    v_analysis_id NUMBER;
BEGIN
    INSERT INTO users (email, password_hash, role)
    VALUES ('issue2.employee@example.invalid', RPAD('x', 60, 'x'), 'EMPLOYEE')
    RETURNING user_id INTO v_employee_id;

    SELECT category_id INTO v_category_id FROM categories WHERE code = 'NETWORK';
    INSERT INTO users (email, password_hash, role, specialization_category_id)
    VALUES ('issue2.technician@example.invalid', RPAD('x', 60, 'x'), 'TECHNICIAN', v_category_id)
    RETURNING user_id INTO v_technician_id;

    BEGIN
        INSERT INTO tickets (owner_user_id, assigned_technician_user_id, title, description)
        VALUES (v_employee_id, v_technician_id, 'invalid open ticket', TO_CLOB('test'));
        RAISE_APPLICATION_ERROR(-20020, 'OPEN ticket accepted an assigned technician');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE NOT IN (-2290) THEN RAISE; END IF;
    END;
    DBMS_OUTPUT.PUT_LINE('PASS: OPEN ticket cannot have an assigned technician.');

    INSERT INTO tickets (owner_user_id, title, description)
    VALUES (v_employee_id, 'issue #2 validation', TO_CLOB('validation ticket'))
    RETURNING ticket_id INTO v_ticket_id;

    BEGIN
        UPDATE tickets SET status = 'ASSIGNED', assigned_technician_user_id = v_technician_id
         WHERE ticket_id = v_ticket_id;
        RAISE_APPLICATION_ERROR(-20021, 'Unclassified ticket entered ASSIGNED');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE NOT IN (-2290) THEN RAISE; END IF;
    END;
    DBMS_OUTPUT.PUT_LINE('PASS: non-OPEN ticket requires category and priority.');

    UPDATE tickets SET status = 'ASSIGNED', assigned_technician_user_id = v_technician_id,
                        category_id = v_category_id, priority = 'MEDIUM'
     WHERE ticket_id = v_ticket_id;
    UPDATE tickets SET status = 'IN_PROGRESS' WHERE ticket_id = v_ticket_id;
    UPDATE tickets SET status = 'RESOLVED', solution = TO_CLOB('resolved'), resolved_at = SYSTIMESTAMP
     WHERE ticket_id = v_ticket_id;
    UPDATE tickets SET status = 'IN_PROGRESS', resolved_at = NULL WHERE ticket_id = v_ticket_id;
    UPDATE tickets SET status = 'RESOLVED', resolved_at = SYSTIMESTAMP WHERE ticket_id = v_ticket_id;
    DBMS_OUTPUT.PUT_LINE('PASS: resolution can be cleared on rejection and set again on re-resolution.');

    INSERT INTO ai_analyses (ticket_id, status) VALUES (v_ticket_id, 'PENDING')
    RETURNING analysis_id INTO v_analysis_id;
    UPDATE ai_analyses
       SET status = 'PROCESSING', attempt_count = 1,
           processing_started_at = SYSTIMESTAMP,
           lease_expires_at = SYSTIMESTAMP + INTERVAL '5' MINUTE,
           processing_token = '11111111-1111-1111-1111-111111111111'
     WHERE analysis_id = v_analysis_id;
    UPDATE ai_analyses
       SET status = 'COMPLETED', completed_at = SYSTIMESTAMP,
           processing_token = NULL, lease_expires_at = NULL
     WHERE analysis_id = v_analysis_id AND status = 'PROCESSING'
       AND attempt_count = 1
       AND processing_token = '11111111-1111-1111-1111-111111111111';
    IF SQL%ROWCOUNT <> 1 THEN
        RAISE_APPLICATION_ERROR(-20023, 'Current AI worker claim could not complete');
    END IF;
    UPDATE ai_analyses
       SET status = 'FAILED'
     WHERE analysis_id = v_analysis_id AND status = 'PROCESSING'
       AND attempt_count = 1
       AND processing_token = '11111111-1111-1111-1111-111111111111';
    IF SQL%ROWCOUNT <> 0 THEN
        RAISE_APPLICATION_ERROR(-20024, 'Stale AI worker claim updated the analysis');
    END IF;
    DBMS_OUTPUT.PUT_LINE('PASS: stale AI worker update matched zero rows after claim replacement/completion.');

    BEGIN
        UPDATE ai_analyses SET recommendations_json = TO_CLOB('{invalid json')
         WHERE analysis_id = v_analysis_id;
        RAISE_APPLICATION_ERROR(-20022, 'Malformed JSON was accepted');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE NOT IN (-2290) THEN RAISE; END IF;
    END;
    DBMS_OUTPUT.PUT_LINE('PASS: malformed analysis JSON is rejected.');
END;
/

ROLLBACK TO smartdesk_constraint_validation;
COMMIT;

