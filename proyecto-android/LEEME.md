# WebRX Mobile · proyecto Android (WebView)

Envoltorio nativo de la app web. La página está en `app/src/main/assets/index.html` y se carga
desde `file:///android_asset/`, por lo que **no hay bloqueo de contenido mixto**: funcionan receptores
`http://` (ws://) y `https://` (wss://) sin parches.

## Qué hace
- `MainActivity.kt`: WebView con JS, localStorage, audio sin gesto previo, depuración (solo en debug).
- `AudioService.kt`: servicio en primer plano (tipo mediaPlayback) con WakeLock + WifiLock y notificación
  con botón «Cerrar». Mantiene el audio y el WebSocket con la pantalla apagada.
- Botón Atrás = mandar a segundo plano (sigue sonando). «Cerrar» en la notificación = salir.
- Android 13+: pide permiso de notificaciones (si lo deniegas el servicio funciona igual, sin aviso visible).

## Compilar (Fusion)
Mismas versiones que Optimo: AGP 8.5.0, Kotlin 1.9.24, compileSdk/targetSdk 34, minSdk 26, JDK 17.
`app/build.gradle` firma con `../apk-build/debug.keystore` (como Optimo; lo genera el workflow de Fusion).
Sin dependencias externas.

## Si algo falla, dime
- Error de compilación: pega el mensaje completo (archivo y línea).
- Sin audio en segundo plano: dime modelo/Android y si aparece la notificación.
- `adb logcat -s WebRX` muestra los mensajes de consola de la página.

## Actualizar la web
Sustituye `app/src/main/assets/index.html` (y sw.js/manifest si cambian) y vuelve a compilar.
