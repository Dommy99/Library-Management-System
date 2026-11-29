#!/usr/bin/env bash
set -euo pipefail

CONTAINER="${LIBRARY_SQL_CONTAINER:-library-sqlserver}"
DATABASE="${LIBRARY_DB_NAME:-LibraryManagementSystem}"
PASSWORD="${LIBRARY_DB_PASSWORD:-LibraryTest123!}"

SQLCMD="/opt/mssql-tools18/bin/sqlcmd"

if [[ ! "$DATABASE" =~ ^[A-Za-z][A-Za-z0-9_]*$ ]]; then
    echo "Invalid database name."
    exit 1
fi

if ! docker inspect "$CONTAINER" >/dev/null 2>&1; then
    echo "SQL Server container '$CONTAINER' not found."
    exit 1
fi

echo "Checking database: $DATABASE"

EXISTS=$(docker exec "$CONTAINER" "$SQLCMD" \
    -S localhost -U sa -P "$PASSWORD" -C -h -1 -W \
    -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = '$DATABASE';" \
    | tr -d '[:space:]')

if [[ "$EXISTS" == "1" ]]; then
    echo "Database '$DATABASE' already exists."
    echo "No changes were made."
    exit 0
fi

echo "Creating database: $DATABASE"

docker exec "$CONTAINER" "$SQLCMD" \
    -S localhost -U sa -P "$PASSWORD" -C -b \
    -Q "CREATE DATABASE [$DATABASE];"

echo "Copying SQL files..."

docker cp database/schema.sql "$CONTAINER:/tmp/library-schema.sql"
docker cp database/seed.sql "$CONTAINER:/tmp/library-seed.sql"

echo "Creating tables..."

docker exec "$CONTAINER" "$SQLCMD" \
    -S localhost -U sa -P "$PASSWORD" -C -b \
    -d "$DATABASE" -i /tmp/library-schema.sql

echo "Adding sample data..."

docker exec "$CONTAINER" "$SQLCMD" \
    -S localhost -U sa -P "$PASSWORD" -C -b \
    -d "$DATABASE" -i /tmp/library-seed.sql

echo "Database initialization complete."
