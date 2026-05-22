package com.spawnertracker.client;

import com.spawnertracker.render.SpawnerEspRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderLastCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class SpawnerEspClient implements ClientModInitializer {

    // Toggle keybind — default G
    private static KeyBinding toggleKey;

    // Global toggle state — accessible from the renderer
    public static boolean espEnabled = false;

    @Override
    public void onInitializeClient() {

        // Register the G keybind under its own category
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.spawnertracker.toggle",          // translation key
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G,                      // default: G
            "category.spawnertracker"             // category shown in Controls screen
        ));

        // Check keybind every client tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                espEnabled = !espEnabled;
                String state = espEnabled ? "§aON" : "§cOFF";
                if (client.player != null) {
                    client.player.sendMessage(
                        Text.literal("§6[SpawnerESP] §rTracer & ESP: " + state),
                        true   // true = show in action bar (above hotbar), not chat
                    );
                }
            }
        });

        // Hook into the world render loop — fires after all world geometry
        WorldRenderLastCallback.EVENT.register((context, tickCounter) -> {
            if (!espEnabled) return;
            SpawnerEspRenderer.renderWorld(
                context.matrixStack(),
                tickCounter.getTickDelta(true)
            );
        });
    }
}
