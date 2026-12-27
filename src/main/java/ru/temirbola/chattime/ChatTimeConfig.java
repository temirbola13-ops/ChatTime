package ru.temirbola.chattime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

public class ChatTimeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Path.of("config", "chattime.json");
    public boolean enabled = true;
    public String format = "HH:mm:ss";
    public String zone = "SYSTEM";
    public String manualOffset = "+03:00";
    public String position = "BEFORE_MESSAGE";
    public String separator = "│";
    public String timeColor = "§7";
    public String separatorColor = "§8";
    public boolean bold = false;
    public boolean ownMessages = true;
    public boolean playerMessages = true;
    public boolean privateMessages = true;
    public boolean systemMessages = true;
    public boolean deathMessages = true;
    public boolean advancementMessages = true;
    public boolean serverMessages = true;
    public boolean commandMessages = true;
    public boolean pluginMessages = true;
    public boolean otherMessages = true;
    public String profile = "По умолчанию";
    public Map<String, ChatTimeConfig> serverProfiles = new LinkedHashMap<>();

    public static ChatTimeConfig load() {
        try {
            if (Files.exists(FILE)) {
                ChatTimeConfig loaded = GSON.fromJson(Files.readString(FILE), ChatTimeConfig.class);
                if (loaded != null) return loaded;
            }
        } catch (Exception e) { ChatTimeClient.LOGGER.error("Не удалось прочитать конфиг ChatTime", e); }
        return new ChatTimeConfig();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) { ChatTimeClient.LOGGER.error("Не удалось сохранить конфиг ChatTime", e); }
    }

    public String activeServerKey() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.getCurrentServerEntry() == null ? "singleplayer" : client.getCurrentServerEntry().address.toLowerCase();
    }

    public ZoneId getZoneId() {
        try {
            if (zone.equalsIgnoreCase("SYSTEM")) return ZoneId.systemDefault();
            if (zone.equalsIgnoreCase("UTC")) return ZoneId.of("UTC");
            if (zone.startsWith("OFFSET:")) return ZoneId.ofOffset("UTC", java.time.ZoneOffset.of(zone.substring(7)));
            return ZoneId.of(zone);
        } catch (Exception ignored) { return ZoneId.systemDefault(); }
    }

    public boolean categoryEnabled(String raw) {
        String s = raw.toLowerCase();
        if (s.contains("advancement") || s.contains("достиж") || s.contains("получил достижение")) return advancementMessages;
        if (s.contains(" was slain") || s.contains("убит") || s.contains("погиб") || s.contains("died")) return deathMessages;
        if (s.startsWith("[msg]") || s.startsWith("[tell]") || s.startsWith("[whisper]")) return privateMessages;
        if (s.startsWith("/") || s.contains("executed command")) return commandMessages;
        if (s.startsWith("[server]") || s.startsWith("[сервер]")) return serverMessages;
        if (s.startsWith("[plugin]") || s.startsWith("[плагин]")) return pluginMessages;
        if (s.startsWith("<") || s.contains(": ")) return playerMessages;
        if (s.contains("you") || s.contains("вы")) return ownMessages;
        if (s.contains("system") || s.contains("система")) return systemMessages;
        return otherMessages;
    }
}
