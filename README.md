# Annihilation ALERTS (mod para Fabric y NeoForge)

*Client-side Minecraft 1.21.11 mod (Fabric & NeoForge) for Wynncraft: type `/annihilation` for a live countdown, history and forecast of the Prelude to Annihilation world event. Download it from [Releases](https://github.com/xChino98/Annihilation-ALERTS/releases).*

Mod **solo de cliente** para Minecraft **1.21.11**, en dos versiones: **Fabric** y **NeoForge** (mismo contenido y mismos comandos). Escribe en el chat:

| Comando | Qué abre |
|---|---|
| `/annihilation` | Pantalla completa en la pestaña **Annihilation**: cuenta regresiva al próximo Prelude to Annihilation (confirmado, en curso o estimado), con el rango, la hora en tu zona y los últimos eventos. |
| `/annihilation historial` (o `history`) | La misma pantalla, directo en la pestaña **Historial**: resumen, tabla de todos los eventos con su pronóstico y la ficha del evento (botón *Sobre el evento*). |
| `/annihilation about` (o `acerca`) | Directo en la pestaña **About**: quién lo creó, la versión del mod y botones al sitio web, Discord, el código en GitHub y *Invítame un café*. Los enlaces se abren en el navegador después de que confirmes. |

Dentro de la pantalla: rueda del ratón, flechas, Re Pág/Av Pág, Inicio y Fin para desplazarte; **Actualizar** vuelve a pedir los datos; Esc cierra. Los textos siguen el idioma del juego (español o inglés) y las horas salen en la zona horaria de tu equipo.

Es el mismo contenido que `annihilation.qtz.lat/` y `annihilation.qtz.lat/historial`, pero dibujado con la interfaz propia de Minecraft (sin navegador integrado, así que es ligero).

## Instalación
Descarga el `.jar` de tu cargador desde la pestaña [**Releases**](https://github.com/xChino98/Annihilation-ALERTS/releases) del repositorio y ponlo en la carpeta `mods`. (La versión en desarrollo de cada cambio está en la pestaña **Actions**, workflow *mod*.)

- **Fabric:** [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 o más nuevo y el [Fabric API](https://modrinth.com/mod/fabric-api).
- **NeoForge:** NeoForge 21.11.48 o más nuevo (Minecraft 1.21.11). No necesita nada más.

Solo se probó con 1.21.11. Para otra versión de Minecraft hay que ajustar los `gradle.properties` y probablemente el código de la pantalla.

## De dónde salen los datos
El mod pide `https://annihilation.qtz.lat/api/annihilation` en un hilo aparte, así que nunca congela el juego:
- al abrir la pantalla si lo que tiene es más viejo de 10 s, cada 30 s mientras está abierta, y cuando la cuenta llega a cero;
- si la conexión falla sigue mostrando lo último que llegó, con un aviso de cuánto tiempo tiene;
- la cuenta regresiva usa la hora del servidor (campo `ahora`), así que no depende de que tu reloj esté bien.

Solo recibe fechas y datos públicos de los eventos; el mod no envía nada tuyo (solo la petición HTTP con su versión como `User-Agent`).

### Cambiar la dirección (opcional)
Si la web llega a cambiar de dominio, crea `config/annihilation-alerts.json` en tu instancia de Minecraft:

```json
{ "url": "https://otro-dominio.example/api/annihilation" }
```

Debe ser `https` (o `http` hacia `localhost`, para pruebas). Si el archivo no existe o no es válido se usa `annihilation.qtz.lat`.

## Si algún servidor ya tiene `/annihilation`
Los comandos del cliente tienen prioridad: `/annihilation` abrirá el mod y no llegará al servidor.

## Compilar
Cada cargador es su propio proyecto de Gradle:

```
cd fabric     # o neoforge
./gradlew build      # el .jar queda en build/libs/
./gradlew runClient  # abre Minecraft con el mod para probarlo
```

Fabric necesita JDK 25 para correr Gradle y NeoForge JDK 21 (el mod se compila siempre para Java 21).

### Estructura
- `common/` — todo lo que comparten las dos versiones, sin nada específico de un cargador:
  - `java/dev/xchino98/annihilation/datos/` — modelo del JSON (`Datos`), qué mostrar en la cuenta regresiva (`Cuenta`), textos de horas (`Formato`) y la petición HTTP en segundo plano (`Fuente`). No usan nada de Minecraft.
  - `java/dev/xchino98/annihilation/` — la pantalla (`AnnihilationScreen`) y lo común del comando y de la configuración (`Contexto`).
  - `resources/assets/annihilation_alerts/lang/` — textos en inglés y español.
- `fabric/` — la entrada de Fabric (`AnnihilationFabric`) y su `fabric.mod.json`.
- `neoforge/` — la entrada de NeoForge (`AnnihilationNeoForge`) y su `neoforge.mods.toml`.

Cada proyecto compila `common/` junto con su propio código. **Al subir de versión** (`mod_version`) hay que cambiarla en `fabric/gradle.properties` y en `neoforge/gradle.properties`.

Licencia: [GPL-3.0](LICENSE).

Proyecto de fans, sin relación con Wynncraft ni con Mojang. / *Fan project, not affiliated with Wynncraft or Mojang.*

## Publicar una versión
Igual que QTZCore: cada push a `main` compila y publica la release `mod-v<mod_version>` en **Releases** con los dos `.jar` y el texto de `RELEASE.md`.
- Para una versión nueva, sube `mod_version` en `fabric/gradle.properties` y `neoforge/gradle.properties` (el mismo número en los dos). Si no son iguales, falla sin publicar.
- Si no cambias `mod_version`, se reemplazan los `.jar` de la release de esa versión.
