# CasaControl

App Android que convierte un celular viejo (Samsung Galaxy A13, Android 13) en el **control general de la casa**.
Se instala como **pantalla de inicio (launcher)**: el celu arranca directo en el panel.

**Todo por Wi-Fi, sin servidor y sin nube propia.** La app habla directo con cada aparato en la red local.

## Qué hace hoy (v0.1)

- Funciona como launcher a pantalla completa, con la pantalla siempre encendida. "Atrás" no te saca del panel.
- **Descubre aparatos en tu Wi-Fi** con mDNS: teles Android TV / Google TV, Chromecast, parlantes con Spotify Connect, aparatos Matter y PCs con KDE Connect.
- **Prende la compu** con Wake-on-LAN (hay que activarlo en la BIOS/placa de red de la PC y cargar su MAC).
- **Música**: abre Spotify para elegir en qué tele o parlante suena.
- Lista las apps instaladas para poder abrirlas desde el panel.

## Próximos pasos

1. **Teles Philips y Noblex**: control remoto (volumen, encendido, apps) con el protocolo de Android TV Remote v2, que usa emparejamiento con código y conexión TLS. Antes hay que confirmar qué sistema tiene cada tele (ver `docs/ARQUITECTURA.md`).
2. **Lámparas**: comprar **Matter sobre Wi-Fi** (2.4 GHz) y controlarlas desde la app.
3. **PC**: control con KDE Connect (música, volumen, apagar).
4. **PlayStation 5**: solo encender o pasar a reposo; no hay API oficial.
5. Modo kiosco bloqueado (Lock Task) con `adb` como dueño del dispositivo.

## Compilar

Necesitás JDK 17 o más nuevo y el Android SDK (API 35).

```bash
cd casa-control
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Instalar en el celular

1. En el A13: Ajustes → Acerca del teléfono → Información de software → tocá 7 veces "Número de compilación" para activar el modo desarrollador. Después, en Opciones de desarrollador, activá **Depuración USB**.
2. `adb install app/build/outputs/apk/debug/app-debug.apk`
3. Apretá el botón de inicio y elegí **CasaControl** como app de inicio predeterminada ("Siempre").

## Seguridad

- Sin cuentas, sin analítica, sin servidores: nada sale de tu red, salvo lo que hagan las apps de terceros que abras (por ejemplo, Spotify).
- HTTP sin cifrar bloqueado por defecto (`network_security_config.xml`).
- Sin backup a la nube de la configuración (`allowBackup=false`, `data_extraction_rules.xml`).
- La única pantalla exportada es la del launcher.

## Diseño (propuesta, celular en horizontal)

![Diseño horizontal](docs/diseno-horizontal.png)

Estilo "liquid glass" sobre fondo gris con el fantasmita, celeste como acento y tipografía Inter. Bloqueo con reloj estilo calendario de cartelitos (tocás y entrás) → menú de cuadros grandes → sección. Prender una tele y abrir Netflix: **Teles → Netflix** (dos toques).
El código está en `app/src/main/java/ar/patorod/casacontrol/ui/panel/`. La barra lateral salta entre secciones. Por ahora usa datos de ejemplo; las capturas se regeneran con `./gradlew recordPaparazziDebug`.

## Licencias

- Tipografía Inter: SIL Open Font License 1.1 (`licenses/Inter-OFL.txt`).
