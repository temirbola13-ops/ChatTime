package ru.temirbola.chattime.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.network.message.MessageSignatureData;
import net.minecraft.network.message.MessageIndicator;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.temirbola.chattime.ChatTimeClient;
import ru.temirbola.chattime.ChatTimeConfig;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Mixin(ChatHud.class)
public class ChatHudMixin {
    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/client/network/message/MessageSignatureData;Lnet/minecraft/network/message/MessageIndicator;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Text chattime$addTimestamp(Text message) {
        ChatTimeConfig c = ChatTimeClient.CONFIG;
        if (c == null || !c.enabled || message == null) return message;
        String raw = message.getString();
        if (!c.categoryEnabled(raw)) return message;
        String pattern = c.format == null ? "HH:mm:ss" : c.format;
        String time;
        try { time = LocalTime.now(c.getZoneId()).format(DateTimeFormatter.ofPattern(pattern)); }
        catch (Exception e) { time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")); }
        String stamp = (c.bold ? "§l" : "") + c.timeColor + "[" + time + "]" + "§r" + c.separatorColor + c.separator + " §r";
        if (c.position.equals("END")) return message.copy().append(Text.literal(" " + stamp));
        if (c.position.equals("AFTER_NAME")) {
            String s = raw;
            int end = s.indexOf('>');
            if (end > 0 && end < 80) return Text.literal(s.substring(0, end + 1) + " " + stamp).append(Text.literal(s.substring(end + 1)));
        }
        return Text.literal(stamp).append(message);
    }
}
