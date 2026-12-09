package dev.xchino98.annihilation.datos;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que devuelve {@code /api/annihilation} del panel (versión 1). Todas las horas son milisegundos desde 1970 (UTC).
 * La lectura es tolerante: un campo que falte o sea null queda como null en vez de romper la pantalla.
 */
public record Datos(long ahora, String zona, Modo modo, Long programado, EnCurso enCurso, Rango estimado,
                    Enlaces enlaces, List<Ultimo> ultimos, Historial historial) {

	public static final int VERSION_SOPORTADA = 1;

	/** Estado que informa el servidor: programado = hora confirmada por la API de Wynncraft. */
	public enum Modo {
		SIN_DATOS, ESTIMADO, PROGRAMADO, EN_CURSO;

		static Modo desde(String s) {
			if (s == null) return SIN_DATOS;
			return switch (s) {
				case "estimado" -> ESTIMADO;
				case "programado" -> PROGRAMADO;
				case "en_curso" -> EN_CURSO;
				default -> SIN_DATOS;
			};
		}
	}

	/** Enlaces públicos del sitio; null en los que el administrador no configuró. Solo se aceptan direcciones https. */
	public record Enlaces(String discord, String github, String cafe) {
		static final Enlaces NINGUNO = new Enlaces(null, null, null);
	}
	public record Rango(long estimado, long desde, long hasta) {}
	public record EnCurso(long inicio, long termina) {}
	public record Ultimo(long inicio, Long intervalo) {}
	public record Pronostico(long estimado, long desde, long hasta, long error, boolean enRango) {}
	public record Evento(int n, long inicio, Long intervalo, Pronostico pronostico) {}
	public record Resumen(Long promedio, Long corto, Long largo, int medidos, int enRango) {}
	public record Requisito(String tipo, String valor) {}
	public record Recompensa(int nivel, List<String> lista) {}
	public record Ubicacion(int x, Integer y, int z, Integer radio) {}
	public record Info(String nombre, String lore, String dificultad, Integer nivel, String duracion,
	                   List<Requisito> requisitos, List<Recompensa> recompensas, List<Ubicacion> ubicaciones) {}
	/** Eventos del más reciente al más antiguo. */
	public record Historial(int total, Resumen resumen, List<Evento> eventos, Info info) {}

	/** El JSON no se pudo entender (formato o versión distintos a los que conoce el mod). */
	public static final class FormatoInvalido extends Exception {
		public FormatoInvalido(String mensaje) { super(mensaje); }
	}

	public static Datos leer(String json) throws FormatoInvalido {
		JsonObject o;
		try {
			JsonElement raiz = JsonParser.parseString(json);
			if (!raiz.isJsonObject()) throw new FormatoInvalido("la respuesta no es un objeto JSON");
			o = raiz.getAsJsonObject();
		} catch (RuntimeException e) {
			throw new FormatoInvalido("JSON inválido");
		}
		int version = entero(o, "version", 0);
		if (version != VERSION_SOPORTADA) throw new FormatoInvalido("versión de la API no compatible: " + version + " (actualiza el mod)");

		JsonObject ec = objeto(o, "enCurso");
		JsonObject es = objeto(o, "estimado");
		List<Ultimo> ultimos = new ArrayList<>();
		for (JsonObject u : objetos(o, "ultimos")) ultimos.add(new Ultimo(largo(u, "inicio", 0), largoONulo(u, "intervalo")));

		return new Datos(
			largo(o, "ahora", System.currentTimeMillis()),
			texto(o, "zona"),
			Modo.desde(texto(o, "estado")),
			largoONulo(o, "programado"),
			ec == null ? null : new EnCurso(largo(ec, "inicio", 0), largo(ec, "termina", 0)),
			es == null ? null : new Rango(largo(es, "estimado", 0), largo(es, "desde", 0), largo(es, "hasta", 0)),
			leerEnlaces(objeto(o, "enlaces")),
			List.copyOf(ultimos),
			leerHistorial(objeto(o, "historial")));
	}

	private static Enlaces leerEnlaces(JsonObject e) {
		if (e == null) return Enlaces.NINGUNO;
		return new Enlaces(https(texto(e, "discord")), https(texto(e, "github")), https(texto(e, "cafe")));
	}

	/** Solo https y de tamaño razonable: el mod nunca abre otra cosa aunque el servidor la mande. */
	private static String https(String url) {
		if (url == null || url.length() > 300 || !url.startsWith("https://") || url.chars().anyMatch((c) -> c <= ' ' || c == 127)) return null;
		return url;
	}

	private static Historial leerHistorial(JsonObject h) {
		if (h == null) return new Historial(0, new Resumen(null, null, null, 0, 0), List.of(), null);
		JsonObject r = objeto(h, "resumen");
		Resumen resumen = r == null ? new Resumen(null, null, null, 0, 0)
			: new Resumen(largoONulo(r, "promedio"), largoONulo(r, "corto"), largoONulo(r, "largo"),
				entero(r, "pronosticosMedidos", 0), entero(r, "pronosticosEnRango", 0));
		List<Evento> eventos = new ArrayList<>();
		for (JsonObject e : objetos(h, "eventos")) {
			JsonObject p = objeto(e, "pronostico");
			Pronostico pron = p == null ? null : new Pronostico(largo(p, "estimado", 0), largo(p, "desde", 0), largo(p, "hasta", 0),
				largo(p, "error", 0), booleano(p, "enRango"));
			eventos.add(new Evento(entero(e, "n", 0), largo(e, "inicio", 0), largoONulo(e, "intervalo"), pron));
		}
		return new Historial(entero(h, "total", eventos.size()), resumen, List.copyOf(eventos), leerInfo(objeto(h, "info")));
	}

	private static Info leerInfo(JsonObject i) {
		if (i == null) return null;
		List<Requisito> requisitos = new ArrayList<>();
		for (JsonObject r : objetos(i, "requisitos")) requisitos.add(new Requisito(texto(r, "tipo"), texto(r, "valor")));
		List<Recompensa> recompensas = new ArrayList<>();
		for (JsonObject r : objetos(i, "recompensas")) {
			List<String> lista = new ArrayList<>();
			JsonElement l = r.get("lista");
			if (l != null && l.isJsonArray()) for (JsonElement x : l.getAsJsonArray()) if (x.isJsonPrimitive()) lista.add(x.getAsString());
			recompensas.add(new Recompensa(entero(r, "nivel", 0), List.copyOf(lista)));
		}
		List<Ubicacion> ubicaciones = new ArrayList<>();
		for (JsonObject u : objetos(i, "ubicaciones")) ubicaciones.add(new Ubicacion(entero(u, "x", 0), enteroONulo(u, "y"), entero(u, "z", 0), enteroONulo(u, "radio")));
		Integer nivel = enteroONulo(i, "nivel");
		return new Info(texto(i, "nombre"), texto(i, "lore"), texto(i, "dificultad"), nivel, texto(i, "duracion"),
			List.copyOf(requisitos), List.copyOf(recompensas), List.copyOf(ubicaciones));
	}

	// ---------- lectura tolerante de campos ----------
	private static JsonElement campo(JsonObject o, String k) {
		JsonElement e = o.get(k);
		return e == null || e.isJsonNull() ? null : e;
	}
	private static JsonObject objeto(JsonObject o, String k) {
		JsonElement e = campo(o, k);
		return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
	}
	private static List<JsonObject> objetos(JsonObject o, String k) {
		List<JsonObject> out = new ArrayList<>();
		JsonElement e = campo(o, k);
		if (e == null || !e.isJsonArray()) return out;
		JsonArray a = e.getAsJsonArray();
		for (JsonElement x : a) if (x.isJsonObject()) out.add(x.getAsJsonObject());
		return out;
	}
	private static String texto(JsonObject o, String k) {
		JsonElement e = campo(o, k);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}
	private static Long largoONulo(JsonObject o, String k) {
		JsonElement e = campo(o, k);
		if (e == null || !e.isJsonPrimitive()) return null;
		try { return e.getAsBigDecimal().longValue(); } catch (RuntimeException x) { return null; }
	}
	private static long largo(JsonObject o, String k, long porDefecto) {
		Long v = largoONulo(o, k);
		return v == null ? porDefecto : v;
	}
	private static Integer enteroONulo(JsonObject o, String k) {
		Long v = largoONulo(o, k);
		return v == null ? null : (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, v));
	}
	private static int entero(JsonObject o, String k, int porDefecto) {
		Integer v = enteroONulo(o, k);
		return v == null ? porDefecto : v;
	}
	private static boolean booleano(JsonObject o, String k) {
		JsonElement e = campo(o, k);
		return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
	}
}
