# Arquitectura y decisiones

## Por qué una app propia y no Home Assistant

Se evaluó usar Home Assistant con un launcher kiosco (la app oficial, Kiosk Satellite, WallMode, Dashie, Kite AOS).
Es lo más completo, pero **necesita un equipo prendido las 24 horas** (Raspberry Pi o PC), y no hay ninguno.
Por eso la app habla directo con cada aparato por Wi-Fi.

## Requisitos

- Solo Wi-Fi. Si se cae el Wi-Fi no hay control, y es aceptable (sin Wi-Fi tampoco hay streaming).
- Sin servidor intermedio y sin nube propia.
- Celular: Samsung Galaxy A13, Android 13.

## Cómo se controla cada aparato

| Aparato | Cómo | Estado |
|---|---|---|
| Teles con Android TV / Google TV | Protocolo Android TV Remote v2 (puertos 6466/6467, TLS con código de emparejamiento) | Pendiente |
| Tele Philips sin Android (Saphi / Titan OS) | JointSpace API (puerto 1925/1926) o DIAL | A evaluar según modelo |
| Tele Noblex | Depende del sistema (Google TV, Android TV u otro) | A confirmar |
| Lámparas | Matter sobre Wi-Fi | Por comprar |
| PC | Wake-on-LAN para prenderla y KDE Connect para el resto | WoL listo |
| Música | Spotify Connect (pasa por la nube de Spotify) | Abre la app |
| PS5 | Encender y reposo (no hay API oficial) | Pendiente |

### Cómo saber qué sistema tiene cada tele

En la tele: Configuración → Acerca de / Información del sistema. Si dice "Android TV" o "Google TV", entra en la primera fila de la tabla.
Otra forma: abrí CasaControl con el celu en el mismo Wi-Fi. Si la tele aparece como "Tele (Android TV / Google TV)", es compatible.

## Seguridad

- La app no abre puertos ni escucha conexiones entrantes: solo se conecta a los aparatos.
- Las claves de emparejamiento (Android TV, Matter) se guardan solo en el celular, sin backup.
- Con aparatos que solo hablen HTTP, se habilita el texto plano solo para esa IP en `network_security_config.xml`.
