package dev.xchino98.annihilation.datos;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pide los datos al panel sin bloquear el juego (la petición va en otro hilo) y guarda el último resultado bueno.
 * Si una actualización falla se sigue mostrando lo último que sí llegó, junto con el aviso del error.
 */
public final class Fuente {
	public static final String URL_POR_DEFECTO = "https://annihilation.qtz.lat/api/annihilation";
	private static final int MAX_BYTES = 2_000_000;

	public enum Tipo { SIN_CONEXION, TIEMPO_AGOTADO, HTTP, FORMATO }
	public record Falla(Tipo tipo, String detalle) {}

	private final URI uri;
	private final String agente;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
	private final AtomicBoolean cargando = new AtomicBoolean(false);
	private volatile Datos datos;
	private volatile Falla falla;
	private volatile long desfase;       // hora del servidor − hora de este equipo, para que la cuenta no dependa del reloj local
	private volatile long ultimoIntento; // cuándo se pidió por última vez (aunque haya fallado)
	private volatile long ultimaCarga;   // cuándo llegaron datos buenos por última vez

	public Fuente(URI uri, String agente) {
		this.uri = uri;
		this.agente = agente;
	}

	/** Solo https (http únicamente hacia este mismo equipo, para pruebas); cualquier otra cosa se rechaza. */
	public static URI validar(String url) {
		URI u = URI.create(url.trim());
		String host = u.getHost();
		boolean local = "localhost".equals(host) || "127.0.0.1".equals(host);
		if (host == null || !("https".equals(u.getScheme()) || ("http".equals(u.getScheme()) && local))) {
			throw new IllegalArgumentException("la dirección debe ser https: " + url);
		}
		return u;
	}

	public Datos datos() { return datos; }
	public Falla falla() { return falla; }
	public boolean cargando() { return cargando.get(); }
	/** Hora actual del servidor (reloj local corregido). */
	public long ahora() { return System.currentTimeMillis() + desfase; }
	/** Milisegundos desde que llegaron datos buenos (Long.MAX_VALUE si nunca). */
	public long edad() { return datos == null ? Long.MAX_VALUE : System.currentTimeMillis() - ultimaCarga; }

	/**
	 * Vuelve a pedir los datos, salvo que ya haya una petición en curso o el último intento haya sido hace menos
	 * de `esperaMinimaMs`. Devuelve un futuro que termina cuando acaba el intento (nunca con excepción).
	 */
	public CompletableFuture<Void> refrescar(long esperaMinimaMs) {
		long antes = System.currentTimeMillis();
		if (antes - ultimoIntento < esperaMinimaMs) return CompletableFuture.completedFuture(null);
		if (!cargando.compareAndSet(false, true)) return CompletableFuture.completedFuture(null);
		ultimoIntento = antes;
		HttpRequest peticion = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8))
			.header("Accept", "application/json").header("User-Agent", agente).header("Cache-Control", "no-cache").GET().build();
		return http.sendAsync(peticion, HttpResponse.BodyHandlers.ofString())
			.<Void>handle((resp, error) -> {
				try {
					if (error != null) { falla = fallaDe(error); return null; }
					if (resp.statusCode() != 200) { falla = new Falla(Tipo.HTTP, String.valueOf(resp.statusCode())); return null; }
					if (resp.body().length() > MAX_BYTES) { falla = new Falla(Tipo.FORMATO, "respuesta demasiado grande"); return null; }
					Datos nuevos;
					try { nuevos = Datos.leer(resp.body()); } catch (Datos.FormatoInvalido e) { falla = new Falla(Tipo.FORMATO, e.getMessage()); return null; }
					long despues = System.currentTimeMillis();
					desfase = nuevos.ahora() - (antes + despues) / 2; // se asume que el servidor armó la respuesta a mitad del viaje
					datos = nuevos;
					ultimaCarga = despues;
					falla = null;
					return null;
				} finally {
					cargando.set(false);
				}
			});
	}

	private static Falla fallaDe(Throwable e) {
		Throwable t = e;
		while (t.getCause() != null && t.getCause() != t) t = t.getCause();
		if (t instanceof HttpTimeoutException || t instanceof HttpConnectTimeoutException) return new Falla(Tipo.TIEMPO_AGOTADO, null);
		return new Falla(Tipo.SIN_CONEXION, t.getClass().getSimpleName());
	}
}
