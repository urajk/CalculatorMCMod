package com.SimpleCalc.client;

import com.SimpleCalc.simpleCalc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;

public class CalcClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(
					ClientCommands.literal("calc")
							.executes(context -> {
								simpleCalc.LOGGER.info("setScreen called successfully");
								Minecraft client = Minecraft.getInstance();
								client.execute(() -> client.setScreen(new CalcScreen()));
								return 1;
							})
			);
		});
	}
}