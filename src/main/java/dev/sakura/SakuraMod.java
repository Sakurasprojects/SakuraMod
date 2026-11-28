package dev.sakura;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sakura.config.SakuraConfig;
import dev.sakura.gui.SakuraHud;
import dev.sakura.gui.SakuraScreen;
import dev.sakura.module.Module;
import dev.sakura.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SakuraMod implements ClientModInitializer {
	public static final String MOD_ID = "sakuramod";
	public static final Logger LOG = LoggerFactory.getLogger("SakuraMod");
	public static final KeyMapping.Category KEY_CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

	private static KeyMapping menuKey;
	private static ClientLevel lastLevel;

	@Override
	public void onInitializeClient() {
		menuKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.sakuramod.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, KEY_CATEGORY));
		for (Module m : ModuleManager.ALL) KeyMappingHelper.registerKeyMapping(m.key());

		SakuraConfig.load();

		ClientTickEvents.END_CLIENT_TICK.register(SakuraMod::onTick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register(dev.sakura.util.BlockUpdates::chunkLoaded);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_UNLOAD.register(dev.sakura.util.BlockUpdates::chunkUnloaded);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), new SakuraHud());
		LOG.info("SakuraMod loaded ({} modules)", ModuleManager.ALL.size());
	}

	private static void onTick(Minecraft mc) {
		ModuleManager.SKYBOX.pollUpload();
		// World change or disconnect: switch everything off so nothing keeps clicking or attacking.
		if (mc.level != lastLevel) {
			if (lastLevel != null) ModuleManager.disableAll();
			ModuleManager.BASE_FINDER.reset();
			ModuleManager.ADV_BASE_FINDER.reset();
			ModuleManager.NEW_CHUNKS.reset();
			ModuleManager.BLOCK_SEARCH.reset();
			ModuleManager.SIGN_FINDER.reset();
			ModuleManager.PLAYER_LOG.reset();
			lastLevel = mc.level;
		}
		if (mc.player == null || mc.level == null) return;

		while (menuKey.consumeClick()) {
			if (mc.gui.screen() == null) mc.gui.setScreen(new SakuraScreen());
		}
		boolean noScreen = mc.gui.screen() == null;
		for (Module m : ModuleManager.ALL) {
			if (m.isHold()) {
				while (m.key().consumeClick()) { /* state follows isDown below */ }
				m.setEnabled(noScreen && m.key().isDown());
			} else {
				while (m.key().consumeClick()) m.toggle();
			}
		}
		for (Module m : ModuleManager.ALL) {
			if (!m.isEnabled()) continue;
			try {
				m.onTick();
			} catch (RuntimeException e) {
				LOG.error("Module {} failed, disabling it", m.name(), e);
				m.setEnabled(false);
			}
		}
	}
}
