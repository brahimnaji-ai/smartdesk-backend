# Disposable Oracle backup, restore, and Data Pump drill

This is a manual academic exercise for an isolated Oracle 26ai Free environment. Do not run a restore against the active development volume or any production database. The restore requires a second, disposable Oracle instance/volume and a backup created from that same source database. No credentials are checked into the repository.

## Prepare a sanitized source

1. Start the local stack using [local development](../deployment/local-development.md) and create only synthetic demo data.
2. Record the Oracle image tag, database/PDB identity, timestamp, and `DBID` (`SELECT dbid, name, open_mode FROM v$database;`). Keep the local `.env` out of logs and screenshots.
3. Create a local working directory outside the repository, for example `$env:TEMP\smartdesk-issue13-backup`. Restrict it to the current user. The directory holds database backups and must not be committed.
4. In the Oracle container, create `/opt/oracle/issue13-backup` owned by the Oracle OS account. In a local development container, use an interactive admin shell. Do not expose this directory through a public mount.

## RMAN backup

Connect to the source CDB as local SYSDBA and run:

```text
CONFIGURE CONTROLFILE AUTOBACKUP ON;
CONFIGURE CONTROLFILE AUTOBACKUP FORMAT FOR DEVICE TYPE DISK TO '/opt/oracle/issue13-backup/%F';
BACKUP AS COMPRESSED BACKUPSET DATABASE FORMAT '/opt/oracle/issue13-backup/db_%U.bkp' TAG 'SMARTDESK_ISSUE13';
BACKUP CURRENT CONTROLFILE FORMAT '/opt/oracle/issue13-backup/control_%U.bkp' TAG 'SMARTDESK_ISSUE13_CTL';
LIST BACKUP SUMMARY;
RESTORE DATABASE VALIDATE;
```

Save the SQL*Plus/RMAN transcript with passwords and environment secrets removed. Copy the resulting backup pieces and autobackup control file from the container to the local working directory (for example, `docker cp <oracle-container>:/opt/oracle/issue13-backup <local-working-directory>`). Confirm non-empty files and record names, sizes, and checksums. Do not copy the files into Git.

## Restore on a separate disposable instance

Provision a second empty Oracle 26ai Free instance with its own named Compose project and volume. Do not point it at the source `oracle-data` volume. Stop that isolated target before replacing its control/data files. Follow Oracle RMAN's control-file restore procedure for the recorded source DBID, mount the restored control file, then:

```text
CATALOG START WITH '/opt/oracle/issue13-backup/' NOPROMPT;
RESTORE DATABASE;
RECOVER DATABASE;
ALTER DATABASE OPEN RESETLOGS;
```

The target must use the source-compatible Oracle release and storage layout. If the backup's control-file autobackup is used, first set the recorded source DBID and restore the autobackup while the target is in NOMOUNT; use the correct date/`%F` piece from the transcript. Do not substitute a fresh target's control file. Exact startup/restore steps depend on the Free image's initialized CDB layout; record any image-specific manual steps and errors. Confirm the restored CDB/PDB opens, `SMARTDESK_DATA` exists, Flyway schema objects are present, and sanitized test rows are visible. Capture the successful RMAN `RESTORE`/`RECOVER` and open-state output. Then destroy only the named disposable target project/volume after verifying its exact project and volume names.

## Data Pump export and import

For a schema-level demonstration, connect as SYSDBA to `FREEPDB1`, create a database directory that points inside the disposable container, and grant only directory access to the OWNER for the duration of the exercise:

```sql
ALTER SESSION SET CONTAINER = FREEPDB1;
CREATE OR REPLACE DIRECTORY SMARTDESK_ISSUE13_DP AS '/opt/oracle/issue13-backup';
GRANT READ, WRITE ON DIRECTORY SMARTDESK_ISSUE13_DP TO SMARTDESK_OWNER;
```

From an interactive container shell, run Data Pump with an interactive credential prompt (do not put the password in command-line arguments or shell history):

```text
expdp SMARTDESK_OWNER@//localhost:1521/FREEPDB1 DIRECTORY=SMARTDESK_ISSUE13_DP DUMPFILE=smartdesk_owner_issue13.dmp LOGFILE=smartdesk_owner_issue13_export.log SCHEMAS=SMARTDESK_OWNER
```

Import the dump into an empty disposable target PDB. Use `REMAP_SCHEMA=SMARTDESK_OWNER:SMARTDESK_OWNER` only when the target account exists and has the required tablespace quota. Import schema objects and data there, then inspect the Data Pump log and verify table counts and representative synthetic rows. Do not import over the active application schema. After evidence capture, revoke the directory grant and drop the exercise directory object; delete the dump and logs from container and host once the report is complete.

```sql
REVOKE READ, WRITE ON DIRECTORY SMARTDESK_ISSUE13_DP FROM SMARTDESK_OWNER;
DROP DIRECTORY SMARTDESK_ISSUE13_DP;
```

## Evidence and limitations

Attach sanitized command transcripts, backup file inventory and checksums, source/target Oracle image tags and DBIDs, PDB open status, Data Pump export/import logs, and row-count comparisons to the acceptance evidence record. A backup file listing alone is not restore evidence. Record any restore or import not actually completed as `NOT RUN`, with the blocker. Oracle unified audit policies, retention duration, off-site copies, and production recovery objectives are not established by this academic exercise.

