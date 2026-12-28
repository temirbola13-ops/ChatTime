package ru.temirbola.chattime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Objects;

public class ChatTimeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Path.of("config", "chattime.json");

    public boolean enabled = true;
    public String format = "HH:mm:ss";
    public String zone = "SYSTEM";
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

    public static ChatTimeConfig load() {
        try {
            if (Files.exists(FILE)) {
                ChatTimeConfig loaded = GSON.fromJson(Files.readString(FILE), ChatTimeConfig.class);
                if (loaded != null) {
                    loaded.normalize();
                    return loaded;
                }
            }
        } catch (Exception e) {
            ChatTimeClient.LOGGER.error("Не удалось прочитать конфиг ChatTime", e);
        }
        return new ChatTimeConfig();
    }

    public void save() {
        normalize();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            ChatTimeClient.LOGGER.error("Не удалось сохранить конфиг ChatTime", e);
        }
    }

    public void normalize() {
        if (format == null || !Objects.equals(format, "HH") &&
                !Objects.equals(format, "HH:mm") &&
                !Objects.equals(format, "HH:mm:ss") &&
                !Objects.equals(format, "hh:mm a")) {
            format = "HH:mm:ss";
        }
        if (zone == null || zone.isBlank()) zone = "SYSTEM";
        if (position == null || !position.equals("BEFORE_MESSAGE") &&
                !position.equals("AFTER_NAME") && !position.equals("END")) {
            position = "BEFORE_MESSAGE";
        }
        if (separator == null || separator.isBlank()) separator = "│";
        if (!isColorCode(timeColor)) timeColor = "§7";
        if (!isColorCode(separatorColor)) separatorColor = "§8";
        if (getZoneId() == null) zone = "SYSTEM";
    }

    private boolean isColorCode(String value) {
        return value != null && (value.equals("§0") || value.equals("§1") ||
                value.equals("§2") || value.equals("§3") || value.equals("§4") ||
                value.equals("§5") || value.equals("§6") || value.equals("§7") ||
                value.equals("§8") || value.equals("§9") || value.equals("§a") ||
                value.equals("§b") || value.equals("§c") || value.equals("§d") ||
                value.equals("§e") || value.equals("§f"));
    }

    public ZoneId getZoneId() {
        try {
            if (zone == null || zone.equalsIgnoreCase("SYSTEM")) return ZoneId.systemDefault();
            if (zone.equalsIgnoreCase("UTC")) return ZoneId.of("UTC");
            if (zone.startsWith("OFFSET:")) {
                return ZoneId.ofOffset("UTC", java.time.ZoneOffset.of(zone.substring(7)));
            }
            return ZoneId.of(zone);
        } catch (Exception ignored) {
            return ZoneId.systemDefault();
        }
    }

    public String zoneLabel() {
        if (zone == null || zone.equals("SYSTEM")) return "Системный";
        if (zone.equals("UTC")) return "UTC";
        if (zone.startsWith("OFFSET:")) return "UTC " + zone.substring(7);
        return switch (zone) {
            case "Europe/Moscow" -> "Москва";
            case "Europe/London" -> "Лондон";
            case "Europe/Amsterdam" -> "Амстердам";
            case "Asia/Tokyo" -> "Токио";
            case "America/New_York" -> "Нью-Йорк";
            default -> zone;
        };
    }

    public boolean categoryEnabled(String raw) {
        String value = raw == null ? "" : raw;
        String s = value.toLowerCase(java.util.Locale.ROOT);

        MinecraftClient client = MinecraftClient.getInstance();
        String ownName = "";
        if (client != null) {
            if (client.player != null) ownName = client.player.getName().getString();
            else if (client.getSession() != null) ownName = client.getSession().getUsername();
        }
        String own = ownName.toLowerCase(java.util.Locale.ROOT);

        if (!own.isBlank() && (s.startsWith("<" + own + ">") ||
                s.startsWith(own + ": ") || s.startsWith(own + " »"))) return ownMessages;

        if (s.contains("advancement") || s.contains("достиж") || s.contains("получил достижение")) return advancementMessages;
        if (s.contains(" was slain") || s.contains("убит") || s.contains("погиб") || s.contains("died")) return deathMessages;
        if (s.startsWith("[msg]") || s.startsWith("[tell]") || s.startsWith("[whisper]") ||
                s.startsWith("от ") || s.startsWith("кому ")) return privateMessages;
        if (s.startsWith("/") || s.contains("executed command")) return commandMessages;
        if (s.startsWith("[server]") || s.startsWith("[сервер]")) return serverMessages;
        if (s.startsWith("[plugin]") || s.startsWith("[плагин]")) return pluginMessages;
        if (s.contains("system") || s.contains("система")) return systemMessages;
        if (s.startsWith("<") || s.contains(": ")) return playerMessages;
        return otherMessages;
    }

    public int renderFingerprint() {
        return Objects.hash(enabled, format, zone, position, separator, timeColor, separatorColor, bold,
                ownMessages, playerMessages, privateMessages, systemMessages, deathMessages,
                advancementMessages, serverMessages, commandMessages, pluginMessages, otherMessages);
    }
}
