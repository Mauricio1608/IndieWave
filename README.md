# IndieWave 🎸

Radio híbrida en crema y granate. Pulsa **Escuchar radio** para sumarte a la rotación compartida. Al elegir un tema del catálogo, puedes pausarlo, avanzar por la onda o saltar de canción. **Volver al vivo** te lleva al punto actual de la radio.

## Arrancar en VS Code

Necesitas JDK 21, Maven 3.9 y Node.js 22 o 24 con npm. Abre la carpeta que contiene `backend` y `frontend` en VS Code y usa una terminal para cada proyecto.

**Terminal 1 · API**. Desde la raíz del proyecto ejecuta

```sh
cd backend
mvn spring-boot:run
```

**Terminal 2 · Web**. Desde la raíz del proyecto ejecuta

```sh
cd frontend
npm ci
npm run dev -- --hostname 127.0.0.1
```

Abre [localhost en el puerto 3000](http://127.0.0.1:3000). Con una base vacía, el servidor genera tres instrumentales originales para probar la reproducción. Abre dos pestañas y pulsa **Escuchar radio** en ambas para comprobar la sincronización.

## Subir tus canciones

Para probar la subida con el formulario de la web actual en tu computadora, define `ADMIN_KEY` en la terminal del backend. Si Spring ya está ejecutándose, detenlo con Ctrl+C. En PowerShell puedes generar y copiar una clave temporal con

```powershell
$env:ADMIN_KEY = [guid]::NewGuid().ToString("N")
$env:ADMIN_KEY | Set-Clipboard
mvn spring-boot:run
```

En Bash puedes usar `export ADMIN_KEY="$(openssl rand -hex 24)"`. Mantenla privada. Esta opción está disponible únicamente fuera del perfil `prod`.

1. Abre **Subir MP3** y elige un archivo de hasta 16 MB y entre 1 segundo y 1 hora que tengas permiso de compartir.
2. Introduce título, artista y clave. Pulsa **Añadir a la radio**.
3. El tema aparece en el catálogo y se agrega al final de la rotación. Las pistas se repiten en orden de subida.

Los audios se guardan en `backend/data/audio` y los metadatos en una base H2 local dentro de `backend/data`. Haz copia de ambos. Git ignora estos datos. Para empezar sin pistas de prueba define `RADIO_DEMOS=false` antes de inicializar una base vacía.

## Administrador con JWT

La escucha y el catálogo son públicos. Configura `ADMIN_USERNAME`, `ADMIN_PASSWORD` y `JWT_SECRET` en el backend para habilitar la cuenta que publica música. Genera `JWT_SECRET` con `openssl rand -base64 32` o `node -p "require('crypto').randomBytes(32).toString('base64')"` y guárdalo en las variables de entorno del servidor. Mantén estas credenciales fuera de Git y del frontend.

1. Envía un `POST /api/auth/login` con `Content-Type: application/json` y los campos `username` y `password`.
2. Usa el campo `token` de la respuesta como cabecera `Authorization: Bearer <token>` durante la siguiente hora.
3. Envía `POST /api/canciones` como `multipart/form-data` con `titulo`, `artista` y `archivo`.

## PostgreSQL y despliegue

Para conectar PostgreSQL, crea una base y define estas variables en el entorno del backend. Flyway crea o actualiza el esquema al arrancar, y Hibernate comprueba que coincida con las entidades.

| Variable | Valor |
| --- | --- |
| DB_URL | `jdbc:postgresql://localhost:5432/indiewave` |
| DB_USER | Usuario con permisos en esa base |
| DB_PASSWORD | Contraseña de ese usuario |
| AUDIO_DIR | Carpeta donde se guardan los audios de esa base |

Una base PostgreSQL nueva empieza con su propio catálogo. Los registros de H2 y los audios existentes se trasladan por separado si quieres conservarlos en PostgreSQL.

Para desplegar el backend usa `SPRING_PROFILES_ACTIVE=prod`, las variables de PostgreSQL y la configuración del administrador. Define `CORS_ORIGINS` con la URL exacta de la web si estará en otro origen. Se pueden indicar varios orígenes separados por comas. El perfil `prod` escucha en `0.0.0.0`, usa `PORT` si la plataforma lo define y deshabilita las pistas de prueba y `X-Admin-Key`.

El almacenamiento actual guarda MP3 en el disco del servidor. Usa un volumen persistente para `AUDIO_DIR`. Para un alojamiento con disco temporal, conecta primero un almacenamiento de objetos mediante `IAlmacenAudio`.

## Arquitectura

El frontend Next.js con TypeScript reenvía `/api` al servidor Spring Boot en el puerto 8080. El código del backend se encuentra en `backend/src/main/java/pe/indiewave`.

| Paquete | Responsabilidad |
| --- | --- |
| `controllers` y `dtos` | Recibir las peticiones HTTP y definir los datos de entrada y salida |
| `servicesinterfaces` y `servicesimplements` | Consultar el catálogo, validar y guardar audio y calcular la programación |
| `repositories` y `entities` | Acceder al catálogo y al estado de la radio mediante Spring Data JPA |
| `securities` y `configs` | Autenticar al administrador, aplicar permisos y configurar CORS y el arranque |

| Ruta | Función |
| --- | --- |
| GET /api/radio | Canción y posición actual en milisegundos |
| GET /api/canciones | Catálogo en orden de rotación |
| GET /api/canciones/{id}/audio | Audio con solicitudes HTTP Range |
| POST /api/auth/login | Inicio de sesión del administrador y emisión del JWT |
| POST /api/canciones | Carga de MP3 reservada al administrador |

La radio calcula la posición con la hora actual y el inicio del ciclo guardado en la base de datos. El ciclo sigue avanzando durante un reinicio. Añadir una canción al final de la rotación conserva la posición de los oyentes. Los navegadores vuelven a sincronizarse periódicamente.

## Verificación

- En `backend` ejecuta `mvn test` para comprobar la rotación, el audio parcial, la autenticación y los permisos de carga.
- En `frontend` ejecuta `npm run build` y `npm run check` para verificar la compilación y los tipos.

La biblioteca personal será el siguiente paso para que cada oyente pueda guardar canciones del catálogo.
