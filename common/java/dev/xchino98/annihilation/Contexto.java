package dev.xchino98.annihilation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.xchino98.annihilation.datos.Fuente;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * Lo que comparten las versiones del mod (Fabric y NeoForge): el comando /annihilation, la fuente de datos y la
 * apertura de la pantalla. Cada versión solo registra el comando y avisa al terminar cada tick.
 */
public final class Contexto {
	private Contexto() {}

	public static final String ID = "annihilation_alerts";
	public static final String SITIO = "https://annihilation.qtz.lat";
	public static final String AUTOR = "xChino98";
	public static final Logger LOG = LoggerFactory.getLogger(ID);

	private static Path carpetaConfig;
	private static String version = "dev";
	private static Fuente fuente;
	/** Pestaña que pidió el comando; la pantalla se abre al final del tick para que el chat no la cierre. */
	private static volatile AnnihilationScreen.Pestana pendiente;

	/** Lo llama cada versión del mod al arrancar. */
	public static void iniciar(Path carpetaConfig, String version) {
		Contexto.carpetaConfig = carpetaConfig;
		Contexto.version = version;
	}

	public static String version() { return version; }

	/**
	 * El árbol de comandos: /annihilation, /annihilation historial|history y /annihilation about|acerca.
	 * `literal` es la función de cada versión que crea un comando (cambia el tipo de "quien lo ejecuta").
	 */
	public static <S> LiteralArgumentBuilder<S> comando(Function<String, LiteralArgumentBuilder<S>> literal) {
		return literal.apply("annihilation")
			.executes(ctx -> pedir(AnnihilationScreen.Pestana.PORTADA))
			.then(literal.apply("historial").executes(ctx -> pedir(AnnihilationScreen.Pestana.HISTORIAL)))
			.then(literal.apply("history").executes(ctx -> pedir(AnnihilationScreen.Pestana.HISTORIAL)))
			.then(literal.apply("about").executes(ctx -> pedir(AnnihilationScreen.Pestana.ACERCA)))
			.then(literal.apply("acerca").executes(ctx -> pedir(AnnihilationScreen.Pestana.ACERCA)));
	}

	private static int pedir(AnnihilationScreen.Pestana pestana) {
		pendiente = pestana;
		return 1;
	}

	/** Cada versión lo llama al final de cada tick del cliente. */
	public static void alFinalDelTick(Minecraft cliente) {
		AnnihilationScreen.Pestana p = pendiente;
		if (p != null) {
			pendiente = null;
			cliente.setScreen(new AnnihilationScreen(cliente.screen, p));
		}
	}

	/** Fuente de datos compartida (se crea al usarla por primera vez, con la dirección del archivo de configuración si existe). */
	public static synchronized Fuente fuente() {
		if (fuente == null) fuente = new Fuente(direccion(), "Annihilation-ALERTS-Mod/" + version + " (Minecraft 1.21.11)");
		return fuente;
	}

	/**
	 * config/annihilation-alerts.json es opcional: {"url": "https://otro-panel.example/api/annihilation"}.
	 * Si no existe o no es válido se usa annihilation.qtz.lat.
	 */
	private static URI direccion() {
		Path archivo = carpetaConfig == null ? null : carpetaConfig.resolve("annihilation-alerts.json");
		if (archivo != null && Files.isRegularFile(archivo)) {
			try {
				JsonElement raiz = JsonParser.parseString(Files.readString(archivo, StandardCharsets.UTF_8));
				JsonObject o = raiz.isJsonObject() ? raiz.getAsJsonObject() : null;
				JsonElement url = o == null ? null : o.get("url");
				if (url != null && url.isJsonPrimitive()) return Fuente.validar(url.getAsString());
				LOG.warn("{}: falta \"url\"; se usa {}", archivo.getFileName(), Fuente.URL_POR_DEFECTO);
			} catch (IOException | RuntimeException e) {
				LOG.warn("No se pudo leer {} ({}); se usa {}", archivo.getFileName(), e.getMessage(), Fuente.URL_POR_DEFECTO);
			}
		}
		return URI.create(Fuente.URL_POR_DEFECTO);
	}
}
