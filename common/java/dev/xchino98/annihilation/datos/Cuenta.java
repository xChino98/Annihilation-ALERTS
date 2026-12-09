package dev.xchino98.annihilation.datos;

/**
 * Qué mostrar en la pestaña Annihilation, con la misma lógica que la portada del sitio web:
 * programado (hora confirmada), en curso (primeros 30 minutos) o estimado (cálculo aproximado).
 */
public record Cuenta(Modo modo, long objetivo, Mensaje mensaje, Datos.Rango siguiente, Datos.Rango rango) {

	public enum Modo { SIN_DATOS, CONFIRMADO, EN_CURSO, ESTIMADO }
	public enum Mensaje { NINGUNO, COMENZANDO, CUALQUIER_MOMENTO, ACTUALIZANDO }

	/** `ahora` es la hora del servidor (la del reloj local ya corregida). */
	public static Cuenta calcular(Datos d, long ahora) {
		Datos.Rango est = d.estimado();
		if (d.enCurso() != null) return new Cuenta(Modo.EN_CURSO, d.enCurso().inicio(), Mensaje.NINGUNO, est, null);
		if (d.programado() != null) {
			return new Cuenta(Modo.CONFIRMADO, d.programado(), d.programado() <= ahora ? Mensaje.COMENZANDO : Mensaje.NINGUNO, est, null);
		}
		if (est == null) return new Cuenta(Modo.SIN_DATOS, 0, Mensaje.NINGUNO, null, null);
		Mensaje m = est.estimado() > ahora ? Mensaje.NINGUNO : ahora <= est.hasta() ? Mensaje.CUALQUIER_MOMENTO : Mensaje.ACTUALIZANDO;
		return new Cuenta(Modo.ESTIMADO, est.estimado(), m, null, est);
	}

	/** Milisegundos que faltan (0 si ya pasó). */
	public long faltan(long ahora) { return Math.max(0, objetivo - ahora); }

	/**
	 * ¿Los datos ya quedaron viejos? Cuando la cuenta llega a cero (o termina la ventana de "en curso") el servidor
	 * ya debe tener otro estado, así que conviene volver a pedirlo.
	 */
	public boolean caducada(Datos d, long ahora) {
		return switch (modo) {
			case EN_CURSO -> d.enCurso() != null && ahora >= d.enCurso().termina();
			case CONFIRMADO, ESTIMADO -> ahora >= objetivo;
			case SIN_DATOS -> false;
		};
	}
}
