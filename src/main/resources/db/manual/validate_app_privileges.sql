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

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'INSERT INTO SMARTDESK_OWNER.COMMENTS (TICKET_ID, AUTHOR_USER_ID, CONTENT) VALUES (0, 0, ''bypass'')';
    RAISE_APPLICATION_ERROR(-20015, 'APP unexpectedly has direct comment insert privilege');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP can add comments only through the locking package.');
        ELSE
            RAISE;
        END IF;
END;
/

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'UPDATE SMARTDESK_OWNER.USERS SET IS_ACTIVE = ''N'' WHERE 1 = 0';
    RAISE_APPLICATION_ERROR(-20013, 'APP unexpectedly has direct account activation privilege');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP cannot directly activate/deactivate accounts.');
        ELSE
            RAISE;
        END IF;
END;
/

DECLARE
BEGIN
    EXECUTE IMMEDIATE 'UPDATE SMARTDESK_OWNER.CATEGORIES SET IS_ACTIVE = ''N'' WHERE 1 = 0';
    RAISE_APPLICATION_ERROR(-20014, 'APP unexpectedly has direct category activation privilege');
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -1031 THEN
            DBMS_OUTPUT.PUT_LINE('PASS: APP cannot directly activate/deactivate categories.');
        ELSE
            RAISE;
        END IF;
END;
/

SELECT table_name AS package_name, privilege, grantee
  FROM user_tab_privs
 WHERE owner = 'SMARTDESK_OWNER'
   AND table_name IN ('PKG_USER_MANAGEMENT', 'PKG_CATEGORY_MANAGEMENT',
                      'PKG_ACCOUNT_ADMIN_MANAGEMENT', 'PKG_CATEGORY_ADMIN_MANAGEMENT',
                      'PKG_TICKET_CLASSIFICATION', 'PKG_TICKET_COMMENT_MANAGEMENT')
 ORDER BY table_name;


