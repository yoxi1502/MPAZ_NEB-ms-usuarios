# MPAZ_NEB-ms-usuarios

Cuentas del equipo pedagógico y login. Las contraseñas se guardan cifradas con BCrypt y nunca se devuelven.

Microservicio en **Spring Boot + JPA + H2**, puerto **8083**.

## Endpoints

| Método | Endpoint | Uso |
|---|---|---|
| POST | `/api/auth/login` | Login (200 / 401 / 403) |
| GET | `/api/usuarios` · `/api/usuarios/{id}` | Listar / ver cuentas |
| POST | `/api/usuarios` | Crear cuenta (201, 409 si el correo existe) |
| PUT | `/api/usuarios/{id}` | Editar alias, perfil, estado y clave |
| DELETE | `/api/usuarios/{id}` | Eliminar cuenta (204) |

Cuentas de prueba (se crean al encenderlo por primera vez): `asistente@mpaz.cl` / `Asistente123` y `utp@mpaz.cl` / `Docente123`.

## Cómo ejecutarlo

Requisito: Android Studio (trae el JDK en `jbr`). No hay que instalar Java ni bases de datos aparte.

```powershell
git clone https://github.com/yoxi1502/MPAZ_NEB-ms-usuarios.git
cd MPAZ_NEB-ms-usuarios
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat bootRun
```

Está listo cuando aparece `Started MsUsuariosApplication`. Base de datos: **H2 en archivo** (`data/`), así los datos no se pierden al apagarlo. Consola: `http://localhost:8083/h2-console` (JDBC URL `jdbc:h2:file:./data/usuarios`, usuario `sa`, sin contraseña).

## Pruebas

```powershell
.\gradlew.bat test
```

25 pruebas con JUnit 5, Mockito y MockMvc: servicio, controlador e integración (H2 en memoria).

## Estructura

```
src/main/java/com/mpazneb/usuarios/
├── controller/   recibe la petición y responde
├── service/      reglas de negocio
├── repository/   acceso a la base de datos (JPA)
├── model/        entidades y enums
├── dto/          lo que viaja en el JSON
├── mapper/       entidad <-> DTO
└── exception/    errores con su código HTTP
```

Parte del proyecto **MPAZ NEB** (DSY1105, Duoc UC · Equipo 2). App Android: [yoxi1502/MPAZ_NEB](https://github.com/yoxi1502/MPAZ_NEB). Solo usa datos ficticios.
