package dev.dailywatch.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Client screenshots of the first-person offhand watch.
 * Run with {@code ./gradlew runClientGameTest}.
 */
@SuppressWarnings("UnstableApiUsage")
public class DailyWatchClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.FIRST_PERSON);
				client.options.bobView().set(false);
				client.options.fov().set(70);
			});

			world.getServer().runCommand("time set 6000");
			// Chat from /time sits over the offhand; wait for it to fade.
			context.waitTicks(120);

			equip(world, EquipmentSlot.OFFHAND, new ItemStack(Items.CLOCK));
			equip(world, EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			sync(context, world);

			boolean punchy = FabricLoader.getInstance().isModLoaded("punchy");
			String prefix = punchy ? "punchy-" : "vanilla-";

			setMainArm(context, HumanoidArm.RIGHT);
			lookForward(context);
			sync(context, world);
			context.takeScreenshot(prefix + "offhand-watch-gameplay");

			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "offhand-watch-right-handed");

			setMainArm(context, HumanoidArm.LEFT);
			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "offhand-watch-left-handed");

			// Main-hand clock must stay the vanilla item sprite.
			setMainArm(context, HumanoidArm.RIGHT);
			equip(world, EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			equip(world, EquipmentSlot.MAINHAND, new ItemStack(Items.CLOCK));
			sync(context, world);
			context.takeScreenshot(prefix + "mainhand-clock-vanilla");

			// 7:00 PM pose for hand placement.
			equip(world, EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			equip(world, EquipmentSlot.OFFHAND, new ItemStack(Items.CLOCK));
			world.getServer().runCommand("time set 13000");
			context.waitTicks(120);
			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "offhand-watch-7pm");

			// Third person: other viewers with the mod see the watch on the wrist.
			world.getServer().runCommand("time set 6000");
			context.waitTicks(40);
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				if (client.player != null) {
					client.player.setYRot(140.0F);
					client.player.setXRot(10.0F);
				}
			});
			sync(context, world);
			context.takeScreenshot(prefix + "third-person-watch-back");

			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				if (client.player != null) {
					client.player.setYRot(200.0F);
					client.player.setXRot(5.0F);
				}
			});
			sync(context, world);
			context.takeScreenshot(prefix + "third-person-watch-front");

			// Evening lavender: sleep becomes available at overworld tick 12523.
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			world.getServer().runCommand("time set 12522");
			world.getServer().runCommand("time pause");
			context.waitTicks(8);
			lookAtWrist(context);
			sync(context, world);
			world.getServer().runCommand("time set 12523");
			context.waitTicks(16);
			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "glow-evening-lavender");

			context.waitTicks(70);
			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "glow-faded-ivory");

			// Morning gold: exposed zombies can burn at overworld tick 23478.
			world.getServer().runCommand("time set 23477");
			context.waitTicks(8);
			lookAtWrist(context);
			sync(context, world);
			world.getServer().runCommand("time set 23478");
			context.waitTicks(16);
			lookAtWrist(context);
			sync(context, world);
			context.takeScreenshot(prefix + "glow-morning-gold");
			world.getServer().runCommand("time resume");
		}
	}

	private static void equip(TestSingleplayerContext world, EquipmentSlot slot, ItemStack stack) {
		world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			player.setItemSlot(slot, stack.copy());
		});
	}

	private static void setMainArm(ClientGameTestContext context, HumanoidArm arm) {
		context.runOnClient(client -> {
			client.options.mainHand().set(arm);
			if (client.player != null) {
				client.player.setMainArm(arm);
			}
		});
	}

	private static void lookAtWrist(ClientGameTestContext context) {
		context.runOnClient(client -> {
			if (client.player != null) {
				client.player.setXRot(12.0F);
			}
		});
	}

	private static void lookForward(ClientGameTestContext context) {
		context.runOnClient(client -> {
			if (client.player != null) {
				client.player.setXRot(0.0F);
			}
		});
	}

	private static void sync(ClientGameTestContext context, TestSingleplayerContext world) {
		context.waitTick();
		world.getConnection().waitForClientboundPackets();
		// Let the gamemode chat line fade so it does not cover the wrist.
		context.waitTicks(8);
		world.getConnection().waitForChunksRender();
	}
}
