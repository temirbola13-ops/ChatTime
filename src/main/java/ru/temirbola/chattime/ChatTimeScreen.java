package ru.temirbola.chattime;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.List;

public class ChatTimeScreen extends Screen {
    private final Screen parent;
    private int page = 0;

    public ChatTimeScreen(Screen parent) {
        super(Text.literal("ChatTime — настройки"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        int cx = width / 2, y = 42, w = 250;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Время: " + (ChatTimeClient.CONFIG.enabled ? "ВКЛ" : "ВЫКЛ")),
                b -> {
                    ChatTimeClient.CONFIG.enabled = !ChatTimeClient.CONFIG.enabled;
                    rebuild();
                }).dimensions(cx - w / 2, y, w, 20).build());
        y += 25;
        cycleY = y;

        if (page == 0) {
            addCycle("Формат", ChatTimeClient.CONFIG.format,
                    List.of("HH", "HH:mm", "HH:mm:ss", "hh:mm a"),
                    v -> ChatTimeClient.CONFIG.format = v);

            addCycle("Часовой пояс", ChatTimeClient.CONFIG.zone,
                    List.of("SYSTEM", "UTC", "Europe/Moscow", "Europe/London",
                            "Europe/Amsterdam", "Asia/Tokyo", "America/New_York",
                            "OFFSET:+03:00", "OFFSET:+05:00"),
                    v -> ChatTimeClient.CONFIG.zone = v);

            addCycle("Позиция", posLabel(ChatTimeClient.CONFIG.position),
                    List.of("Перед сообщением", "После ника", "В конце"),
                    v -> ChatTimeClient.CONFIG.position = switch (v) {
                        case "После ника" -> "AFTER_NAME";
                        case "В конце" -> "END";
                        default -> "BEFORE_MESSAGE";
                    });

            addCycle("Разделитель", ChatTimeClient.CONFIG.separator,
                    List.of("│", "|", "•", "◈", "»", "—"),
                    v -> ChatTimeClient.CONFIG.separator = v);

            addCycle("Цвет времени", colorLabel(ChatTimeClient.CONFIG.timeColor),
                    List.of("§7", "§f", "§e", "§a", "§b", "§d", "§c", "§6"),
                    v -> ChatTimeClient.CONFIG.timeColor = v);

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("Жирное время: " + (ChatTimeClient.CONFIG.bold ? "Да" : "Нет")),
                    b -> {
                        ChatTimeClient.CONFIG.bold = !ChatTimeClient.CONFIG.bold;
                        rebuild();
                    }).dimensions(cx - w / 2, cycleY, w, 20).build());
        } else {
            String[] labels = {
                    "Сообщения игроков", "Свои сообщения", "Личные сообщения",
                    "Системные", "Смерти", "Достижения", "Уведомления сервера",
                    "Сообщения плагинов", "Команды", "Прочее"
            };
            for (int i = 0; i < labels.length; i++) {
                final int n = i;
                boolean value = getCategory(i);
                addDrawableChild(ButtonWidget.builder(
                        Text.literal(labels[i] + ": " + (value ? "ВКЛ" : "ВЫКЛ")),
                        b -> {
                            setCategory(n, !getCategory(n));
                            rebuild();
                        }).dimensions(cx - w / 2, y, w, 19).build());
                y += 21;
            }
        }

        addDrawableChild(ButtonWidget.builder(
                Text.literal(page == 0 ? "Категории →" : "← Основные"),
                b -> {
                    page = 1 - page;
                    rebuild();
                }).dimensions(cx - w / 2, height - 76, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Сбросить настройки"),
                b -> {
                    ChatTimeClient.CONFIG = new ChatTimeConfig();
                    rebuild();
                }).dimensions(cx - w / 2, height - 51, w, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Сохранить и закрыть"),
                b -> {
                    ChatTimeClient.CONFIG.save();
                    client.setScreen(parent);
                }).dimensions(cx - w / 2, height - 26, w, 20).build());
    }

    private void addCycle(String label, String current, List<String> options,
                          java.util.function.Consumer<String> setter) {
        int cx = width / 2, w = 250;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(label + ": " + current),
                b -> {
                    int i = options.indexOf(current);
                    setter.accept(options.get((i + 1 + options.size()) % options.size()));
                    ChatTimeClient.CONFIG.save();
                    rebuild();
                }).dimensions(cx - w / 2, cycleY, w, 20).build());
        cycleY += 25;
    }

    private int cycleY;

    private boolean getCategory(int i) {
        var c = ChatTimeClient.CONFIG;
        return switch (i) {
            case 0 -> c.playerMessages;
            case 1 -> c.ownMessages;
            case 2 -> c.privateMessages;
            case 3 -> c.systemMessages;
            case 4 -> c.deathMessages;
            case 5 -> c.advancementMessages;
            case 6 -> c.serverMessages;
            case 7 -> c.pluginMessages;
            case 8 -> c.commandMessages;
            default -> c.otherMessages;
        };
    }

    private void setCategory(int i, boolean value) {
        var c = ChatTimeClient.CONFIG;
        switch (i) {
            case 0 -> c.playerMessages = value;
            case 1 -> c.ownMessages = value;
            case 2 -> c.privateMessages = value;
            case 3 -> c.systemMessages = value;
            case 4 -> c.deathMessages = value;
            case 5 -> c.advancementMessages = value;
            case 6 -> c.serverMessages = value;
            case 7 -> c.pluginMessages = value;
            case 8 -> c.commandMessages = value;
            default -> c.otherMessages = value;
        }
    }

    private String zoneLabel(String value) {
        return value.equals("SYSTEM") ? "Авто / системный" : value;
    }

    private String posLabel(String value) {
        return switch (value) {
            case "AFTER_NAME" -> "После ника";
            case "END" -> "В конце";
            default -> "Перед сообщением";
        };
    }

    private String colorLabel(String value) {
        return value.replace("§", "Цвет ");
    }

    /**
     * Draw a static background and settings panel.
     *
     * Do not call Screen.renderBackground here: on current Minecraft versions
     * that path may request the in-game blur renderer, which can throw
     * "Can only blur once per frame" when another screen has already blurred.
     */
    private void renderCustomBackground(DrawContext context) {
        context.fill(0, 0, width, height, 0xF0080D15);

        int panelWidth = Math.min(310, Math.max(0, width - 12));
        int left = (width - panelWidth) / 2;
        int right = left + panelWidth;
        int top = 8;
        int bottom = Math.max(top + 1, height - 8);

        context.fill(left, top, right, bottom, 0xE51A2330);
        context.fill(left, top, right, top + 2, 0xFF4C8DFF);
        context.fill(left, top + 2, left + 1, bottom, 0x664C8DFF);
        context.fill(right - 1, top + 2, right, bottom, 0x443D526D);
        context.fill(left + 1, bottom - 1, right - 1, bottom, 0x663D526D);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderCustomBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 18, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
