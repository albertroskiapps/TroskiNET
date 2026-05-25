# TroskiNET

**TroskiNET** es una aplicación de escritorio desarrollada en **Java 21** y **JavaFX** orientada al análisis básico de redes locales y conexión SSH.

La versión 1.0.0 está planteada como una versión ligera, portable y funcional, centrada en dos módulos principales:

- **Escáner LAN**
- **SSH**

El objetivo de esta primera versión es ofrecer una herramienta sencilla, clara y práctica para detectar dispositivos en una red local, consultar información básica de cada equipo y conectarse por SSH a hosts autorizados.

---

## Características principales

### Escáner LAN

- Detección automática de la red local.
- Sugerencia automática de rango CIDR `/24`.
- Escaneo de dispositivos activos en la red.
- Detección mediante conectividad, ARP y puertos comunes.
- Resolución de hostname cuando está disponible.
- Lectura de tabla ARP.
- Detección de fabricante mediante diccionario OUI.
- Escaneo de puertos comunes:
    - SSH `22`
    - HTTP `80`
    - HTTPS `443`
    - SMB `445`
    - RDP `3389`
    - HTTP alternativo `8080`
- Tabla ordenable.
- Acciones rápidas desde menú contextual:
    - Copiar IP.
    - Copiar MAC.
    - Copiar resumen del dispositivo.
    - Abrir HTTP/HTTPS.
    - Abrir puerto web detectado.
    - Copiar comando SSH.
    - Enviar host al módulo SSH.
    - Abrir carpeta de red SMB en Windows.
    - Abrir RDP en Windows.
    - Ver detalles rápidos.

### SSH

- Conexión SSH real mediante JSch.
- Configuración manual de host, puerto, usuario y contraseña.
- Ejecución de comandos simples.
- Visualización de:
    - STDOUT.
    - STDERR.
    - Código de salida.
- Mensajes de error legibles.
- Desconexión manual.
- Desconexión automática al cambiar de vista.
- Desconexión automática al cerrar la aplicación.
- Las contraseñas no se guardan en disco.

---

## Tecnologías utilizadas

- **Java 21**
- **JavaFX**
- **Maven**
- **Gson**
- **JSch / mwiede-jsch**
- **jpackage**
- **IntelliJ IDEA**

---

## Estado del proyecto

Versión actual:

```text
TroskiNET v1.0.0