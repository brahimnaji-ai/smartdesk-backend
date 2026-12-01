WHENEVER SQLERROR EXIT SQL.SQLCODE

-- Run as SYSDBA in FREEPDB1 after Flyway V3 has created SMARTDESK_AUDIT_CTX.
-- The owner no longer needs this bootstrap privilege for ordinary runtime use.
ALTER SESSION SET CONTAINER = FREEPDB1;

REVOKE CREATE ANY CONTEXT FROM SMARTDESK_OWNER;

SELECT grantee, privilege
  FROM dba_sys_privs
 WHERE grantee = 'SMARTDESK_OWNER'
   AND privilege = 'CREATE ANY CONTEXT';

EXIT;

