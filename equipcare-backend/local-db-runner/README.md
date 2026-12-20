# local-db-runner (developer tool)

Starts a **real, temporary PostgreSQL 16** on your computer **without installing PostgreSQL**.
Use it while PostgreSQL is not installed yet, or to test quickly. It is **not** part of the real application.

## What it does
1. Starts PostgreSQL 16 on `localhost:5432`, user `postgres` (any password is accepted, the services send `postgres`).
2. Creates the database `equipcare` and the 6 schemas (`auth`, `org`, `inventory`, `maintenance`, `logistics`, `rental`).
   This is the same as `db/setup/01-create-database.sql` + `02-create-schemas.sql`, and safe to repeat.
3. Keeps running until you press **Ctrl + C**.

The services then connect with their normal default settings. No change is needed.

## How to run
From the `equipcare-backend` folder:

```bash
mvn install -DskipTests            # first time only (builds everything)
mvn -pl local-db-runner exec:java  # starts the database; leave this terminal open
```

You should see `Local PostgreSQL 16 is RUNNING`. Then start the services in other terminals.

## Where is the data?
In `local-db-runner/target/postgres-data`. It survives a restart of the tool,
but `mvn clean` deletes it (throwaway test data). Delete that folder to start fresh.

## Good to know
- The first start downloads nothing extra: the PostgreSQL binaries come as a Maven dependency
  (`io.zonky.test.postgres:embedded-postgres-binaries-*`, version set in the parent `pom.xml`).
- Port 5432 must be free. If a real PostgreSQL is installed and running, you do not need this tool.
- If you closed the terminal without Ctrl + C, a `postgres.exe` process may keep running.
  Stop it in Task Manager (or `taskkill /PID <pid> /F`), then start the tool again.
