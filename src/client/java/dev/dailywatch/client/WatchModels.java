package dev.dailywatch.client;

import java.io.Reader;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;

/**
 * Loads the active watch model from resources so a pack can replace the JSON
 * and texture without a code change. Falls back to the bundled classic model.
 */
public final class WatchModels implements ResourceManagerReloadListener {
	public static final Identifier LISTENER_ID = Identifier.fromNamespaceAndPath(DailyWatchClient.MOD_ID, "watch_model");

	private static volatile WatchModel current = WatchModel.builtin();

	private WatchModels() {
	}

	public static WatchModel current() {
		return current;
	}

	public static void register() {
		current = WatchModel.builtin();
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(LISTENER_ID, new WatchModels());
	}

	@Override
	public void onResourceManagerReload(ResourceManager resourceManager) {
		resourceManager.getResource(WatchModel.RESOURCE).ifPresentOrElse(resource -> {
			try (Reader reader = resource.openAsReader()) {
				current = WatchModel.parse(reader);
				DailyWatchClient.LOGGER.info("Loaded watch model {}", WatchModel.RESOURCE);
			} catch (Exception e) {
				DailyWatchClient.LOGGER.error("Could not load watch model {}, keeping the previous model", WatchModel.RESOURCE, e);
			}
		}, () -> {
			current = WatchModel.builtin();
			DailyWatchClient.LOGGER.warn("Watch model {} is missing, using the bundled classic watch", WatchModel.RESOURCE);
		});
	}
}
