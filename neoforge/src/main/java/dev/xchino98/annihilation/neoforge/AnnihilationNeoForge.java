package dev.xchino98.annihilation.neoforge;

import dev.xchino98.annihilation.Contexto;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Entrada de la versión para NeoForge (solo cliente): registra /annihilation y abre la pantalla al final del tick. */
@Mod(value = Contexto.ID, dist = Dist.CLIENT)
public final class AnnihilationNeoForge {
	public AnnihilationNeoForge(ModContainer contenedor) {
		Contexto.iniciar(FMLPaths.CONFIGDIR.get(), contenedor.getModInfo().getVersion().toString());
		NeoForge.EVENT_BUS.addListener(AnnihilationNeoForge::registrarComandos);
		NeoForge.EVENT_BUS.addListener(AnnihilationNeoForge::alFinalDelTick);
	}

	private static void registrarComandos(RegisterClientCommandsEvent evento) {
		evento.getDispatcher().register(Contexto.comando(Commands::literal));
	}

	private static void alFinalDelTick(ClientTickEvent.Post evento) {
		Contexto.alFinalDelTick(Minecraft.getInstance());
	}
}
