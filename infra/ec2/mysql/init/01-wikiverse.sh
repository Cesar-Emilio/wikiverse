#!/bin/sh
# Bases de Wikiverse (prod y test) y su usuario. MySQL solo corre este script la primera vez,
# cuando el volumen de datos está vacío; después las tablas las crea la propia API al arrancar.
set -e
mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS wikiverse_prod CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS wikiverse_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'wikiverse'@'%' IDENTIFIED BY '${WIKIVERSE_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON wikiverse_prod.* TO 'wikiverse'@'%';
GRANT ALL PRIVILEGES ON wikiverse_test.* TO 'wikiverse'@'%';
FLUSH PRIVILEGES;
SQL
