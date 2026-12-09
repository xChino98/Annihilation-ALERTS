package dev.xchino98.annihilation.datos;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Textos de horas y duraciones (sin nada de Minecraft, para poder probarlos aparte). */
public final class Formato {
	private Formato() {}

	/** "2 d 3 h 0 min" (igual que el sitio web). */
	public static String duracion(long ms) {
		long s = Math.max(0, ms) / 1000, d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
		StringBuilder b = new StringBuilder();
		if (d > 0) b.append(d).append(" d ");
		if (d > 0 || h > 0) b.append(h).append(" h ");
		return b.append(m).append(" min").toString();
	}

	/** Cuenta regresiva: "2d 03:12:45" / "03:12:45". */
	public static String reloj(long ms) {
		long s = Math.max(0, ms) / 1000, d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60, seg = s % 60;
		return d > 0 ? String.format(Locale.ROOT, "%dd %02d:%02d:%02d", d, h, m, seg) : String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, seg);
	}

	/** Duración corta para "hace …": "5 min", "3 h", "12 d"; null si fue hace menos de un minuto. */
	public static String corta(long ms) {
		long m = Math.max(0, ms) / 60_000, h = m / 60, d = h / 24;
		if (m < 1) return null;
		if (h < 1) return m + " min";
		if (d < 2) return h + " h";
		return d + " d";
	}

	/** "mié 28 oct, 08:30" en la zona y el idioma indicados (reloj de 24 h). */
	public static String fecha(long ms, Locale idioma, ZoneId zona) {
		return DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", idioma).withZone(zona).format(Instant.ofEpochMilli(ms));
	}

	/** Igual pero sin el día de la semana: "28 oct, 08:30". */
	public static String fechaCorta(long ms, Locale idioma, ZoneId zona) {
		return DateTimeFormatter.ofPattern("d MMM, HH:mm", idioma).withZone(zona).format(Instant.ofEpochMilli(ms));
	}

	/** "2.4 h" (valor absoluto de una diferencia en milisegundos). */
	public static String horas(long ms) {
		return String.format(Locale.ROOT, "%.1f h", Math.abs(ms) / 3_600_000.0);
	}

	/** "+2.4 h" / "−2.4 h": positivo = el evento real llegó más tarde de lo pronosticado. */
	public static String diferencia(long ms) {
		return (ms >= 0 ? "+" : "-") + horas(ms);
	}
}
