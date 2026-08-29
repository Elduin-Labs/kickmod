package com.kickmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class KickModClient implements ClientModInitializer {
    /** Categories are Identifier-keyed records now; the label comes from key.category.<ns>.<path>. */
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(KickMod.MOD_ID, "general"));

    private static KeyBinding kickKey;

    @Override
    public void onInitializeClient() {
        kickKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.kickmod.kick",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_X,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // wasPressed() drains the queue, so hold-to-kick works and the
            // server-side cooldown decides the actual rate.
            while (kickKey.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(KickPayload.INSTANCE);
                }
            }
        });
    }
}
