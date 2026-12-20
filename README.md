# Gamer Events — ISY2202

Sitio web de eventos gamer con Spring Boot, Spring Security, Thymeleaf, JWT y MySQL (Docker).
Proyecto académico con ejecución local (MySQL en Docker). Análisis estático de código con SonarQube
Community Build.

## Arquitectura

```
Navegador ──HTTP──> Frontend (Spring Boot + Thymeleaf + Spring Security)  :8090
                         │  login y llamadas con JWT (Authorization: Bearer) + token CSRF
                         ▼
                    Backend (Spring Boot API REST + Spring Security + JWT) :8091
                         │  JPA (consultas parametrizadas)
                         ▼
                    MySQL 8.4 en Docker (contenedor gamer-events-mysql)     :3307
```

| Carpeta | Contenido |
|---|---|
| `frontend/` | Páginas Thymeleaf, CSS, controladores MVC, login contra el backend |
| `backend/` | API REST, registro y login con BCrypt, emisión, renovación y revocación de JWT, perfil, eventos, comunidad, empresas y publicidad |
| `database/` | `01_schema.sql` (creación), `02_datos.sql` (inserción), `03_usuario_app.sh` (usuario de la aplicación con privilegios mínimos) |
| `docker-compose.yml` | Base de datos MySQL |
| `docker-compose.aws.yml`, `aws/` | Publicación en una máquina virtual con HTTPS (Caddy) |

## Funcionalidades

| Funcionalidad | Acceso |
|---|---|
| Inicio: próximos eventos, destacados, recientes, populares y publicidad | Pública |
| Búsqueda por nombre, videojuego, categoría, país/ciudad, fecha y modalidad | Pública |
| Registro de jugadores y de empresas | Pública |
| Perfil: avatar, nombre de usuario, juegos de interés y notificaciones | Privada |
| Detalle del evento: descripción, dirección, fecha y hora, organizador, servicios, expositores y marcas presentes | Privada |
| Publicar eventos con fotos y video; su autor o un administrador pueden eliminarlos | Privada |
| Agregar fotos (JPG/PNG hasta 3 MB) y videos de YouTube a los eventos | Privada |
| Compartir eventos en el muro de la comunidad y en redes sociales (WhatsApp, X, Facebook, LinkedIn, Telegram) | Privada |
| Comentar eventos y valorarlos de 1 a 5 estrellas | Privada |
| Panel de empresa: marcas, eventos donde están presentes y publicidad por sección del sitio | Rol EMPRESA |
| Elegir los eventos destacados y moderar comentarios | Rol ADMIN |

## Rutas

| Ruta | Acceso | Función |
|---|---|---|
| `http://localhost:8090/eventos` (también `/` y `/home`) | Pública | Inicio |
| `http://localhost:8090/eventos/buscar` | Pública | Búsqueda |
| `http://localhost:8090/registro` · `/registro/empresa` | Pública | Crear una cuenta |
| `http://localhost:8090/perfil` | Privada | Perfil y notificaciones |
| `http://localhost:8090/eventos/nuevo` | Privada | Publicar un evento |
| `http://localhost:8090/empresa` | Privada (rol EMPRESA) | Marcas y publicidad |
| `http://localhost:8090/eventos/{id}` | Privada | Detalle con fotos, videos, comentarios, valoración y compartir |
| `POST http://localhost:8090/eventos/{id}/fotos` · `/videos` · `/comentarios` · `/comentarios/{cid}/eliminar` · `/valoracion` · `/compartir` | Privada + CSRF | Acciones de comunidad |
| `http://localhost:8090/comunidad` | Privada | Muro de eventos compartidos |
| `POST http://localhost:8091/login` | Pública + CSRF | API de login, devuelve JWT. Acepta JSON (`username`, `password`) o formulario (`user`, `encryptedPass`) |
| `GET http://localhost:8091/api/publico/**` | Pública | API de inicio, filtros, búsqueda, portadas y publicidad |
| `POST http://localhost:8091/api/registro` | Pública + CSRF | Crear una cuenta |
| `POST http://localhost:8091/api/sesion/renovar` · `/cerrar` | Token de renovación + CSRF | Renovar o revocar la sesión |
| `GET` y `PUT http://localhost:8091/api/perfil` | Privada (JWT, permiso `perfil.editar`) | Perfil |
| `POST /api/eventos`, `DELETE /api/eventos/{id}` | Privada (JWT, permiso `eventos.publicar`) + CSRF | Publicar y eliminar eventos |
| `PUT /api/eventos/{id}/destacado` | Privada (JWT, permiso `eventos.moderar`) + CSRF | Destacar un evento |
| `/api/empresa/**` | Privada (JWT, permiso `publicidad.gestionar`) | Marcas y publicidad de la empresa |
| `GET http://localhost:8091/api/eventos/{id}` · `/api/eventos/{id}/comunidad` · `/api/eventos/{id}/fotos/{fotoId}` · `/api/comunidad/compartidos` | Privada (JWT, permiso `eventos.leer`) | Detalle y comunidad |
| `POST /api/eventos/{id}/fotos` · `/videos` · `/comentarios` · `/compartidos`, `PUT /api/eventos/{id}/valoracion`, `DELETE /api/eventos/{id}/comentarios/{cid}` | Privada (JWT, permiso `comunidad.escribir`) + CSRF | Acciones de comunidad |

### Sesiones y JWT

- El JWT (HS256) dura 15 minutos e incluye el identificador de su sesión (`sid`). El backend lo rechaza si
  la firma, el emisor o la fecha no son válidos, o si la sesión fue cerrada.
- Con cada JWT se entrega un token de renovación de un solo uso. En la base solo se guarda su hash SHA-256.
  Si alguien reutiliza uno ya usado, la sesión completa se revoca.
- Una sesión dura como máximo 8 horas. Al cerrar sesión, sus tokens dejan de servir de inmediato.
- Ambos tokens viven en la sesión del frontend: el navegador solo recibe una cookie `HttpOnly`.

### Token CSRF en la API

Toda petición a la API que cambia datos (incluido el login) debe enviar el mismo valor aleatorio en la
cookie `XSRF-TOKEN` y en el encabezado `X-XSRF-TOKEN` (patrón *double-submit cookie*). El frontend lo
hace automáticamente. Ejemplo con curl:

```bash
curl -X POST http://localhost:8091/login -H "Content-Type: application/json" \
     -b "XSRF-TOKEN=valor-aleatorio" -H "X-XSRF-TOKEN: valor-aleatorio" \
     -d '{"username":"jugador1","password":"Gamer#2026"}'
```

## Usuarios de prueba

| Usuario | Contraseña | Rol |
|---|---|---|
| `jugador1` | `Gamer#2026` | USER |
| `jugador2` | `Duoc#Seguro26` | USER |
| `jugador3` | `Arena#Pixel26` | USER |
| `moderador` | `Mod#Gamer2026` | ADMIN (modera comentarios y eventos, y elige los destacados) |
| `empresa1` | `Marca#Gamer26` | EMPRESA |
| `empresa2` | `Rival#Brand26` | EMPRESA |

En la base solo se guarda el hash BCrypt. Tras 5 intentos fallidos el usuario queda bloqueado 5 minutos.

## Cómo ejecutar (Windows, PowerShell)

Requisitos: Java 21, Docker Desktop.

`mvnw.cmd` usa la variable `JAVA_HOME`. Si apunta a otra versión de Java, indicar Java 21 en la
terminal antes de ejecutar (ajustar la ruta a la instalación local):

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"
```

1. Copiar `.env.example` como `.env` y completar las claves (no se sube a GitHub).
2. Base de datos:
   ```powershell
   cd C:\Proyectos\gamer-events
   docker compose up -d
   ```
   Si el volumen se creó con una versión anterior del esquema, recrearlo para que se ejecuten los
   scripts nuevos (se pierden los datos agregados por los usuarios):
   ```powershell
   docker compose down -v; docker compose up -d
   ```
3. Backend (en una terminal):
   ```powershell
   cd C:\Proyectos\gamer-events\backend
   .\mvnw.cmd spring-boot:run
   ```
4. Frontend (en otra terminal):
   ```powershell
   cd C:\Proyectos\gamer-events\frontend
   .\mvnw.cmd spring-boot:run
   ```
5. Abrir `http://localhost:8090/eventos`.

## Pruebas automáticas y cobertura

Cada clase tiene su clase de prueba (`NombreDeLaClaseTests`). Se usan JUnit 5, Mockito, MockMvc y
Spring Security Test. La cobertura se mide con JaCoCo.

```powershell
cd backend;  .\mvnw.cmd clean verify   # 276 pruebas (requiere MySQL levantado)
cd frontend; .\mvnw.cmd clean verify   # 197 pruebas (backend simulado)
```

El informe queda en `target/site/jacoco/index.html` de cada carpeta. `verify` falla si la cobertura de
instrucciones o de ramas baja del 90 %.

| Capa | Instrucciones | Ramas |
|---|---|---|
| Backend | 99,4 % | 98,2 % |
| Frontend | 99,8 % | 96,7 % |

## Análisis estático con SonarQube

1. Levantar SonarQube Community Build (puerto 9000, solo en el propio equipo):
   ```powershell
   docker run -d --name gamer-events-sonarqube -p 127.0.0.1:9000:9000 `
     -v gamer-events-sonar-data:/opt/sonarqube/data -v gamer-events-sonar-ext:/opt/sonarqube/extensions `
     sonarqube:community
   ```
2. Entrar a `http://localhost:9000`, cambiar la clave inicial de `admin` y generar un token de análisis
   (My Account → Security). Guardarlo en `.env` como `SONAR_TOKEN`.
3. Analizar cada proyecto (incluye Java, plantillas HTML, CSS y configuración):
   ```powershell
   cd backend   # y luego frontend
   .\mvnw.cmd -DskipTests compile org.sonarsource.scanner.maven:sonar-maven-plugin:sonar `
     "-Dsonar.host.url=http://localhost:9000" "-Dsonar.token=$env:SONAR_TOKEN" `
     "-Dsonar.projectKey=gamer-events-backend" "-Dsonar.sources=pom.xml,src/main/java,src/main/resources"
   ```

## Publicación en una máquina virtual (AWS EC2)

Todo corre en una sola instancia EC2 (Ubuntu 24.04, t3.medium) con Docker Compose
(`docker-compose.aws.yml`). Solo Caddy se publica, en los puertos 80 y 443 (ambos deben estar abiertos en
el grupo de seguridad): obtiene el certificado, redirige HTTP a HTTPS y entrega el frontend. El backend y
MySQL quedan en la red interna de Docker. El dominio sale de la IP mediante sslip.io: para `1.2.3.4`, el
sitio queda en `https://1-2-3-4.sslip.io/eventos`.

1. En el equipo local, empaquetar el código: `powershell -ExecutionPolicy Bypass -File aws\empaquetar.ps1`.
2. Copiarlo a la instancia: `scp -i labsuser.pem gamer-events.tar.gz ubuntu@IP-PUBLICA:~`.
3. En la instancia: `mkdir gamer-events && tar -xzf gamer-events.tar.gz -C gamer-events && bash gamer-events/aws/instalar-en-ec2.sh`.

El script instala Docker y crea un `.env` con claves aleatorias propias del servidor. Luego construye
las imágenes, levanta los contenedores y muestra el link. Para publicar una versión nueva, repetir los
tres pasos; el `.env` y los datos se conservan. Si la versión nueva
eliminó archivos, extraerla en una carpeta vacía y copiar ahí el `.env` anterior. Si cambió el esquema de la base,
hay que recrear además su volumen (se pierden los datos agregados por los usuarios).
