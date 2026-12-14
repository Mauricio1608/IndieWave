# IndieWave 🎸

Radio híbrida en crema y granate. Pulsa **Escuchar radio** para sumarte a la rotación compartida. Al elegir un tema del catálogo, puedes pausarlo, avanzar por la onda o saltar de canción. **Volver al vivo** te lleva al punto actual de la radio.

## Arrancar en VS Code

Necesitas JDK 21, Maven 3.9 y Node.js 22 o 24 con npm. Si ya tienes esta rama abierta, pasa directamente a las dos terminales. Para obtener una copia nueva en una carpeta independiente usa

```sh
git clone -b feature/radio-hibrida https://github.com/Mauricio1608/IndieWave.git IndieWave-radio
cd IndieWave-radio
code .
```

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

Define la variable de entorno `ADMIN_KEY` en la primera terminal antes de arrancar Spring Boot. Si ya está ejecutándose, detenlo con Ctrl+C. Por ejemplo, en PowerShell puedes generar una clave temporal y verla con

```powershell
$env:ADMIN_KEY = [guid]::NewGuid().ToString("N")
$env:ADMIN_KEY
mvn spring-boot:run
```

En Bash puedes usar `export ADMIN_KEY="$(openssl rand -hex 24)"` y consultar la clave con `echo "$ADMIN_KEY"`. Mantenla privada. Sin clave, la escucha sigue activa y la carga está deshabilitada.

1. Abre **Subir MP3** y elige un archivo de hasta 16 MB y entre 1 segundo y 1 hora que tengas permiso de compartir.
2. Introduce título, artista y clave. Pulsa **Añadir a la radio**.
3. El tema aparece en el catálogo y se agrega al final de la rotación. Las pistas se repiten en orden de subida.

Los audios se guardan en `backend/data/audio` y los metadatos en una base H2 local dentro de `backend/data`. Haz copia de ambos. Git ignora estos datos. Para empezar sin pistas de prueba define `RADIO_DEMOS=false` antes de inicializar una base vacía.

## PostgreSQL

Para conectar una base PostgreSQL vacía, define estas variables en la terminal del backend antes de arrancarlo. Hibernate crea o actualiza las tablas en desarrollo.

| Variable | Valor |
| --- | --- |
| DB_URL | `jdbc:postgresql://localhost:5432/indiewave` |
| DB_USER | Usuario con permisos en esa base |
| DB_PASSWORD | Contraseña de ese usuario |
| AUDIO_DIR | Carpeta persistente para los audios de esa base |

Cambiar de base no migra los registros de H2. Para volver al modo local elimina las variables de esa terminal.

## Arquitectura

El frontend Next.js con TypeScript reenvía `/api` al servidor Spring Boot en el puerto 8080. La API usa controladores, DTOs, interfaces de servicio, implementaciones, repositorios Spring Data JPA y entidades.

| Ruta | Función |
| --- | --- |
| GET /api/radio | Canción y posición actual en milisegundos |
| GET /api/canciones | Catálogo en orden de rotación |
| GET /api/canciones/{id}/audio | Audio con solicitudes HTTP Range |
| POST /api/canciones | Multipart con archivo, titulo y artista. Requiere X-Admin-Key |

La radio calcula la posición con el reloj de una instancia del servidor y vuelve a sincronizar los navegadores periódicamente. Puede haber pequeñas diferencias por latencia. Al reiniciar el servidor la rotación empieza desde el primer tema. Esta primera versión está pensada para desarrollo local. Antes de abrirla a Internet, configura HTTPS, autenticación de administrador y límites de solicitudes.

## Verificación

- En `backend` ejecuta `mvn test` para comprobar la rotación, el audio parcial y los errores de carga.
- En `frontend` ejecuta `npm run build` y `npm run check` para verificar la compilación y los tipos.

Quedan para futuras versiones los favoritos, las estadísticas y las recomendaciones personalizadas.
