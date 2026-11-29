#!/bin/bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SQL_FILE="$ROOT_DIR/sql/schema.sql"

echo "CineBook MySQL setup"
echo "This runs the schema as your local MySQL root account."
read -r -p "MySQL root username [root]: " DB_ROOT
DB_ROOT="${DB_ROOT:-root}"

if ! command -v mysql >/dev/null 2>&1; then
  echo "mysql command not found. Install/start MySQL and ensure the mysql client is on PATH."
  exit 1
fi

echo "Running schema..."
mysql -u "$DB_ROOT" -p < "$SQL_FILE"
echo
echo "Schema and sample records created."
echo "Now ensure the app database account exists and has privileges:"
echo "  CREATE USER IF NOT EXISTS 'cinebook_user'@'localhost' IDENTIFIED BY 'choose-a-password';"
echo "  GRANT ALL PRIVILEGES ON cinebook.* TO 'cinebook_user'@'localhost';"
echo "  FLUSH PRIVILEGES;"
echo
echo "Copy db.properties.example to db.properties and enter the same password."
