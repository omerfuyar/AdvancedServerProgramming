#!/usr/bin/env bash
# ./run.sh setup   one time: initialize MariaDB, create plugindb and pluginapp (asks for sudo)
# ./run.sh reset   run reset.sql
# ./run.sh test    reset.sql, then ./gradlew test
# ./run.sh         start the server (./gradlew bootRun)
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export DB_PASSWORD="${DB_PASSWORD:-pluginapp1234}"

db_up() {
    mariadb -h127.0.0.1 -P3306 -upluginapp -p"$DB_PASSWORD" plugindb -e 'select 1' >/dev/null 2>&1
}

setup() {
    if ! sudo test -e /var/lib/mysql/mysql/db.frm; then
        sudo mariadb-install-db --user=mysql --basedir=/usr --datadir=/var/lib/mysql
    fi
    sudo systemctl start mariadb
    sudo mariadb -e "
        CREATE DATABASE IF NOT EXISTS plugindb;
        CREATE USER IF NOT EXISTS 'pluginapp'@'localhost' IDENTIFIED BY '$DB_PASSWORD';
        CREATE USER IF NOT EXISTS 'pluginapp'@'127.0.0.1' IDENTIFIED BY '$DB_PASSWORD';
        GRANT ALL PRIVILEGES ON plugindb.* TO 'pluginapp'@'localhost';
        GRANT ALL PRIVILEGES ON plugindb.* TO 'pluginapp'@'127.0.0.1';"
    reset
}

ensure_db() {
    if ! db_up; then
        echo "Starting MariaDB..."
        sudo systemctl start mariadb || true
    fi
    if ! db_up; then
        echo "Cannot reach plugindb as pluginapp on localhost:3306. Run ./run.sh setup first." >&2
        exit 1
    fi
}

reset() {
    ensure_db
    mariadb -h127.0.0.1 -P3306 -upluginapp -p"$DB_PASSWORD" plugindb < reset.sql
    echo "reset.sql done"
}

case "${1:-run}" in
    setup) setup ;;
    reset) reset ;;
    test)  reset; ./gradlew test ;;
    run)   ensure_db; ./gradlew bootRun ;;
    *)     echo "usage: ./run.sh [setup|reset|test|run]" >&2; exit 1 ;;
esac
