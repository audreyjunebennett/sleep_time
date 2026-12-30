package dev.dailywatch.client;

import dev.dailywatch.client.compat.PunchyCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DailyWatchClient implements ClientModInitializer {
	public static final String MOD_ID = "dailywatch";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LOGGER.info("Daily Watch initialized");
		WatchModels.register();
		ClientTickEvents.END_CLIENT_TICK.register(WatchGlowClient::tick);
		registerThirdPersonLayer();
		// Punchy replaces first-person arms, so vanilla submitArmWithItem never runs.
		// Load the compat class only when Punchy is present: it references PunchyApi.
		if (FabricLoader.getInstance().isModLoaded("punchy")) {
			PunchyCompat.register();
		}
	}

	/**
	 * Third-person watch for the local player in F5 and for other players.
	 * Each viewer draws it locally when they have this mod; no extra packets.
	 */
	@SuppressWarnings({"rawtypes", "unchecked"})
	private static void registerThirdPersonLayer() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer avatarRenderer) {
				helper.register(new WristWatchLayer(avatarRenderer));
			}
		});
	}

	/**
	 * True when Punchy is drawing the offhand this frame. The vanilla mixin
	 * must not also replace that hand, or the watch would be skipped / doubled.
	 * Uses reflection so this class never links Punchy types.
	 */
	public static boolean punchyOwnsOffhand() {
		if (!FabricLoader.getInstance().isModLoaded("punchy")) {
			return false;
		}
		try {
			Class<?> compat = Class.forName("dev.dailywatch.client.compat.PunchyCompat");
			return (Boolean) compat.getMethod("ownsOffhand").invoke(null);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}
}
