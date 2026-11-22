#!/bin/bash
# Crea el usuario que usa el backend con el mínimo privilegio: lectura del esquema y escritura
# solo en las tablas que alimentan los usuarios (fotos, videos, comentarios, valoraciones y
# compartidos). No puede modificar eventos, usuarios ni banners, ni alterar la estructura.
# La contraseña viene de la variable APP_DB_PASSWORD definida en el archivo .env (no se versiona).
set -euo pipefail

mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS '${APP_DB_USER}'@'%' IDENTIFIED BY '${APP_DB_PASSWORD}';
GRANT SELECT ON gamer_events.* TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.evento_foto TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.evento_video TO '${APP_DB_USER}'@'%';
GRANT INSERT, DELETE ON gamer_events.comentario TO '${APP_DB_USER}'@'%';
GRANT INSERT, UPDATE ON gamer_events.valoracion TO '${APP_DB_USER}'@'%';
GRANT INSERT ON gamer_events.compartido TO '${APP_DB_USER}'@'%';
FLUSH PRIVILEGES;
SQL
