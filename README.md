# permission-service

Guarda quién puede hacer qué con cada snippet (`OWNER` o `READ`) y busca usuarios en Auth0 para
compartir. Lo usa `snippet-service`.

Es un servicio interno: no se expone por nginx y no valida el JWT. Quien autentica es `snippet-service`,
que le pasa el `userId`.

## Endpoints

El contrato está en `snippet-searcher-infra/docs/contracts.md`.

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/permissions` | Da un permiso; si ya existe, no hace nada |
| GET | `/permissions/check?userId=&snippetId=` | Rol del usuario; `404` si no tiene |
| GET | `/permissions/snippets?userId=&relation=` | Snippets accesibles (`OWNED`, `SHARED`, `ALL`) |
| DELETE | `/permissions/snippets/{snippetId}` | Borra los permisos de un snippet |
| GET | `/users?search=` | Busca usuarios por email |
| GET | `/users?ids=a,b` | Los datos de esos usuarios; se recuerdan una hora en memoria |

Los errores tienen el formato `{ "message": "..." }`: `400` si el pedido está mal armado, `503` si Auth0 no
responde y `500` si la falla es nuestra.

## Correrlo

Con el resto de la plataforma, desde `snippet-searcher-infra`:

```sh
docker compose -f docker-compose.dev.yml up --build
```

Queda en `http://localhost:8081`.

## Configuración

| Variable | Para qué |
|---|---|
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | Base PostgreSQL |
| `AUTH0_DOMAIN` | Tenant de Auth0 |
| `AUTH0_MGMT_CLIENT_ID`, `AUTH0_MGMT_CLIENT_SECRET` | Aplicación con acceso a la Management API |

## Base de datos

Las tablas las crea Flyway al arrancar, con los archivos de `src/main/resources/db/migration`. Para
cambiarlas se agrega un archivo nuevo (`V2__lo_que_cambia.sql`). **Nunca se modifica uno que ya está en
`dev`**: Flyway no deja arrancar el servicio si detecta que cambió.

## Desarrollo

```sh
./gradlew spotlessApply   # formato
./gradlew check           # tests, estilo, SpotBugs y cobertura (mínimo 80 %)
./gradlew installGitHooks # revisa formato, estilo y tests antes de cada commit
```

Los tests de los endpoints son carpetas en `src/test/resources/cases`, con un `input.json` (los pedidos) y
un `expected.json` (las respuestas). Para agregar un caso alcanza con crear la carpeta.

`MigrationsTest` necesita Docker: si está apagado se saltea, y en el CI corre siempre.