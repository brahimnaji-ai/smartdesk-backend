WHENEVER SQLERROR EXIT SQL.SQLCODE
SET SERVEROUTPUT ON

DECLARE
    v_count PLS_INTEGER;
BEGIN
    SELECT COUNT(*) INTO v_count
      FROM user_tables
     WHERE table_name IN (
        'USERS', 'CATEGORIES', 'TICKETS', 'TICKET_HISTORY',
        'COMMENTS', 'AI_ANALYSES', 'NOTIFICATIONS'
     );
    IF v_count <> 7 THEN
        RAISE_APPLICATION_ERROR(-20001, 'Expected exactly seven SmartDesk tables; found ' || v_count);
    END IF;

    SELECT COUNT(*) INTO v_count FROM user_constraints
     WHERE constraint_name IN (
        'PK_USERS', 'PK_CATEGORIES', 'PK_TICKETS', 'PK_TICKET_HISTORY',
        'PK_COMMENTS', 'PK_AI_ANALYSES', 'PK_NOTIFICATIONS'
     ) AND status = 'ENABLED' AND validated = 'VALIDATED';
    IF v_count <> 7 THEN
        RAISE_APPLICATION_ERROR(-20002, 'Primary-key constraints are missing or unvalidated');
    END IF;

    SELECT COUNT(*) INTO v_count FROM user_indexes
     WHERE index_name IN (
        'IX_USERS_SPECIALIZATION', 'IX_TICKETS_OWNER_STATE', 'IX_TICKETS_TECH_STATE',
        'IX_TICKETS_CATEGORY_STATE', 'IX_TICKETS_STATUS_RESOLVED',
        'IX_HISTORY_TICKET_TIME', 'IX_COMMENTS_TICKET_TIME',
        'IX_NOTIF_RECIPIENT_READ_TIME', 'IX_ANALYSES_QUEUE'
     ) AND status = 'VALID';
    IF v_count <> 9 THEN
        RAISE_APPLICATION_ERROR(-20003, 'Expected nine valid documented secondary indexes; found ' || v_count);
    END IF;

    SELECT COUNT(*) INTO v_count FROM categories
     WHERE code IN ('NETWORK', 'SOFTWARE', 'HARDWARE', 'DATABASE', 'ACCESS', 'OTHER');
    IF v_count <> 6 THEN
        RAISE_APPLICATION_ERROR(-20004, 'Expected six initial category seeds; found ' || v_count);
    END IF;
    DBMS_OUTPUT.PUT_LINE('PASS: seven tables, primary keys, nine indexes, and six category seeds verified.');
END;
/

SELECT table_name, column_name, data_type, nullable, data_default
  FROM user_tab_columns
 WHERE table_name IN (
    'USERS', 'CATEGORIES', 'TICKETS', 'TICKET_HISTORY',
    'COMMENTS', 'AI_ANALYSES', 'NOTIFICATIONS'
 )
 ORDER BY table_name, column_id;

SELECT constraint_name, table_name, constraint_type, status, validated
  FROM user_constraints
 WHERE table_name IN (
    'USERS', 'CATEGORIES', 'TICKETS', 'TICKET_HISTORY',
    'COMMENTS', 'AI_ANALYSES', 'NOTIFICATIONS'
 )
 ORDER BY table_name, constraint_type, constraint_name;

SELECT index_name, table_name, column_name, column_position
  FROM user_ind_columns
 WHERE table_name IN (
    'USERS', 'CATEGORIES', 'TICKETS', 'TICKET_HISTORY',
    'COMMENTS', 'AI_ANALYSES', 'NOTIFICATIONS'
 )
 ORDER BY table_name, index_name, column_position;

SELECT installed_rank, version, description, success
  FROM flyway_schema_history
 ORDER BY installed_rank;

