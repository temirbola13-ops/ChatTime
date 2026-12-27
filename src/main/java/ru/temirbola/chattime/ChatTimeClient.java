package ru.temirbola.chattime;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChatTimeClient implements ClientModInitializer {
    public static final String MOD_ID = "chattime";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ChatTimeConfig CONFIG;
    private static KeyBinding openSettings;

    @Override public void onInitializeClient() {
        CONFIG = ChatTimeConfig.load();
        openSettings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chattime.open_settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O,
                KeyBinding.Category.create(net.minecraft.util.Identifier.of(MOD_ID, "general"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSettings.wasPressed()) client.setScreen(new ChatTimeScreen(client.currentScreen));
        });
        LOGGER.info("ChatTime загружен");
    }
}
