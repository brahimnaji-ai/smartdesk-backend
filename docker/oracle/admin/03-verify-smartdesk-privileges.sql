WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON
SET FEEDBACK ON

-- Run after both bootstrap privileges are no longer required and after Flyway
-- has completed, as SYSDBA in the CDB. This script is read-only.
ALTER SESSION SET CONTAINER = FREEPDB1;

DECLARE
    v_count PLS_INTEGER;
BEGIN
    SELECT COUNT(*) INTO v_count
      FROM dba_users
     WHERE username IN ('SMARTDESK_OWNER', 'SMARTDESK_APP')
       AND account_status = 'OPEN';
    IF v_count <> 2 THEN
        RAISE_APPLICATION_ERROR(-20901, 'OWNER_OR_APP_ACCOUNT_NOT_OPEN');
    END IF;

    SELECT COUNT(*) INTO v_count
      FROM dba_sys_privs
     WHERE grantee = 'SMARTDESK_APP'
       AND privilege <> 'CREATE SESSION';
    IF v_count <> 0 THEN
        RAISE_APPLICATION_ERROR(-20902, 'APP_HAS_UNEXPECTED_SYSTEM_PRIVILEGES');
    END IF;

    SELECT COUNT(*) INTO v_count
      FROM dba_sys_privs
     WHERE grantee = 'SMARTDESK_OWNER'
       AND privilege = 'CREATE ANY CONTEXT';
    IF v_count <> 0 THEN
        RAISE_APPLICATION_ERROR(-20903, 'OWNER_BOOTSTRAP_CONTEXT_PRIVILEGE_NOT_REVOKED');
    END IF;

    SELECT COUNT(*) INTO v_count
      FROM dba_role_privs
     WHERE grantee = 'SMARTDESK_APP'
       AND granted_role = 'SMARTDESK_RUNTIME_ROLE';
    IF v_count <> 1 THEN
        RAISE_APPLICATION_ERROR(-20904, 'RUNTIME_ROLE_NOT_GRANTED_TO_APP');
    END IF;

    SELECT COUNT(*) INTO v_count
      FROM dba_tab_privs
     WHERE grantee = 'SMARTDESK_RUNTIME_ROLE'
       AND owner = 'SMARTDESK_OWNER'
       AND privilege IN ('DELETE', 'ALTER', 'INDEX', 'REFERENCES');
    IF v_count <> 0 THEN
        RAISE_APPLICATION_ERROR(-20905, 'RUNTIME_ROLE_HAS_FORBIDDEN_TABLE_PRIVILEGE');
    END IF;

    SELECT COUNT(*) INTO v_count
      FROM dba_tab_privs
     WHERE grantee = 'SMARTDESK_RUNTIME_ROLE'
       AND owner = 'SMARTDESK_OWNER'
       AND table_name IN ('TICKETS', 'TICKET_HISTORY')
       AND privilege = 'UPDATE';
    IF v_count <> 0 THEN
        RAISE_APPLICATION_ERROR(-20906, 'RUNTIME_ROLE_HAS_TABLE_WIDE_UPDATE');
    END IF;

    DBMS_OUTPUT.PUT_LINE('PRIVILEGE_CHECK=PASS');
    DBMS_OUTPUT.PUT_LINE('APP_SYSTEM_PRIVILEGES=CREATE SESSION only');
    DBMS_OUTPUT.PUT_LINE('OWNER_CONTEXT_BOOTSTRAP=REVOKED');
    DBMS_OUTPUT.PUT_LINE('RUNTIME_ROLE=SMARTDESK_RUNTIME_ROLE');
    DBMS_OUTPUT.PUT_LINE('FORBIDDEN_RUNTIME_DML=NONE');
END;
/

PROMPT -- Evidence: account status and direct system grants
SELECT username, account_status, default_tablespace
  FROM dba_users
 WHERE username IN ('SMARTDESK_OWNER', 'SMARTDESK_APP')
 ORDER BY username;

SELECT grantee, privilege
  FROM dba_sys_privs
 WHERE grantee IN ('SMARTDESK_OWNER', 'SMARTDESK_APP')
 ORDER BY grantee, privilege;

PROMPT -- Evidence: runtime role table and package grants
SELECT owner, table_name, privilege, grantable
  FROM dba_tab_privs
 WHERE grantee = 'SMARTDESK_RUNTIME_ROLE'
 ORDER BY owner, table_name, privilege;

PROMPT -- Evidence: Scheduler status
SELECT owner, job_name, enabled, state, last_start_date, last_run_duration
  FROM dba_scheduler_jobs
 WHERE owner = 'SMARTDESK_OWNER'
   AND job_name = 'AUTO_CLOSE_RESOLVED_TICKETS_DAILY';

PROMPT -- Evidence: most recent Scheduler outcomes
SELECT log_date, status, error#, additional_info
  FROM dba_scheduler_job_run_details
 WHERE owner = 'SMARTDESK_OWNER'
   AND job_name = 'AUTO_CLOSE_RESOLVED_TICKETS_DAILY'
 ORDER BY log_date DESC FETCH FIRST 10 ROWS ONLY;

EXIT;

