package com.kickmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class KickModClient implements ClientModInitializer {
    /** Categories are Identifier-keyed records now; the label comes from key.category.<ns>.<path>. */
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(KickMod.MOD_ID, "general"));

    private static KeyMapping kickKey;

    @Override
    public void onInitializeClient() {
        kickKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.kickmod.kick",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_X,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // consumeClick() drains the queue, so hold-to-kick works and the
            // server-side cooldown decides the actual rate.
            while (kickKey.consumeClick()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(KickPayload.INSTANCE);
                }
            }
        });
    }
}
