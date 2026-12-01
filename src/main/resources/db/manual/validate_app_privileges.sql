WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

-- Connect to FREEPDB1 as SMARTDESK_APP before running this script.
DECLARE
    v_count PLS_INTEGER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM SMARTDESK_OWNER.CATEGORIES;
    DBMS_OUTPUT.PUT_LINE('PASS: schema-qualified SELECT on SMARTDESK_OWNER works.');
END;
/

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'CREATE TABLE SMARTDESK_OWNER.APP_DDL_MUST_FAIL (ID NUMBER)';
    RAISE_APPLICATION_ERROR(-20010, 'APP unexpectedly created an OWNER table');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP cannot execute DDL.');
        ELSE
            RAISE;
        END IF;
END;
/

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'UPDATE SMARTDESK_OWNER.TICKETS SET STATUS = ''CLOSED'' WHERE 1 = 0';
    RAISE_APPLICATION_ERROR(-20011, 'APP unexpectedly has direct ticket status update privilege');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP cannot directly update protected ticket status.');
        ELSE
            RAISE;
        END IF;
END;
/

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'INSERT INTO SMARTDESK_OWNER.TICKET_HISTORY (TICKET_ID, EVENT_TYPE) VALUES (0, ''CREATED'')';
    RAISE_APPLICATION_ERROR(-20012, 'APP unexpectedly has direct history insert privilege');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP cannot directly insert or alter protected history.');
        ELSE
            RAISE;
        END IF;
END;
/

SELECT granted_role FROM user_role_privs WHERE granted_role = 'SMARTDESK_RUNTIME_ROLE';

