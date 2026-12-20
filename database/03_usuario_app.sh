#!/bin/bash
# Crea el usuario que usa el backend con el mínimo privilegio: lectura del esquema y escritura solo
# en lo que las funciones del sitio necesitan. No puede borrar usuarios, cambiar roles, modificar
# categorías ni videojuegos, ni alterar la estructura.
# La contraseña viene de la variable APP_DB_PASSWORD definida en el archivo .env (no se versiona).
set -euo pipefail

mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS '${APP_DB_USER}'@'%' IDENTIFIED BY '${APP_DB_PASSWORD}';
GRANT SELECT ON gamer_events.* TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE (username, nombre) ON gamer_events.usuario TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE, DELETE ON gamer_events.sesion TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE ON gamer_events.perfil TO '${APP_DB_USER}'@'%';
GRANT INSERT, DELETE ON gamer_events.perfil_videojuego TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE (destacado), DELETE ON gamer_events.evento TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.evento_expositor TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.organizador TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.empresa TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE, DELETE ON gamer_events.marca TO '${APP_DB_USER}'@'%';
GRANT INSERT, DELETE ON gamer_events.marca_evento TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE, DELETE ON gamer_events.publicidad TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE ON gamer_events.publicidad_imagen TO '${APP_DB_USER}'@'%';
GRANT INSERT, DELETE ON gamer_events.publicidad_seccion TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.evento_foto TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.evento_video TO '${APP_DB_USER}'@'%';
GRANT INSERT, DELETE ON gamer_events.comentario TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE ON gamer_events.valoracion TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.compartido TO '${APP_DB_USER}'@'%';
FLUSH PRIVILEGES;
SQL
