# Firma estable y actualizaciones dentro del juego

El centro de actualizaciones consulta la Release `android-prototype` del repositorio y busca el APK firmado `app-release.apk`. Antes de ofrecerlo, compara el `VersionCode` publicado con el de la instalación actual.

Android exige que una actualización de una aplicación instalada tenga el mismo certificado de firma. Por eso **no se debe usar el debug keystore efímero de GitHub Actions para las Releases**: cada runner puede generar una clave distinta y Android rechazaría la actualización.

> Nota: los valores de los GitHub Secrets son privados y no pueden leerse desde la API. La comprobación se realiza dentro de GitHub Actions: si el secreto `NACAR_KEYSTORE_BASE64` está disponible, el paso de detección habilita la preparación de la llave y la compilación firmada.

## Configuración única en GitHub

Crear una clave de carga privada una sola vez en un equipo seguro:

```bash
keytool -genkeypair -v \
  -keystore nacar-upload.jks \
  -alias nacar-upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Guardar una copia de respaldo de `nacar-upload.jks` fuera del repositorio. No subir el archivo al código fuente.

En GitHub, abrir **Settings → Secrets and variables → Actions → New repository secret** y crear:

| Secret | Valor |
|---|---|
| `NACAR_KEYSTORE_BASE64` | Contenido Base64 completo del archivo JKS |
| `NACAR_STORE_PASSWORD` | Contraseña del keystore |
| `NACAR_KEY_ALIAS` | `nacar-upload` |
| `NACAR_KEY_PASSWORD` | Contraseña de la clave |

En Windows PowerShell, obtener el Base64 con:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("nacar-upload.jks"))
```

En Linux/macOS:

```bash
base64 -w0 nacar-upload.jks
```

No compartir ni publicar el Base64 o las contraseñas. Perder esta clave impedirá publicar actualizaciones compatibles con las instalaciones existentes.

## Flujo automático

Cuando los cuatro secretos están configurados, GitHub Actions:

1. Restaura la clave desde el secreto Base64 en el runner temporal.
2. Ejecuta pruebas del motor, compila debug y ejecuta Android Lint.
3. Compila `app-release.apk` firmado con la clave persistente.
4. Publica el APK firmado en la Release `android-prototype`, junto con `Version` y `VersionCode`.
5. El centro de actualizaciones detecta el build, descarga el APK y abre el instalador oficial de Android.

Si la firma no está configurada, se compila y publica el artefacto debug para pruebas, pero no se actualiza la Release ni se ofrece una actualización dentro del juego.

## Primera migración

El primer APK de prueba fue firmado con la clave debug temporal del runner original, que no se conserva. Por tanto, la primera instalación que adopte la nueva firma estable requerirá desinstalar esa compilación anterior e instalar el primer APK firmado. Después de esa migración, las siguientes actualizaciones conservarán la misma firma y Android podrá instalarlas sobre la versión existente, sin borrar los datos de la aplicación.

El APK firmado de este flujo sigue siendo una versión de pruebas. Antes de distribuir el juego públicamente, se debe proteger y respaldar la clave de publicación con controles de acceso adecuados.
