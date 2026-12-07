#!/usr/bin/env bash
# ./run.sh setup   one time: initialize MariaDB, create roomdb and roomapp (asks for sudo)
# ./run.sh reset   run reset.sql
# ./run.sh test    reset.sql, then ./gradlew test
# ./run.sh         start the server (./gradlew bootRun)
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export DB_PASSWORD="${DB_PASSWORD:-roomapp1234}"

db_up() {
    mariadb -h127.0.0.1 -P3306 -uroomapp -p"$DB_PASSWORD" roomdb -e 'select 1' >/dev/null 2>&1
}

setup() {
    if ! sudo test -e /var/lib/mysql/mysql/db.frm; then
        sudo mariadb-install-db --user=mysql --basedir=/usr --datadir=/var/lib/mysql
    fi
    sudo systemctl start mariadb
    sudo mariadb -e "
        CREATE DATABASE IF NOT EXISTS roomdb;
        CREATE USER IF NOT EXISTS 'roomapp'@'localhost' IDENTIFIED BY '$DB_PASSWORD';
        CREATE USER IF NOT EXISTS 'roomapp'@'127.0.0.1' IDENTIFIED BY '$DB_PASSWORD';
        GRANT ALL PRIVILEGES ON roomdb.* TO 'roomapp'@'localhost';
        GRANT ALL PRIVILEGES ON roomdb.* TO 'roomapp'@'127.0.0.1';"
    reset
}

ensure_db() {
    if ! db_up; then
        echo "Starting MariaDB..."
        sudo systemctl start mariadb || true
    fi
    if ! db_up; then
        echo "Cannot reach roomdb as roomapp on localhost:3306. Run ./run.sh setup first." >&2
        exit 1
    fi
}

reset() {
    ensure_db
    mariadb -h127.0.0.1 -P3306 -uroomapp -p"$DB_PASSWORD" roomdb < reset.sql
    echo "reset.sql done"
}

case "${1:-run}" in
    setup) setup ;;
    reset) reset ;;
    test)  reset; ./gradlew test ;;
    run)   ensure_db; ./gradlew bootRun ;;
    *)     echo "usage: ./run.sh [setup|reset|test|run]" >&2; exit 1 ;;
esac
