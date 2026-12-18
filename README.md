# 📊 Proyecto de Contaduría

Este proyecto está diseñado para gestionar la **contabilidad** de una organización. Incluye diversas funcionalidades clave como:

- 🧾 **Facturación**
- 👨‍💼 **Nómina**
- 📘 **Gestión de cuentas**
- 📂 **Reportes financieros**
- Entre otras funciones administrativas y contables.

---

## Usuarios desarrollo

### Administrador

- Usuario: Administrador
- Contraseña: 8WJDu4FfFn6CWtJYSYXk/A==

### Cuenta Facturación

- Usuario: escuelaWilson
- Contraseña: 9151adrApBD1ntSm0D93sA==

## 🚀 Cómo levantar el proyecto

### 1. Requisitos previos

Antes de comenzar, necesitas tener instalados los siguientes componentes:

- ✅ **Java JDK 8**
- ✅ **NetBeans IDE**
- ✅ **GlassFish Server 5.1.0** (ya configurado)

Puedes descargar todo el paquete necesario desde el siguiente enlace:

📥 [Descargar instaladores y librerías](https://businessdev-my.sharepoint.com/:f:/g/personal/joaquin_candia_amin-tech_com/IgBpcDFt1WogQLA0nQJs28ONAc6UMcZPK_sisUzi_DPAUqY?e=r0Gd2F)

## ![Instaladores](imagenes/instaladores.png)

### 2. Instalación de Java y NetBeans

1. Instala **Java JDK 8** usando el instalador proporcionado.
2. Instala **NetBeans IDE**, incluido en el paquete.
3. Verifica que NetBeans reconozca correctamente el JDK instalado.

---

### 3. Agregar el servidor GlassFish a NetBeans

1. Abre NetBeans y ve a la pestaña **Herramientas**.
   ![Menu herramientas](imagenes/servicio.png)
2. Clic derecho en **Servidores** → **Agregar servidor**.
   ![Agregar servicio](imagenes/agregar_servicio.png)
3. Selecciona **GlassFish Server** y haz clic en **Siguiente**.
   ![Seleccionar servidor de GlassFish Server](imagenes/glassfish_server.png)
4. En la ruta de instalación, selecciona la carpeta de GlassFish incluida en el paquete descargado.
   ![Seleccionar archivo del servidor de GlassFish Server](imagenes/location_server.png)

---

### 4. Configuración de librerías del proyecto

1. Abre el proyecto en NetBeans.
2. Haz clic derecho sobre el nombre del proyecto → **Propiedades** → **Librerías**.
   ![Propiedades del proyecto](imagenes/propiedades_proyecto.png)
3. **Elimina** todas las librerías que NetBeans haya añadido por defecto.
   ![Remover librearias del proyecto](imagenes/remover_librerias.png)
4. **Agrega** todas las librerías (`.jar`) que se encuentran en la carpeta `Librerias` descargada desde el enlace proporcionado:
   - Haz clic en **Agregar JARs/Carpeta...**
   - Selecciona todos los archivos `.jar` dentro de la carpeta `Librerias`.

![Agregar librearias del proyecto descargadas](imagenes/agregar_archivos_jar.png)

---

## 🖨️ Generación de archivos PDF

Este proyecto utiliza **iReport Designer 5.6.0** para el diseño de reportes y generación de archivos PDF.  
Los archivos `.jasper` generados por iReport se integran en el sistema y son utilizados para:

- Generar facturas
- Recibos de nómina
- Reportes contables

📥 [Descargar iReport 5.6.0](https://businessdev-my.sharepoint.com/:f:/g/personal/joaquin_candia_amin-tech_com/IgBpcDFt1WogQLA0nQJs28ONAc6UMcZPK_sisUzi_DPAUqY?e=r0Gd2F)

---

## ✅ ¡Listo!

Una vez realizados estos pasos, ya puedes ejecutar el proyecto desde NetBeans.

1. Levantar el servidor de GlassFish.

   ![Levantar el servidor de GlassFish Server](imagenes/levantar_servidor.png)

2. Ejecutar el proyecto.

   ![Ejecutar el proyecto](imagenes/run_proyecto.png)

---

## ⚙️ Opciones de la JVM para pruebas (PAC y correo)

El timbrado y el correo se controlan con *JVM options* de GlassFish. Se agregan o quitan con `asadmin` (o en la consola de administración: **Configurations → server-config → JVM Settings → JVM Options**) y **siempre hay que reiniciar el dominio** para que tomen efecto.

```bash
ASADMIN=glassfish-5.1.0/glassfish5/bin/asadmin
$ASADMIN list-jvm-options | grep rn.gc           # ver cómo está configurado
$ASADMIN create-jvm-options '-Drn.gc.pac.simulado=exito'
$ASADMIN delete-jvm-options '-Drn.gc.pac.simulado=exito'
$ASADMIN restart-domain domain1
```

> En `asadmin` los `:` del valor se escapan con `\:` (por ejemplo `'-Drn.gc.pac.url=http\://127.0.0.1\:9'`), porque `:` separa varias opciones.

| Opción | Para qué sirve | Sin la opción |
| --- | --- | --- |
| `-Drn.gc.pac.simulado=<escenario>` | PAC simulado: no sale nada a SeFactura. Escenarios: `exito` (timbre falso con UUID nuevo), `error` (el PAC rechaza), `previo` (ya timbrado), `sinTimbre` (responde sin timbre), `sinRespuesta` (tiempo agotado). | Se timbra con el PAC real. |
| `-Drn.gc.pac.url=<url>` | URL base del PAC. Producción: `https://www.sefactura.com.mx`. Con el simulado se deja en `http://127.0.0.1:9` para que nada salga por error. | Ambiente de pruebas de SeFactura (`https://pruebas.sefactura.com.mx:8443`). |
| `-Drn.gc.pac.usuario=<rfc>` y `-Drn.gc.pac.clave=<clave>` | Credenciales del PAC. | Las que están en `ConfigPac`. |
| `-Drn.gc.pac.soapPropio=true` | Timbra con nuestro cliente SOAP (`ClienteSoapSefactura`) en lugar de `sefacturakit.jar`: escapa también `>` y manda el CFDI sin `<?xml ...?>`. Es una alternativa: el kit funciona (probado el 16/12/2026). | Se usa `sefacturakit.jar`. |
| `-Drn.gc.pac.logs=<carpeta>` | Guarda el SOAP de cada timbrado en esa carpeta (el del kit lo escribe el propio kit). El log del kit **no** es byte a byte lo que viaja; para eso, el volcado de abajo. | No se guarda. |
| `-Dcom.sun.xml.ws.transport.http.client.HttpTransportPipe.dump=true` y `-Dcom.sun.xml.ws.transport.http.HttpAdapter.dumpTreshold=1000000` | Escribe en `server.log` el mensaje HTTP exacto que manda y recibe el kit (sirve como evidencia para el PAC). Al reiniciar, `server.log` se rota a `server.log_<fecha>`. | No se vuelca. |
| `-Drn.gc.correo.redirigir=<correo de prueba>` | Todos los correos van a esa dirección y el destinatario real se escribe en el asunto. **Obligatoria con una copia de la BD**, para no escribirle a clientes reales. | Los correos van a los destinatarios reales. |

### ¿Con qué se timbra: el kit o el SOAP propio?

Todas las pantallas que timbran pasan por `PacSimulado.pedirTimbre`, que decide así:

1. Con `rn.gc.pac.simulado` → **PAC simulado** (no sale nada a la red).
2. Con `rn.gc.pac.soapPropio=true` → **SOAP propio** (`ClienteSoapSefactura`): POST a `<url>/sefacturapac/TimbradoService`, CFDI escapado completo (`&`, `<`, `>`, `"`), sin declaración `<?xml ...?>` y con tiempo de espera de 60 s.
3. Sin ninguna de las dos → **`sefacturakit.jar`** (lo normal). Se le manda el CFDI sin la declaración `<?xml ...?>`.

Las dos formas de enviar timbran igual (probado el 16/12/2026 con EKU9003173C9 y CACX7605101P8). El SOAP propio queda como alternativa por si el kit falla o SeFactura pide otro formato de mensaje. Para cambiar de uno a otro:

```bash
$ASADMIN create-jvm-options '-Drn.gc.pac.soapPropio=true'   # usar el SOAP propio
$ASADMIN delete-jvm-options '-Drn.gc.pac.soapPropio=true'   # volver al kit
$ASADMIN restart-domain domain1
```

**Pruebas locales (lo normal):** `rn.gc.pac.simulado=exito`, `rn.gc.pac.url=http://127.0.0.1:9` y `rn.gc.correo.redirigir` con un correo de prueba.

**Timbrar contra el ambiente de pruebas de SeFactura:** quitar `rn.gc.pac.simulado` y `rn.gc.pac.url`, reiniciar y, al terminar, volver a ponerlas. Cada intento, aunque el PAC lo rechace, cuenta en el saldo de SeFactura.

---

## 🧩 Flujo de trabajo con Git

Este proyecto sigue una estructura de ramas para asegurar un desarrollo ordenado y controlado. Las dos ramas principales son:

- **`main`**: Contiene la versión final y estable del proyecto. Solo se actualiza cuando se ha probado y verificado que todo funciona correctamente.
- **`dev`**: Rama principal de desarrollo donde se integran los cambios antes de pasar a producción.

### 🚧 ¿Cómo trabajar correctamente con ramas?

1. **Crear una nueva rama a partir de `dev`**

   Antes de comenzar a desarrollar una nueva funcionalidad o corrección, crea una rama desde `dev`:

   ```bash
   git checkout dev
   git pull origin dev
   git checkout -b nombre-de-tu-rama

   ```

2. **Realiza tus cambios y súbelos a `origen` (nombre de tu rama)**

   Una vez que termines tu trabajo:

   ```bash
   git add .
   git commit -m "Descripción de los cambios realizados"
   git push origin nombre-de-tu-rama

   ```

3. **Sube los cambios a la rama `dev` (vía Merge Request / Pull Request)**

   - Desde tu plataforma de Git, abre un **Pull Request** o **Merge Request** hacia la rama `dev`.
   - Alguien del equipo revisará tus cambios y los aprobará.

4. **Verifica en `dev`**

   - Una vez que tus cambios estén en dev, compila y prueba el sistema.
   - Asegúrate de que no haya errores ni conflictos.

5. **Merge a `main`**

   Cuando los cambios en `dev` hayan sido validados completamente, se procede a hacer un merge a la rama `main`:

   ```bash
   git checkout main
   git pull origin main
   git merge dev
   git push origin main

   ```

---

## 📌 Notas adicionales

- El proyecto utiliza tecnologías Java EE con el servidor GlassFish.
- Las configuraciones de base de datos se encuentran en el archivo `persistence.xml`.

---
