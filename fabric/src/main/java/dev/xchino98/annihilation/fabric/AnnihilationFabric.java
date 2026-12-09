package dev.xchino98.annihilation.fabric;

import dev.xchino98.annihilation.Contexto;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Entrada de la versión para Fabric: registra /annihilation y abre la pantalla al final del tick. */
public final class AnnihilationFabric implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		String version = FabricLoader.getInstance().getModContainer(Contexto.ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
		Contexto.iniciar(FabricLoader.getInstance().getConfigDir(), version);

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registro) -> dispatcher.register(Contexto.comando(ClientCommandManager::literal)));
		ClientTickEvents.END_CLIENT_TICK.register(Contexto::alFinalDelTick);
	}
}
