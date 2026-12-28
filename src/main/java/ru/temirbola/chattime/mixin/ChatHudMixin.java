package ru.temirbola.chattime.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.temirbola.chattime.ChatTimeClient;
import ru.temirbola.chattime.ChatTimeConfig;
import ru.temirbola.chattime.ChatTimeMessageData;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    @Shadow @Final private List<ChatHudLine> messages;
    @Shadow private void refresh() {}

    @Unique
    private final Map<ChatHudLine, ChatTimeMessageData> chattime$trackedMessages = new IdentityHashMap<>();
    @Unique
    private int chattime$lastAppliedFingerprint = Integer.MIN_VALUE;
    @Unique
    private int chattime$messageVersion;
    @Unique
    private int chattime$lastPrunedVersion = -1;

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private ChatHudLine chattime$captureMessage(ChatHudLine line) {
        if (line == null) return null;

        ChatTimeMessageData data = chattime$trackedMessages.get(line);
        if (data == null) {
            // Capture the instant when Minecraft inserts the message into the local chat history.
            data = new ChatTimeMessageData(line.content(), Instant.now());
        }

        ChatHudLine result = chattime$buildLine(line, data, ChatTimeClient.CONFIG);
        chattime$trackedMessages.put(result, data);
        chattime$messageVersion++;
        return result;
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",
            at = @At("HEAD")
    )
    private void chattime$refreshOldMessages(DrawContext context, TextRenderer textRenderer,
                                             int currentTick, int mouseX, int mouseY,
                                             boolean interactable, boolean expanded, CallbackInfo ci) {
        ChatTimeConfig config = ChatTimeClient.CONFIG;
        if (config == null) return;

        int fingerprint = config.renderFingerprint();
        if (fingerprint != chattime$lastAppliedFingerprint) {
            Map<ChatHudLine, ChatTimeMessageData> updated = new IdentityHashMap<>();
            for (int i = 0; i < messages.size(); i++) {
                ChatHudLine current = messages.get(i);
                ChatTimeMessageData data = chattime$trackedMessages.get(current);
                if (data == null) continue;

                ChatHudLine replacement = chattime$buildLine(current, data, config);
                messages.set(i, replacement);
                updated.put(replacement, data);
            }

            chattime$trackedMessages.clear();
            chattime$trackedMessages.putAll(updated);
            chattime$lastAppliedFingerprint = fingerprint;
            refresh();
            chattime$lastPrunedVersion = chattime$messageVersion;
            return;
        }

        if (chattime$messageVersion != chattime$lastPrunedVersion) {
            Map<ChatHudLine, ChatTimeMessageData> active = new IdentityHashMap<>();
            for (ChatHudLine line : messages) {
                ChatTimeMessageData data = chattime$trackedMessages.get(line);
                if (data != null) active.put(line, data);
            }
            chattime$trackedMessages.clear();
            chattime$trackedMessages.putAll(active);
            chattime$lastPrunedVersion = chattime$messageVersion;
        }
    }

    @Inject(method = "clear(Z)V", at = @At("HEAD"))
    private void chattime$clearTrackedMessages(boolean clearHistory, CallbackInfo ci) {
        chattime$trackedMessages.clear();
        chattime$messageVersion++;
        chattime$lastPrunedVersion = chattime$messageVersion;
    }

    @Inject(method = "reset()V", at = @At("HEAD"))
    private void chattime$resetTrackedMessages(CallbackInfo ci) {
        chattime$trackedMessages.clear();
        chattime$messageVersion++;
        chattime$lastPrunedVersion = chattime$messageVersion;
    }

    @Inject(
            method = "removeMessage(Lnet/minecraft/network/message/MessageSignatureData;)V",
            at = @At("HEAD")
    )
    private void chattime$markRemoval(MessageSignatureData signature, CallbackInfo ci) {
        chattime$messageVersion++;
    }

    @Unique
    private ChatHudLine chattime$buildLine(ChatHudLine line, ChatTimeMessageData data, ChatTimeConfig config) {
        Text rendered = data.originalText();
        if (config != null && config.enabled && config.categoryEnabled(data.originalText().getString())) {
            rendered = chattime$decorate(data.originalText(), data.receivedAt(), config);
        }
        return new ChatHudLine(line.creationTick(), rendered, line.signature(), line.indicator());
    }

    @Unique
    private Text chattime$decorate(Text original, Instant receivedAt, ChatTimeConfig config) {
        String formatted;
        try {
            formatted = DateTimeFormatter.ofPattern(config.format)
                    .format(ZonedDateTime.ofInstant(receivedAt, config.getZoneId()));
        } catch (Exception exception) {
            formatted = DateTimeFormatter.ofPattern("HH:mm:ss")
                    .format(ZonedDateTime.ofInstant(receivedAt, config.getZoneId()));
        }

        String separator = config.separator == null ? "│" : config.separator;
        String timeColor = config.timeColor == null ? "§7" : config.timeColor;
        String separatorColor = config.separatorColor == null ? "§8" : config.separatorColor;
        String stamp = (config.bold ? "§l" : "") + timeColor + "[" + formatted + "]§r"
                + separatorColor + separator + " §r";

        if ("END".equals(config.position)) {
            return original.copy().append(Text.literal(" " + stamp));
        }

        if ("AFTER_NAME".equals(config.position)) {
            String raw = original.getString();
            int end = raw.indexOf('>');
            if (end > 0 && end < 80) {
                return Text.literal(raw.substring(0, end + 1) + " " + stamp
                        + raw.substring(end + 1));
            }
            int colon = raw.indexOf(": ");
            if (colon > 0 && colon < 40) {
                return Text.literal(raw.substring(0, colon + 1) + " " + stamp
                        + raw.substring(colon + 1));
            }
        }

        return Text.literal(stamp).append(original.copy());
    }
}
