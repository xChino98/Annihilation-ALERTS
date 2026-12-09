package dev.xchino98.annihilation;

import dev.xchino98.annihilation.datos.Cuenta;
import dev.xchino98.annihilation.datos.Datos;
import dev.xchino98.annihilation.datos.Formato;
import dev.xchino98.annihilation.datos.Fuente;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pantalla completa del mod: pestaña "Annihilation" (cuenta regresiva) y pestaña "Historial" (tabla de eventos y ficha). */
public final class AnnihilationScreen extends Screen {
	public enum Pestana { PORTADA, HISTORIAL, ACERCA }

	// Paleta del sitio web (oscuro con rojo y morado). Los colores llevan canal alfa: sin él no se verían.
	private static final int FONDO = 0xFF0A090F, TARJETA = 0xFF15131C, BORDE = 0xFF2A2438, TEXTO = 0xFFE8E6F0,
		APAGADO = 0xFF9A94AD, MORADO = 0xFFA78BFA, ROJO = 0xFFF43F5E, VERDE = 0xFF34D399, AMBAR = 0xFFFBBF24, FRANJA = 0x14FFFFFF;
	private static final int ALTO_FILA = 12, ALTO_TEXTO = 9;

	private final Screen anterior;
	private final Fuente fuente = Contexto.fuente();
	private Pestana pestana;
	private boolean verInfo;
	private double desplazamiento;
	private int desplazamientoMax;
	private Locale idioma = Locale.getDefault();
	private final ZoneId zona = ZoneId.systemDefault();

	private Button botonPortada, botonHistorial, botonAcerca, botonInfo, botonActualizar, botonCerrar;
	// Enlaces de la pestaña About: sitio web, Discord, GitHub y café
	private static final String[] CLAVE_ENLACE = {"link.web", "link.discord", "link.github", "link.cafe"};
	private final Button[] botonEnlace = new Button[CLAVE_ENLACE.length];
	private final String[] urlEnlace = new String[CLAVE_ENLACE.length];
	private int x0, ancho, arriba, abajo;

	public AnnihilationScreen(Screen anterior, Pestana pestana) {
		super(Component.translatable("annihilation_alerts.title"));
		this.anterior = anterior;
		this.pestana = pestana;
	}

	private static String tr(String clave, Object... args) {
		return Component.translatable("annihilation_alerts." + clave, args).getString();
	}

	// ---------- ciclo de vida ----------
	@Override
	protected void init() {
		try {
			idioma = Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'));
		} catch (RuntimeException e) {
			idioma = Locale.getDefault();
		}
		if (fuente.edad() > 10_000) fuente.refrescar(2_000);

		botonPortada = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.tab.home"), b -> cambiar(Pestana.PORTADA)).bounds(0, 0, 100, 20).build());
		botonHistorial = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.tab.history"), b -> cambiar(Pestana.HISTORIAL)).bounds(0, 0, 100, 20).build());
		botonAcerca = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.tab.about"), b -> cambiar(Pestana.ACERCA)).bounds(0, 0, 100, 20).build());
		for (int i = 0; i < botonEnlace.length; i++) {
			final int n = i;
			botonEnlace[i] = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts." + CLAVE_ENLACE[i]), b -> abrirEnlace(urlEnlace[n])).bounds(0, 0, 200, 20).build());
		}
		botonInfo = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.button.info"), b -> { verInfo = !verInfo; desplazamiento = 0; }).bounds(0, 0, 100, 20).build());
		botonActualizar = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.button.refresh"), b -> fuente.refrescar(1_000)).bounds(0, 0, 100, 20).build());
		botonCerrar = addRenderableWidget(Button.builder(Component.translatable("annihilation_alerts.button.close"), b -> onClose()).bounds(0, 0, 100, 20).build());
	}

	/** Abre un enlace en el navegador, después de que el jugador lo confirme (con la dirección a la vista). */
	private void abrirEnlace(String url) {
		if (url == null || minecraft == null) return;
		minecraft.setScreen(new ConfirmLinkScreen(confirmado -> {
			if (confirmado) Util.getPlatform().openUri(url);
			minecraft.setScreen(this);
		}, url, true));
	}

	private void cambiar(Pestana nueva) {
		if (pestana != nueva) { pestana = nueva; verInfo = false; desplazamiento = 0; }
	}

	@Override
	public void onClose() {
		if (minecraft != null) minecraft.setScreen(anterior);
	}

	@Override
	public boolean isPauseScreen() {
		return false; // en un servidor el juego sigue de todos modos; así tampoco se detiene en un mundo local
	}

	@Override
	public void tick() {
		super.tick();
		Datos d = fuente.datos();
		if (d == null || fuente.edad() > 30_000) {
			fuente.refrescar(5_000);
		} else {
			long ahora = fuente.ahora();
			if (Cuenta.calcular(d, ahora).caducada(d, ahora)) fuente.refrescar(15_000); // llegó la hora: el servidor ya debe tener otro estado
		}
	}

	// ---------- entrada ----------
	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		if (desplazamientoMax > 0) {
			desplazamiento = Math.max(0, Math.min(desplazamientoMax, desplazamiento - vertical * ALTO_FILA * 2));
			return true;
		}
		return super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		int pagina = Math.max(ALTO_FILA, abajo - arriba - 40);
		double antes = desplazamiento;
		switch (evento.key()) {
			case GLFW.GLFW_KEY_UP -> desplazamiento -= ALTO_FILA;
			case GLFW.GLFW_KEY_DOWN -> desplazamiento += ALTO_FILA;
			case GLFW.GLFW_KEY_PAGE_UP -> desplazamiento -= pagina;
			case GLFW.GLFW_KEY_PAGE_DOWN -> desplazamiento += pagina;
			case GLFW.GLFW_KEY_HOME -> desplazamiento = 0;
			case GLFW.GLFW_KEY_END -> desplazamiento = desplazamientoMax;
			default -> { return super.keyPressed(evento); }
		}
		desplazamiento = Math.max(0, Math.min(desplazamientoMax, desplazamiento));
		return desplazamiento != antes || desplazamientoMax > 0;
	}

	// ---------- dibujo ----------
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// El fondo se dibuja en render(): así no se desenfoca ni se oscurece el mundo por detrás.
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, FONDO);
		g.fillGradient(0, 0, width, 100, 0x553B2A8C, 0x00000000);

		ancho = Math.min(width - 24, 460);
		x0 = (width - ancho) / 2;
		arriba = 50;
		abajo = height - 32;
		colocarBotones();

		g.drawString(font, Component.literal("Annihilation ALERTS").withStyle(ChatFormatting.BOLD), x0, 8, MORADO);
		estadoDeConexion(g);

		Datos d = fuente.datos();
		if (pestana == Pestana.ACERCA) {
			desplazamientoMax = 0;
			acerca(g);
		} else if (d == null) {
			desplazamientoMax = 0;
			sinDatos(g);
		} else if (pestana == Pestana.PORTADA) {
			desplazamientoMax = 0;
			portada(g, d);
		} else if (verInfo && d.historial().info() != null) {
			info(g, d.historial().info());
		} else {
			historial(g, d);
		}

		super.render(g, mouseX, mouseY, partialTick); // botones

		Button activo = pestana == Pestana.PORTADA ? botonPortada : pestana == Pestana.HISTORIAL ? botonHistorial : botonAcerca;
		g.fill(activo.getX(), activo.getY() + activo.getHeight() + 2, activo.getX() + activo.getWidth(), activo.getY() + activo.getHeight() + 4, MORADO);
	}

	private void colocarBotones() {
		int arribaBotones = 24;
		botonPortada.setX(x0); botonPortada.setY(arribaBotones);
		botonHistorial.setX(x0 + 104); botonHistorial.setY(arribaBotones);
		botonAcerca.setX(x0 + 208); botonAcerca.setY(arribaBotones);
		botonAcerca.setMessage(pestana == Pestana.ACERCA ? Component.translatable("annihilation_alerts.tab.about").withStyle(ChatFormatting.BOLD) : Component.translatable("annihilation_alerts.tab.about"));
		botonPortada.setMessage(pestana == Pestana.PORTADA ? Component.translatable("annihilation_alerts.tab.home").withStyle(ChatFormatting.BOLD) : Component.translatable("annihilation_alerts.tab.home"));
		botonHistorial.setMessage(pestana == Pestana.HISTORIAL ? Component.translatable("annihilation_alerts.tab.history").withStyle(ChatFormatting.BOLD) : Component.translatable("annihilation_alerts.tab.history"));

		Datos d = fuente.datos();
		boolean hayInfo = pestana == Pestana.HISTORIAL && d != null && d.historial().info() != null;
		botonInfo.visible = hayInfo;
		botonInfo.active = hayInfo;
		botonInfo.setMessage(Component.translatable(verInfo ? "annihilation_alerts.button.events" : "annihilation_alerts.button.info"));

		colocarEnlaces();

		int n = hayInfo ? 3 : 2;
		int w = 100, hueco = 4, total = n * w + (n - 1) * hueco;
		int x = (width - total) / 2, y = height - 26;
		if (hayInfo) { botonInfo.setX(x); botonInfo.setY(y); x += w + hueco; }
		botonActualizar.setX(x); botonActualizar.setY(y); x += w + hueco;
		botonCerrar.setX(x); botonCerrar.setY(y);
	}

	/** Arriba a la derecha: "Cargando…" o, si la última actualización falló, el aviso con la antigüedad de lo que se ve. */
	private void estadoDeConexion(GuiGraphics g) {
		Fuente.Falla falla = fuente.falla();
		String texto = null;
		int color = APAGADO;
		if (fuente.cargando()) {
			texto = tr("status.loading");
		} else if (falla != null && fuente.datos() != null) {
			texto = tr("status.stale", Formato.corta(fuente.edad()) == null ? "0 min" : Formato.corta(fuente.edad()));
			color = AMBAR;
		}
		if (texto != null) g.drawString(font, texto, x0 + ancho - font.width(texto), 10, color);
	}

	private void sinDatos(GuiGraphics g) {
		Fuente.Falla falla = fuente.falla();
		int cx = width / 2, y = (arriba + abajo) / 2 - 10;
		if (falla == null) {
			g.drawCenteredString(font, tr("status.loading"), cx, y, APAGADO);
			return;
		}
		g.drawCenteredString(font, tr("error.title"), cx, y, ROJO);
		String detalle = switch (falla.tipo()) {
			case SIN_CONEXION -> tr("error.offline");
			case TIEMPO_AGOTADO -> tr("error.timeout");
			case HTTP -> tr("error.http", falla.detalle());
			case FORMATO -> tr("error.format");
		};
		g.drawCenteredString(font, detalle, cx, y + 13, TEXTO);
		g.drawCenteredString(font, tr("error.retry"), cx, y + 26, APAGADO);
	}

	// ---------- pestaña Annihilation ----------
	private void portada(GuiGraphics g, Datos d) {
		long ahora = fuente.ahora();
		Cuenta c = Cuenta.calcular(d, ahora);
		int cx = width / 2, y = arriba + 4;

		if (c.modo() == Cuenta.Modo.SIN_DATOS) {
			g.drawCenteredString(font, tr("home.none.title"), cx, y + 20, TEXTO);
			g.drawCenteredString(font, tr("home.none.note"), cx, y + 34, APAGADO);
			return;
		}

		String etiqueta; String titulo; int color;
		switch (c.modo()) {
			case EN_CURSO -> { etiqueta = tr("mode.live"); titulo = tr("head.live"); color = ROJO; }
			case CONFIRMADO -> { etiqueta = tr("mode.confirmed"); titulo = tr("head.confirmed"); color = VERDE; }
			default -> { etiqueta = tr("mode.estimated"); titulo = tr("head.estimated"); color = MORADO; }
		}
		g.drawCenteredString(font, etiqueta + "  -  Prelude to Annihilation", cx, y, color);
		y += 15;
		g.drawCenteredString(font, titulo, cx, y, TEXTO);
		y += 15;

		String grande = c.modo() == Cuenta.Modo.EN_CURSO ? tr("big.live") : Formato.reloj(c.faltan(ahora));
		textoGrande(g, grande, cx, y, 3f, color);
		y += ALTO_TEXTO * 3 + 8;

		switch (c.mensaje()) {
			case COMENZANDO -> { g.drawCenteredString(font, tr("msg.starting"), cx, y, AMBAR); y += 12; }
			case CUALQUIER_MOMENTO -> { g.drawCenteredString(font, tr("msg.anytime"), cx, y, AMBAR); y += 12; }
			case ACTUALIZANDO -> { g.drawCenteredString(font, tr("msg.updating"), cx, y, APAGADO); y += 12; }
			default -> { }
		}

		if (c.modo() == Cuenta.Modo.EN_CURSO) {
			g.drawCenteredString(font, tr("line.started_ago", Formato.duracion(ahora - c.objetivo())), cx, y, TEXTO);
		} else {
			String prefijo = c.modo() == Cuenta.Modo.ESTIMADO ? "~ " : "";
			g.drawCenteredString(font, prefijo + Formato.fecha(c.objetivo(), idioma, zona), cx, y, TEXTO);
		}
		y += 11;
		g.drawCenteredString(font, tr("line.zone", zona.getId()), cx, y, APAGADO);
		y += 11;
		if (c.modo() == Cuenta.Modo.CONFIRMADO) { g.drawCenteredString(font, tr("line.confirmed_note"), cx, y, APAGADO); y += 11; }
		if (c.rango() != null) {
			g.drawCenteredString(font, tr("line.range", Formato.fechaCorta(c.rango().desde(), idioma, zona), Formato.fechaCorta(c.rango().hasta(), idioma, zona)), cx, y, APAGADO);
			y += 11;
		}
		if (c.siguiente() != null) {
			g.drawCenteredString(font, tr("line.next_estimate", Formato.fechaCorta(c.siguiente().estimado(), idioma, zona)), cx, y, APAGADO);
			y += 11;
		}
		y += 8;

		// Últimos eventos (los que quepan en la pantalla)
		if (!d.ultimos().isEmpty()) {
			int filas = Math.min(d.ultimos().size(), Math.max(0, (abajo - y - 18) / ALTO_FILA));
			if (filas > 0) {
				tarjeta(g, x0, y, ancho, 18 + filas * ALTO_FILA);
				g.drawString(font, tr("last.title"), x0 + 6, y + 5, MORADO);
				int fy = y + 17;
				for (int i = 0; i < filas; i++) {
					Datos.Ultimo u = d.ultimos().get(i);
					String hace = Formato.corta(ahora - u.inicio());
					g.drawString(font, Formato.fecha(u.inicio(), idioma, zona), x0 + 6, fy, TEXTO);
					g.drawString(font, hace == null ? tr("last.now") : tr("last.ago", hace), x0 + ancho * 31 / 100, fy, APAGADO);
					if (u.intervalo() != null) {
						String gap = recortar(tr("last.gap", Formato.duracion(u.intervalo())), ancho * 52 / 100);
						g.drawString(font, gap, x0 + ancho - 6 - font.width(gap), fy, APAGADO);
					}
					fy += ALTO_FILA;
				}
			}
		}
	}

	// ---------- pestaña About ----------
	private int anchoTextoAbout() { return Math.min(ancho - 20, 320); }

	/** Línea (y) donde empieza el primer botón de enlace; la usan el dibujo y la colocación de los botones. */
	private int yEnlaces() {
		int lineas = font.split(Component.translatable("annihilation_alerts.about.description"), anchoTextoAbout()).size();
		return arriba + 6 + 26 + 12 + 18 + lineas * 11 + 10;
	}

	private void acerca(GuiGraphics g) {
		int cx = width / 2, y = arriba + 6;
		textoGrande(g, "Annihilation ALERTS", cx, y, 2f, MORADO);
		y += 26;
		g.drawCenteredString(font, tr("about.version", Contexto.version()), cx, y, APAGADO);
		y += 12;
		g.drawCenteredString(font, tr("about.author", Contexto.AUTOR), cx, y, TEXTO);
		y += 18;
		for (FormattedCharSequence linea : font.split(Component.translatable("annihilation_alerts.about.description"), anchoTextoAbout())) {
			g.drawCenteredString(font, linea, cx, y, APAGADO);
			y += 11;
		}
		g.drawCenteredString(font, tr("about.disclaimer"), cx, abajo - 12, APAGADO);
	}

	/** Los botones de enlace solo se ven en About, y solo los que tienen dirección (el sitio web siempre). */
	private void colocarEnlaces() {
		Datos d = fuente.datos();
		Datos.Enlaces e = d == null ? null : d.enlaces();
		urlEnlace[0] = Contexto.SITIO;
		urlEnlace[1] = e == null ? null : e.discord();
		urlEnlace[2] = e != null && e.github() != null ? e.github() : "https://github.com/xChino98/Annihilation-ALERTS";
		urlEnlace[3] = e == null ? null : e.cafe();
		int y = yEnlaces();
		for (int i = 0; i < botonEnlace.length; i++) {
			boolean ver = pestana == Pestana.ACERCA && urlEnlace[i] != null;
			botonEnlace[i].visible = ver;
			botonEnlace[i].active = ver;
			if (ver) {
				botonEnlace[i].setX((width - botonEnlace[i].getWidth()) / 2);
				botonEnlace[i].setY(y);
				y += 24;
			}
		}
	}

	// ---------- pestaña Historial ----------
	private void historial(GuiGraphics g, Datos d) {
		Datos.Historial h = d.historial();
		int y = arriba;
		if (h.total() == 0 || h.eventos().isEmpty()) {
			desplazamientoMax = 0;
			g.drawCenteredString(font, tr("history.empty"), width / 2, y + 30, APAGADO);
			return;
		}

		// Resumen
		tarjeta(g, x0, y, ancho, 30);
		Datos.Resumen r = h.resumen();
		String[][] cifras = {
			{String.valueOf(h.total()), tr("stat.total")},
			{r.promedio() == null ? "-" : Formato.duracion(r.promedio()), tr("stat.average")},
			{r.corto() == null ? "-" : Formato.duracion(r.corto()), tr("stat.shortest")},
			{r.largo() == null ? "-" : Formato.duracion(r.largo()), tr("stat.longest")},
			{r.medidos() == 0 ? "-" : Math.round(100.0 * r.enRango() / r.medidos()) + "% (" + r.enRango() + "/" + r.medidos() + ")", tr("stat.inrange")},
		};
		int celda = ancho / cifras.length;
		for (int i = 0; i < cifras.length; i++) {
			int cx = x0 + i * celda + 6;
			g.drawString(font, recortar(cifras[i][0], celda - 8), cx, y + 5, TEXTO);
			g.drawString(font, recortar(cifras[i][1], celda - 8), cx, y + 17, APAGADO);
		}
		y += 36;
		g.drawString(font, recortar(tr("history.note"), ancho), x0, y, APAGADO);
		y += 13;

		// Encabezado de la tabla
		int interior = ancho - 12;
		int[] col = {0, interior * 7 / 100, interior * 34 / 100, interior * 55 / 100, interior * 79 / 100, interior * 92 / 100};
		int tx = x0 + 6;
		g.fill(x0, y - 2, x0 + ancho, y + ALTO_TEXTO + 2, TARJETA);
		g.drawString(font, "#", tx + col[1] - 4 - font.width("#"), y, APAGADO);
		g.drawString(font, tr("col.start"), tx + col[1] + 4, y, APAGADO);
		g.drawString(font, recortar(tr("col.gap"), col[3] - col[2] - 4), tx + col[2], y, APAGADO);
		g.drawString(font, recortar(tr("col.forecast"), col[4] - col[3] - 4), tx + col[3], y, APAGADO);
		g.drawString(font, recortar(tr("col.diff"), col[5] - col[4] - 4), tx + col[4], y, APAGADO);
		y += ALTO_TEXTO + 4;

		// Filas con desplazamiento
		int regionAlto = Math.max(ALTO_FILA, abajo - y);
		int total = h.eventos().size() * ALTO_FILA;
		desplazamientoMax = Math.max(0, total - regionAlto);
		desplazamiento = Math.max(0, Math.min(desplazamientoMax, desplazamiento));
		int inicio = (int) desplazamiento;
		g.enableScissor(x0, y, x0 + ancho, y + regionAlto);
		for (int i = 0; i < h.eventos().size(); i++) {
			int fy = y + i * ALTO_FILA - inicio;
			if (fy + ALTO_FILA < y || fy > y + regionAlto) continue;
			Datos.Evento e = h.eventos().get(i);
			if (i % 2 == 0) g.fill(x0, fy - 1, x0 + ancho, fy + ALTO_FILA - 1, FRANJA);
			String n = String.valueOf(e.n());
			g.drawString(font, n, tx + col[1] - 4 - font.width(n), fy, APAGADO);
			g.drawString(font, recortar(Formato.fecha(e.inicio(), idioma, zona), col[2] - col[1] - 8), tx + col[1] + 4, fy, TEXTO);
			g.drawString(font, e.intervalo() == null ? "-" : recortar(Formato.duracion(e.intervalo()), col[3] - col[2] - 4), tx + col[2], fy, TEXTO);
			Datos.Pronostico p = e.pronostico();
			if (p == null) {
				g.drawString(font, "-", tx + col[3], fy, APAGADO);
				g.drawString(font, "-", tx + col[4], fy, APAGADO);
			} else {
				int color = p.enRango() ? VERDE : ROJO;
				g.drawString(font, recortar(Formato.fechaCorta(p.estimado(), idioma, zona), col[4] - col[3] - 4), tx + col[3], fy, TEXTO);
				g.drawString(font, Formato.diferencia(p.error()), tx + col[4], fy, color);
				g.fill(tx + col[5] + 2, fy + 1, tx + col[5] + 8, fy + 7, color);
			}
		}
		g.disableScissor();
		barraDeDesplazamiento(g, y, regionAlto, total);
	}

	// ---------- ficha del evento ----------
	private void info(GuiGraphics g, Datos.Info i) {
		int anchoTexto = ancho - 16;
		List<Linea> lineas = new ArrayList<>();
		lineas.addAll(Linea.de(font, tr("info.title"), MORADO, anchoTexto, true));
		if (i.nombre() != null) lineas.addAll(Linea.de(font, i.nombre(), TEXTO, anchoTexto, false));
		if (i.lore() != null) lineas.addAll(Linea.de(font, i.lore(), APAGADO, anchoTexto, false));
		List<String> meta = new ArrayList<>();
		if (i.dificultad() != null) meta.add(tr("info.difficulty", i.dificultad()));
		if (i.nivel() != null) meta.add(tr("info.level", i.nivel()));
		if (i.duracion() != null) meta.add(tr("info.duration", i.duracion()));
		if (!meta.isEmpty()) lineas.addAll(Linea.de(font, String.join("  -  ", meta), TEXTO, anchoTexto, false));
		if (!i.requisitos().isEmpty()) {
			lineas.addAll(Linea.de(font, tr("info.requirements"), MORADO, anchoTexto, true));
			for (Datos.Requisito r : i.requisitos()) lineas.addAll(Linea.de(font, "- " + (r.tipo() == null ? "?" : r.tipo()) + (r.valor() == null ? "" : ": " + r.valor()), TEXTO, anchoTexto, false));
		}
		if (!i.recompensas().isEmpty()) {
			lineas.addAll(Linea.de(font, tr("info.rewards"), MORADO, anchoTexto, true));
			for (Datos.Recompensa r : i.recompensas()) lineas.addAll(Linea.de(font, tr("info.reward_line", r.nivel(), String.join(", ", r.lista())), TEXTO, anchoTexto, false));
		}
		if (!i.ubicaciones().isEmpty()) {
			lineas.addAll(Linea.de(font, tr("info.locations"), MORADO, anchoTexto, true));
			for (Datos.Ubicacion u : i.ubicaciones()) {
				String s = "X " + u.x() + (u.y() == null ? "" : ", Y " + u.y()) + ", Z " + u.z() + (u.radio() == null ? "" : " (" + tr("info.radius", u.radio()) + ")");
				lineas.addAll(Linea.de(font, s, TEXTO, anchoTexto, false));
			}
		}

		int y = arriba, regionAlto = Math.max(ALTO_FILA, abajo - y);
		int total = lineas.size() * (ALTO_TEXTO + 2) + 12;
		desplazamientoMax = Math.max(0, total - regionAlto);
		desplazamiento = Math.max(0, Math.min(desplazamientoMax, desplazamiento));
		tarjeta(g, x0, y, ancho, regionAlto);
		g.enableScissor(x0, y, x0 + ancho, y + regionAlto);
		int ly = y + 6 - (int) desplazamiento;
		for (Linea l : lineas) {
			if (ly + ALTO_TEXTO >= y && ly <= y + regionAlto) g.drawString(font, l.texto(), x0 + 8, ly, l.color());
			ly += ALTO_TEXTO + 2;
		}
		g.disableScissor();
		barraDeDesplazamiento(g, y, regionAlto, total);
	}

	/** Una línea de texto ya partida al ancho disponible. */
	private record Linea(FormattedCharSequence texto, int color) {
		static List<Linea> de(net.minecraft.client.gui.Font font, String s, int color, int ancho, boolean negrita) {
			Component c = negrita ? Component.literal(s).withStyle(ChatFormatting.BOLD) : Component.literal(s);
			List<Linea> out = new ArrayList<>();
			for (FormattedCharSequence parte : font.split(c, ancho)) out.add(new Linea(parte, color));
			return out;
		}
	}

	// ---------- utilidades de dibujo ----------
	private void tarjeta(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, BORDE);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, TARJETA);
	}

	private void barraDeDesplazamiento(GuiGraphics g, int y, int regionAlto, int total) {
		if (desplazamientoMax <= 0) return;
		int alto = Math.max(12, regionAlto * regionAlto / total);
		int pos = y + (int) ((regionAlto - alto) * (desplazamiento / desplazamientoMax));
		int x = x0 + ancho - 3;
		g.fill(x, y, x + 2, y + regionAlto, BORDE);
		g.fill(x, pos, x + 2, pos + alto, MORADO);
	}

	/** Texto centrado y ampliado (la cuenta regresiva). */
	private void textoGrande(GuiGraphics g, String s, int centroX, int y, float escala, int color) {
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate((float) centroX, (float) y);
		pose.scale(escala, escala);
		g.drawString(font, s, -font.width(s) / 2, 0, color);
		pose.popMatrix();
	}

	/** Acorta el texto con "…" si no cabe en el ancho dado. */
	private String recortar(String s, int maxAncho) {
		if (maxAncho <= 0) return "";
		if (font.width(s) <= maxAncho) return s;
		String puntos = "...";
		int fin = s.length();
		while (fin > 0 && font.width(s.substring(0, fin)) + font.width(puntos) > maxAncho) fin--;
		return s.substring(0, fin) + puntos;
	}
}
