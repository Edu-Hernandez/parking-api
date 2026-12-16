# parking-api

API de estacionamiento en Spring Boot. Este documento recoge cómo preparar el entorno en Windows y cómo arrancar el proyecto en Cursor.

## Qué usa el proyecto

| Pieza | Valor |
| --- | --- |
| Herramienta de build | Maven (wrapper `./mvnw`) |
| Spring Boot | 4.1.2 |
| Java | 25 |
| Group | `com.edu` |
| Artifact | `parking-api` |
| Paquete | `com.edu.parking_api` |
| Base de datos | PostgreSQL 17 (Docker), puerto local `5433` |
| Esquema | Flyway (`db/migration`) |
| API | `http://localhost:8080` |

El paquete no es `com.edu.parking-api`: un nombre de paquete Java no admite guiones, así que el proyecto usa `com.edu.parking_api`.

## 1. Instalar el JDK en Windows

1. Instala un JDK 25 para Windows (por ejemplo [Eclipse Temurin 25](https://adoptium.net/) u Oracle JDK 25). La versión tiene que coincidir con `<java.version>25</java.version>` del `pom.xml`.
2. Anota la carpeta de instalación. `JAVA_HOME` apunta a la raíz del JDK, no a `bin`. Ejemplo: `C:\Program Files\Eclipse Adoptium\jdk-25`.

Comprueba la instalación en una terminal nueva:

```bash
java -version
javac -version
```

## 2. Variables de entorno

En Windows: **Configuración → Sistema → Acerca de → Configuración avanzada del sistema → Variables de entorno**.

1. Crea o edita la variable de usuario o de sistema `JAVA_HOME` con la ruta raíz del JDK.
2. En `Path`, agrega la carpeta `bin` del JDK: `%JAVA_HOME%\bin`.
3. Cierra y vuelve a abrir la terminal (y Cursor) para que tomen los valores nuevos.

Comprueba:

```bash
echo $JAVA_HOME
java -version
```

En Git Bash, `echo $JAVA_HOME` debe mostrar la ruta del JDK 25.

## 3. Extensiones de Cursor

Instala estas extensiones para trabajar el proyecto Java desde Cursor:

- **IntelliJ IDEA Keybindings**, para usar atajos de IntelliJ.
- **Language Support for Java(TM) by Red Hat**, soporte del lenguaje.
- **Debugger for Java**, depuración.
- **Test Runner for Java**, ejecución de tests.
- **Maven for Java**, proyectos Maven.
- **Project Manager for Java**, vista de proyectos y dependencias.

El **Extension Pack for Java** agrupa lenguaje, depurador, tests, Maven y Project Manager. Si lo instalas, no hace falta repetir esas cinco por separado. La de atajos de IntelliJ se instala aparte.

Cuando Cursor pida el JDK, selecciona el JDK 25 de `JAVA_HOME`. Si hace falta fijarlo a mano, en ajustes de la extensión de Java indica esa misma ruta (`java.jdt.ls.java.home` o el runtime de Java 25).

## 4. Proyecto inicial en Spring Initializr

El esqueleto se generó en [start.spring.io](https://start.spring.io) con esta configuración:

| Campo | Valor |
| --- | --- |
| Project | Maven |
| Language | Java |
| Spring Boot | 4.1.2 |
| Group | `com.edu` |
| Artifact | `parking-api` |
| Name | `parking-api` |
| Package name | `com.edu.parking_api` |
| Packaging | Jar |
| Java | 25 |

Dependencias:

- Spring Web
- Spring Data JPA
- Validation
- PostgreSQL Driver
- Spring Boot DevTools
- Flyway (`flyway-core` y `flyway-database-postgresql`), agregada después en el `pom.xml`

Descarga el ZIP, descomprímelo y abre esa carpeta en Cursor (**File → Open Folder**).

## 5. Configuración dentro de Cursor

### Variables de entorno (`.env`)

En la raíz del proyecto crea `.env`. Docker Compose lo lee solo. Spring Boot no: hay que exportarlo en la terminal antes de arrancar la API.

```properties
POSTGRES_DB=parking_db
POSTGRES_USER=parking_user
POSTGRES_PASSWORD=tu_contraseña
DB_PASSWORD=tu_contraseña
JWT_SECRET=una_clave_de_al_menos_32_caracteres
```

`POSTGRES_PASSWORD` es la clave del contenedor. `DB_PASSWORD` es la que usa la aplicación. Deben ser la misma. `JWT_SECRET` firma los tokens y debe tener al menos 32 caracteres; sin ella la API no arranca. `.env` está en `.gitignore` y no se sube al repositorio.

### Docker

Hace falta [Docker Desktop](https://www.docker.com/products/docker-desktop/) en ejecución. `docker-compose.yml` levanta PostgreSQL 17:

- Contenedor: `parking-postgres`
- Imagen: `postgres:17-alpine`
- Puerto del host: `5433` (dentro del contenedor sigue siendo `5432`)
- Volumen: `parking_data`
- Base, usuario y contraseña: los de `.env`

### `application.properties`

`src/main/resources/application.properties` conecta la API a esa base y publica el servidor en el puerto 8080:

```properties
spring.application.name=parking-api

spring.datasource.url=jdbc:postgresql://localhost:5433/${POSTGRES_DB}
spring.datasource.username=${POSTGRES_USER}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Flyway
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration

server.port=8080

# JWT
app.jwt.secret=${JWT_SECRET}
app.jwt.expiration-minutes=15
app.jwt.refresh-expiration-days=14
```

`ddl-auto=validate` solo comprueba que las entidades coincidan con las tablas. Quien crea y cambia el esquema es Flyway. El puerto `5433` tiene que coincidir con el mapeo de `docker-compose.yml`.

## 6. Esquema de la base con Flyway

En `application.properties`, `spring.jpa.hibernate.ddl-auto` pasa de `update` a `validate`. El esquema deja de depender de Hibernate y pasa a Flyway.

### Por qué hacemos este cambio

- **`update`:** Hibernate intenta modificar la estructura de la base de datos automáticamente, a partir de las entidades Java.
- **`validate`:** Hibernate solamente comprueba que las entidades coincidan con las tablas existentes. Si no coinciden, la API no arranca.
- **Flyway:** crea y modifica las tablas mediante archivos SQL versionados en `db/migration`.

Si se dejara `update` junto con Flyway, los dos intentarían tocar el mismo esquema: Flyway con los `.sql` e Hibernate por su cuenta. Con `validate`, solo Flyway cambia las tablas.

### Estructura del proyecto

Cada módulo (`auth`, `users`, `companies`, `members`, `parkings`, `spaces`, `schedules`, `vehicles`, `customers`, `reservations`) tiene las mismas capas:

```text
presentation    controllers y DTOs de entrada/salida (validación con Bean Validation)
application     casos de uso y comandos
domain          modelos, puertos (repositorios) y excepciones; sin dependencias de Spring
infrastructure  entidades JPA, repositorios Spring Data, mappers y adapters
```

```bash
Controller → XxxUseCase → XxxRepository (puerto)
                               ↑
                   XxxRepositoryAdapter → XxxJpaRepository → BD
```

Todas las rutas llevan el prefijo `/api/v1`, que se define una sola vez en `WebConfig`; los controllers no lo repiten.

### Carpetas

Dentro de `src/main/resources/`:

1. Clic derecho → **New Folder** → `db`.
2. Clic derecho sobre `db` → **New Folder** → `migration`.
3. Clic derecho sobre `migration` → **New File** → `V1__create_initial_schema.sql`.

```text
src/
└── main/
    └── resources/
        ├── application.properties
        └── db/
            └── migration/
                └── V1__create_initial_schema.sql
```

`spring.flyway.locations=classpath:db/migration` apunta a esa carpeta.

### Nombre del archivo

`V1__create_initial_schema.sql` se lee así:

- `V1`: versión 1 de la migración.
- `__`: dos guiones bajos. Separan la versión de la descripción. Con uno solo, Flyway no reconoce el archivo.
- `create_initial_schema`: qué hace esa versión.
- `.sql`: instrucciones SQL.

Cuando la estructura cambie, se agrega una versión nueva. Una migración ya ejecutada no se modifica.

Migraciones actuales:

```text
migration/
├── V1__create_initial_schema.sql        usuarios, empresas, roles y membresías
├── V2__create_refresh_tokens.sql        sesiones con refresh token
├── V3__add_platform_owner_to_users.sql  owner de la plataforma
├── V4__create_permissions.sql           permisos por rol y roles privilegiados
├── V5__create_parking_permissions.sql   permisos de estacionamientos (PARKINGS_*)
├── V6__create_parking_space_permissions.sql  permisos de espacios (SPACES_*)
├── V7__schedule_ranges_and_exceptions.sql    varios tramos por día y excepciones por fecha
├── V8__create_schedule_permissions.sql       permisos de horarios (SCHEDULES_*)
├── V9__parking_pricing.sql                   moneda y paquete nocturno por estacionamiento
├── V10__customers_and_vehicle_owners.sql     clientes de mostrador y dueño del vehículo (usuario o cliente)
├── V11__reservation_lifecycle_and_payment.sql  cliente de la reserva, IN_PROGRESS, pago, tarifas congeladas y bloqueo optimista
├── V12__create_customer_and_reservation_permissions.sql  permisos CUSTOMERS_* y RESERVATIONS_*
└── V13__create_company_view_permission.sql   permiso COMPANY_VIEW (consultar los datos de la propia empresa)
```

La siguiente migración será `V13__...sql`.

`V1__create_initial_schema.sql` tiene que llevar el `CREATE` del esquema inicial antes del primer arranque con Flyway. Si la API arranca con ese archivo vacío, Flyway lo marca como aplicado. El SQL ya no puede entrar en `V1`: iría en `V2__...sql`.

### Qué hace al arrancar

1. Busca los `.sql` en `db/migration`.
2. Compara con lo ya registrado.
3. Ejecuta solo las versiones pendientes, en orden.
4. Anota cada una en `flyway_schema_history` (versión, descripción, checksum y si terminó bien).

Las tablas no se crean a mano en PostgreSQL.

### Dependencia en `pom.xml`

Antes de arrancar con Flyway hace falta declararlo. Con Spring Boot 4 y PostgreSQL van los dos módulos. La versión la resuelve el parent del `pom.xml`:

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

`flyway-core` es el motor. `flyway-database-postgresql` es el soporte de PostgreSQL. Sin ese segundo módulo, Flyway no reconoce la base.

## 7. Arrancar el proyecto

Cada vez que vayas a trabajar, en la raíz del proyecto (`parking-api`):

1. Abre Docker Desktop y espera a que esté en marcha.
2. Levanta PostgreSQL:

```bash
docker compose up -d
```

3. En Git Bash, carga `.env` y arranca Spring Boot. `set -a` exporta las variables al hacer `source`; `set +a` vuelve a dejar de exportar todo lo que se defina después.

```bash
set -a
source .env
set +a
./mvnw spring-boot:run
```

4. Comprueba la API:

[http://localhost:8080/api/v1/health](http://localhost:8080/api/v1/health)

La respuesta esperada es: `Los datos de la API están funcionando correctamente`.

Para detener la API, pulsa `Ctrl+C` en esa terminal. Para detener la base:

```bash
docker compose down
```

`docker compose down` no borra los datos: siguen en el volumen `parking_data`.

### Para qué sirve `./mvnw clean compile`

```bash
./mvnw clean compile
```

Comprueba que el proyecto compila. No arranca la API ni levanta PostgreSQL.

- `./mvnw` es el Maven incluido en el proyecto. No hace falta tener Maven instalado en Windows.
- `clean` borra la carpeta `target/`, donde quedó la compilación anterior.
- `compile` vuelve a copiar `src/main/resources` y compila `src/main/java` dentro de `target/classes`.

Sirve después de cambiar código, `application.properties` o el `pom.xml` (por ejemplo, al agregar Flyway). Si termina en `BUILD SUCCESS`, el código compila. Para ejecutar la API sigue haciendo falta `./mvnw spring-boot:run`, con Docker y el `.env` cargado.

## 8. API

Prefijo `/api/v1`. Salvo los públicos, todos los endpoints exigen `Authorization: Bearer <token>`.

| Método | Ruta | Quién puede |
| --- | --- | --- |
| GET | `/health` | Público |
| POST | `/users` | Público (registro) |
| POST | `/auth/login`, `/auth/refresh`, `/auth/logout` | Público |
| GET | `/auth/me` | Usuario autenticado |
| GET | `/auth/me/companies` | Usuario autenticado: sus empresas, rol y permisos |
| GET | `/roles` | Usuario autenticado: roles y sus permisos |
| GET | `/permissions` | Owner de plataforma: catálogo de permisos asignables |
| PUT | `/roles/{roleId}/permissions` | Owner de plataforma: reemplaza los permisos del rol, cuerpo `{ "permissions": ["PARKINGS_VIEW"] }`; aplica a todas las empresas |
| POST | `/companies` | Owner de plataforma |
| GET | `/companies` | Owner de plataforma |
| GET | `/companies/{id}` | Owner de plataforma, o permiso `COMPANY_VIEW` en esa empresa |
| PUT | `/companies/{id}` | Owner de plataforma |
| POST | `/companies/{id}/deactivate` | Owner de plataforma |
| GET | `/companies/{companyId}/members` | Permiso `MEMBERS_VIEW` |
| POST | `/companies/{companyId}/members` | Permiso `MEMBERS_ADD` |
| PATCH | `/companies/{companyId}/members/{userId}` | Permiso `MEMBERS_CHANGE_ROLE` |
| DELETE | `/companies/{companyId}/members/{userId}` | Permiso `MEMBERS_REMOVE` |
| POST | `/companies/{companyId}/users` | Permiso `MEMBERS_ADD` (roles privilegiados, además `MEMBERS_MANAGE_PRIVILEGED`): crea la cuenta y la asigna a la empresa en una transacción |
| POST | `/companies/{companyId}/parkings` | Permiso `PARKINGS_CREATE` (empresa activa) |
| GET | `/companies/{companyId}/parkings` | Permiso `PARKINGS_VIEW`; filtro opcional `?status=ACTIVE\|INACTIVE` |
| GET | `/companies/{companyId}/parkings/{parkingId}` | Permiso `PARKINGS_VIEW` |
| PUT | `/companies/{companyId}/parkings/{parkingId}` | Permiso `PARKINGS_UPDATE` (empresa activa) |
| POST | `/companies/{companyId}/parkings/{parkingId}/deactivate` | Permiso `PARKINGS_CHANGE_STATUS` |
| POST | `/companies/{companyId}/parkings/{parkingId}/activate` | Permiso `PARKINGS_CHANGE_STATUS` (empresa activa) |
| POST | `/companies/{companyId}/parkings/{parkingId}/spaces` | Permiso `SPACES_CREATE` (empresa y estacionamiento activos) |
| GET | `/companies/{companyId}/parkings/{parkingId}/spaces` | Permiso `SPACES_VIEW`; filtros opcionales `?status=AVAILABLE\|MAINTENANCE\|INACTIVE` y `?spaceType=CAR\|MOTORCYCLE\|SUV\|BICYCLE` |
| GET | `/companies/{companyId}/parkings/{parkingId}/spaces/{spaceId}` | Permiso `SPACES_VIEW` |
| PUT | `/companies/{companyId}/parkings/{parkingId}/spaces/{spaceId}` | Permiso `SPACES_UPDATE` (empresa activa); no cambia el estado |
| PATCH | `/companies/{companyId}/parkings/{parkingId}/spaces/{spaceId}/status` | Permiso `SPACES_CHANGE_STATUS`; cuerpo `{ "status": "MAINTENANCE" }` |
| GET | `/companies/{companyId}/parkings/{parkingId}/schedule` | Permiso `SCHEDULES_VIEW`: horario semanal (siete días) |
| PUT | `/companies/{companyId}/parkings/{parkingId}/schedule` | Permiso `SCHEDULES_UPDATE` (empresa activa): reemplaza la semana completa |
| GET | `/companies/{companyId}/parkings/{parkingId}/schedule/exceptions` | Permiso `SCHEDULES_VIEW`; filtros opcionales `?from=YYYY-MM-DD&to=YYYY-MM-DD` |
| PUT | `/companies/{companyId}/parkings/{parkingId}/schedule/exceptions/{date}` | Permiso `SCHEDULES_UPDATE` (empresa activa): crea o reemplaza la excepción de esa fecha |
| DELETE | `/companies/{companyId}/parkings/{parkingId}/schedule/exceptions/{date}` | Permiso `SCHEDULES_UPDATE` (empresa activa): 204, o 404 si no había excepción |
| GET | `/companies/{companyId}/parkings/{parkingId}/schedule/operating?from=...&to=...` | Permiso `SCHEDULES_VIEW`: ¿opera de forma continua en el intervalo? |
| PUT | `/companies/{companyId}/parkings/{parkingId}/pricing` | Permiso `PARKINGS_UPDATE` (empresa activa): moneda y paquete nocturno |
| POST, GET | `/vehicles` | Usuario autenticado: registra y lista sus vehículos |
| GET, PUT, DELETE | `/vehicles/{vehicleId}` | Usuario autenticado, solo sus vehículos (el DELETE da 409 si tuvo reservas) |
| GET | `/parkings/{parkingId}/availability?from=...&to=...&spaceType=...` | Usuario autenticado: plazas libres y si el estacionamiento opera en el intervalo |
| POST, GET | `/reservations` | Usuario autenticado: reserva de autoservicio y su historial; filtros `status`, `parkingId`, `from`, `to`, `page`, `size` |
| GET | `/reservations/{reservationId}` | Usuario autenticado, solo las suyas |
| POST | `/reservations/{reservationId}/cancel` | Usuario autenticado, solo las suyas, antes de que empiece la reserva |
| POST | `/companies/{companyId}/customers` | Permiso `CUSTOMERS_CREATE`; admite `vehicle` opcional |
| GET | `/companies/{companyId}/customers` | Permiso `CUSTOMERS_VIEW`; búsqueda por `documentType` + `documentNumber` o por `licensePlate`; `page`, `size` |
| GET | `/companies/{companyId}/customers/{customerId}` | Permiso `CUSTOMERS_VIEW`: cliente y sus vehículos |
| PUT | `/companies/{companyId}/customers/{customerId}` | Permiso `CUSTOMERS_UPDATE` |
| POST | `/companies/{companyId}/customers/{customerId}/vehicles` | Permiso `CUSTOMERS_CREATE`: registra un vehículo a nombre del cliente |
| POST | `/companies/{companyId}/reservations` | Permiso `RESERVATIONS_CREATE`: reserva o ingreso en mostrador |
| GET | `/companies/{companyId}/reservations`, `/{reservationId}` | Permiso `RESERVATIONS_VIEW`; filtros `status`, `parkingId`, `from`, `to`, `page`, `size` |
| POST | `/companies/{companyId}/reservations/{reservationId}/check-in`, `/check-out`, `/no-show` | Permiso `RESERVATIONS_CHECK_IN_OUT` |
| POST | `/companies/{companyId}/reservations/{reservationId}/payments` | Permiso `RESERVATIONS_REGISTER_PAYMENT` |
| POST | `/companies/{companyId}/reservations/{reservationId}/cancel` | Permiso `RESERVATIONS_CANCEL` |

El login devuelve un access token de 15 minutos y un refresh token de 14 días, que se guarda hasheado y se puede revocar.

### Owner de plataforma

Es el único usuario que administra todas las empresas (`users.is_platform_owner`). Solo puede existir uno y **no se asigna desde la API**: se promueve a un usuario ya registrado con SQL.

```bash
docker exec -it parking-postgres psql -U parking_user -d parking_db \
  -c "UPDATE users SET is_platform_owner = TRUE WHERE email = 'correo@ejemplo.com';"
```

### Roles y permisos de empresa

Los roles (`OWNER`, `ADMIN`, `EMPLOYEE`) y lo que puede hacer cada uno viven en la base (`roles`, `permissions`, `role_permissions`), no en el código. Cambiar un permiso es un `INSERT` o `DELETE` en `role_permissions`, o `PUT /roles/{roleId}/permissions` (solo el owner de plataforma, es lo que usa la pantalla "Roles y permisos"), y se aplica sin reiniciar. El catálogo de permisos lo definen las migraciones, porque cada código lo comprueba el código de la API.

| Rol | Permisos de miembros | Permisos de estacionamientos | Permisos de espacios | Permisos de horarios |
| --- | --- | --- | --- | --- |
| `ADMIN` | `MEMBERS_VIEW`, `MEMBERS_ADD`, `MEMBERS_CHANGE_ROLE`, `MEMBERS_REMOVE` | `PARKINGS_VIEW`, `PARKINGS_CREATE`, `PARKINGS_UPDATE`, `PARKINGS_CHANGE_STATUS` | `SPACES_VIEW`, `SPACES_CREATE`, `SPACES_UPDATE`, `SPACES_CHANGE_STATUS` | `SCHEDULES_VIEW`, `SCHEDULES_UPDATE` |
| `OWNER` | Ninguno por defecto | Ninguno por defecto | Ninguno por defecto | Ninguno por defecto |
| `EMPLOYEE` | Ninguno | `PARKINGS_VIEW` | `SPACES_VIEW` | `SCHEDULES_VIEW` |

| Rol | Permisos de clientes | Permisos de reservas |
| --- | --- | --- |
| `ADMIN` | `CUSTOMERS_VIEW`, `CUSTOMERS_CREATE`, `CUSTOMERS_UPDATE` | `RESERVATIONS_VIEW`, `RESERVATIONS_CREATE`, `RESERVATIONS_CHECK_IN_OUT`, `RESERVATIONS_REGISTER_PAYMENT`, `RESERVATIONS_CANCEL` |
| `OWNER` | Ninguno por defecto | Ninguno por defecto |
| `EMPLOYEE` | `CUSTOMERS_VIEW`, `CUSTOMERS_CREATE` | `RESERVATIONS_VIEW`, `RESERVATIONS_CREATE`, `RESERVATIONS_CHECK_IN_OUT`, `RESERVATIONS_REGISTER_PAYMENT` (sin cancelar) |

- Los roles privilegiados (`OWNER`) solo los gestiona quien tenga `MEMBERS_MANAGE_PRIVILEGED`; hoy nadie lo tiene salvo el owner de plataforma, que no necesita permisos.
- Nadie puede modificar ni retirar su propia membresía (403).
- Un usuario puede pertenecer a varias empresas con roles distintos.

### Espacios (`parking_spaces`)

- **Unicidad:** el `code` es único dentro de cada estacionamiento (`UNIQUE (parking_id, code)`). El código se guarda sin espacios en los extremos y en mayúsculas, así que `a-01` y ` A-01 ` son el mismo código. El mismo código puede repetirse en otro estacionamiento. Duplicado: 409.
- **Validaciones:** `spaceType` obligatorio (`CAR`, `MOTORCYCLE`, `SUV`, `BICYCLE`); al menos una tarifa (`hourlyRate` o `dailyRate`), sin negativos y con hasta 2 decimales.
- **Estado administrativo (`status`):** `AVAILABLE`, `MAINTENANCE` o `INACTIVE`. Lo decide el administrador y se cambia solo con `PATCH .../status`; el `PUT` nunca lo modifica. `AVAILABLE` significa "habilitada para recibir reservas", no "libre ahora".
- **Disponibilidad:** no es un campo del espacio. Se calcula a partir de `reservations` (`PENDING`, `CONFIRMED` e `IN_PROGRESS` que se solapen con el rango pedido) y solo para plazas `AVAILABLE`; el estado de la plaza nunca lo sustituye. Ver "Reservas".
- Los espacios no se borran: se ponen en `INACTIVE` para conservar el historial de reservas.

### Horarios (`parking_schedules` y `parking_schedule_exceptions`)

**Convenciones**

- **`dayOfWeek`:** ISO, de `1` (lunes) a `7` (domingo), igual que `java.time.DayOfWeek`.
- **Tramo:** `opensAt`, `closesAt` y `closesNextDay`, en formato `HH:mm` y en la **hora local del estacionamiento** (su `timezone`). Abre en `opensAt` y cierra en `closesAt`.
  - `closesNextDay = false`: `opensAt < closesAt`.
  - `closesNextDay = true`: el cierre cae al día siguiente y `closesAt <= opensAt`. `22:00 -> 04:00` es nocturno; `00:00 -> 00:00` equivale a 24 horas.
- **Un tramo pertenece al día en que abre.** El tramo del viernes `22:00 -> 04:00` termina el sábado, pero es del viernes.
- **Varios tramos por día** (turno partido): `08:00-12:00` y `14:00-20:00` son dos tramos del mismo día. Los tramos no pueden solaparse, contando el desborde nocturno al día siguiente y la vuelta domingo a lunes; que solo se toquen (`08-12` y `12-20`) está permitido.
- **`closed`:** marca un día cerrado de forma explícita, sin tramos. Un día abierto necesita al menos un tramo.
- **Día que no se envía:** queda cerrado. El `PUT` reemplaza la semana completa.
- **Sin ningún horario** (`configured = false`): el estacionamiento no opera, motivo `SCHEDULE_NOT_CONFIGURED`.

**Excepciones por fecha** (feriados y cierres puntuales)

- `PUT .../schedule/exceptions/2026-12-24` con `{ "closed": true, "reason": "Nochebuena" }` cierra esa fecha; con `{ "closed": false, "ranges": [...] }` le da un horario propio.
- La excepción **reemplaza los tramos que abren ese día**. No altera lo que arrastra el día anterior: para cortar el tramo nocturno del viernes que termina el sábado, la excepción va en el viernes.
- Es idempotente, y `DELETE` la elimina para que ese día vuelva a regirse por el horario semanal.

**¿Opera en el intervalo?**

`GET .../schedule/operating?from=2026-12-24T08:00:00-05:00&to=2026-12-24T12:00:00-05:00` (los instantes llevan offset o `Z`; un `+` en la URL va como `%2B`). El intervalo es `[from, to)` y no puede pasar de 31 días.

```json
{ "operating": false, "reason": "OUTSIDE_HOURS", "timezone": "America/Lima",
  "from": "2026-12-24T13:00:00Z", "to": "2026-12-24T17:00:00Z" }
```

- **Opera** solo si el intervalo completo cae dentro de horas abiertas, de forma continua. `from` puede ser la hora de apertura y `to` la de cierre. Un intervalo que cruza el hueco entre dos tramos no opera; tramos pegados o un nocturno que enlaza con el tramo del día siguiente cuentan como continuos.
- **Zona horaria:** los instantes se convierten a la zona del estacionamiento, así que el mismo intervalo da respuestas distintas según la cochera (13:00Z a 15:00Z son 08:00 a 10:00 en Lima y 14:00 a 16:00 en Madrid). Los cambios de hora (DST) se respetan.
- **Motivos** (`reason`, `null` si opera): `PARKING_INACTIVE`, `SCHEDULE_NOT_CONFIGURED`, `CLOSED_BY_EXCEPTION`, `CLOSED_DAY` y `OUTSIDE_HOURS`.
- Esta consulta solo responde por el horario. No mira el estado de las plazas ni las reservas.

### Vehículos y clientes

- **Placa:** se normaliza (mayúsculas, sin espacios ni guiones) y debe tener de 5 a 10 letras o dígitos. Una placa pertenece a un solo usuario en toda la plataforma (`409` si ya está registrada).
- **Dueño del vehículo:** exactamente uno entre un usuario (`user_id`) y un cliente de mostrador (`customer_id` + `company_id`). Un cliente no puede repetir placa dentro de su empresa.
- **Borrado:** un vehículo con cualquier reserva (de cualquier estado) no se borra: `409`.
- **Clientes (`customers`):** son por empresa. Documento `DNI` (8 dígitos), `CE` (9 a 12 caracteres) o `PASSPORT` (6 a 12); único por empresa y tipo. El operador los busca por documento o por placa y, si no existen, se dan de alta junto con su vehículo al crear la reserva de mostrador.
- **Ámbito:** una reserva, cliente o vehículo de otra empresa o usuario responde `404`, no `403`. Los datos del cliente solo salen en la vista de empresa; el usuario no ve datos de clientes.

### Tarifas

`PUT .../parkings/{parkingId}/pricing` define la moneda (ISO 4217, por defecto `PEN`) y un paquete nocturno opcional: `{ "currency": "PEN", "nightPackage": { "rate": 5.00, "startsAt": "20:00", "endsAt": "08:00" } }`. Las tarifas incluyen impuestos y la hora es la local del estacionamiento.

- **`HOURLY`:** bloques de 60 minutos, redondeando hacia arriba, a la tarifa por hora de la plaza.
- **Paquete nocturno:** las horas que caen dentro de la ventana de cada noche cuestan, como máximo, la tarifa del paquete; lo que queda fuera se cobra por hora.
- **`DAILY`:** bloques de 24 horas redondeando hacia arriba, con la tarifa diaria de la plaza. Máximo 366 días.
- **Importe congelado:** al crear la reserva se guardan el total y las tarifas (moneda, tarifa, paquete nocturno y zona horaria). Cambiar las tarifas después no altera reservas existentes.

### Reservas

**Estados**

```text
PENDING     -> CONFIRMED | CANCELLED              (reservado; ningún flujo actual crea PENDING)
CONFIRMED   -> IN_PROGRESS (ingreso) | CANCELLED | NO_SHOW (después del inicio)
IN_PROGRESS -> COMPLETED (salida)
COMPLETED, CANCELLED y NO_SHOW son terminales
```

- **Bloquean la plaza:** `PENDING`, `CONFIRMED` e `IN_PROGRESS`. Una restricción de exclusión en PostgreSQL (`reservations_no_overlapping_active`) impide solapes aunque lleguen dos peticiones a la vez; el perdedor recibe `409`. El solape se define como `inicio_existente < fin_pedido AND fin_existente > inicio_pedido`, así que dos reservas pueden tocarse en un extremo.
- **Autoservicio** (`POST /reservations`): el usuario elige estacionamiento, plaza, su vehículo, tipo e intervalo. El servidor calcula el total; la reserva nace `CONFIRMED`. El estacionamiento debe operar en todo el intervalo y la plaza estar `AVAILABLE` y ser del tipo del vehículo.
- **Mostrador** (`POST /companies/{companyId}/reservations`): el cliente es `customerId` o `newCustomer`; el vehículo es `vehicleId` (del cliente) o `newVehicle`. Con `checkInNow: true` el inicio es la hora actual y la reserva nace `IN_PROGRESS`; sin él, `startAt` es obligatorio y nace `CONFIRMED`.
- **Cliente de la reserva:** exactamente uno entre `user_id` y `customer_id`.
- **Cancelar:** el usuario, solo antes del inicio; un operador con `RESERVATIONS_CANCEL`, mientras no haya ingresado. Un `NO_SHOW` solo se marca pasado el inicio.
- **Salida (`check-out`):** si ocurre después del fin reservado, el total se recalcula hasta la hora real con las tarifas congeladas; si sale antes, el total no baja.
- **Pagos:** `paid_amount` se acumula con cada `POST .../payments` (`{ "amount": 10.00, "method": "CASH" }`; medios `CASH`, `CARD`, `TRANSFER`). No puede superar el saldo, no se admite en reservas canceladas o no presentadas, y se puede cobrar al ingreso (campo `payment` al crear) o a la salida. `paymentStatus` es `UNPAID`, `PARTIAL` o `PAID` y `balanceDue` es el saldo.
- **Concurrencia:** las transiciones usan bloqueo optimista (`version`); una modificación simultánea responde `409`.
- **Historial:** `GET /reservations` (usuario) y `GET /companies/{companyId}/reservations` (empresa) devuelven páginas ordenadas por inicio descendente. `size` se limita a 100 y `page` mínimo es 0. Filtrar por un estacionamiento ajeno responde `404`.

## 9. Pruebas

```bash
set -a; source .env; set +a
./mvnw test
```

Las pruebas unitarias no necesitan base de datos. `ParkingApiApplicationTests` arranca el contexto completo, por eso necesita Docker y el `.env` cargado. Los objetos de dominio de las pruebas salen de `src/test/.../support/Fixtures.java`.

## Referencias

- [Documentación de Apache Maven](https://maven.apache.org/guides/index.html)
- [Spring Boot Maven Plugin](https://docs.spring.io/spring-boot/4.1.2/maven-plugin)
- [Spring Web](https://docs.spring.io/spring-boot/4.1.2/reference/web/servlet.html)
- [Spring Data JPA](https://docs.spring.io/spring-boot/4.1.2/reference/data/sql.html#data.sql.jpa-and-spring-data)
- [Validation](https://docs.spring.io/spring-boot/4.1.2/reference/io/validation.html)
- [Spring Boot DevTools](https://docs.spring.io/spring-boot/4.1.2/reference/using/devtools.html)
- [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
- [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa/)
- [Flyway](https://documentation.red-gate.com/flyway)
