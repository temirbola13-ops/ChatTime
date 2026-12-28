package ru.temirbola.chattime;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class ChatTimeScreen extends Screen {
    private final Screen parent;
    private int page;
    private int panelLeft;
    private int panelWidth;
    private int contentLeft;
    private int contentWidth;

    private static final List<String> FORMATS = List.of("HH", "HH:mm", "HH:mm:ss", "hh:mm a");
    private static final List<String> ZONES = List.of("SYSTEM", "UTC", "Europe/Moscow", "Europe/London",
            "Europe/Amsterdam", "Asia/Tokyo", "America/New_York", "OFFSET:+03:00", "OFFSET:+05:00");
    private static final List<String> POSITIONS = List.of("BEFORE_MESSAGE", "AFTER_NAME", "END");
    private static final List<String> SEPARATORS = List.of("│", "|", "•", "◈", "»", "—");
    private static final List<String> COLORS = List.of("§7", "§f", "§e", "§a", "§b", "§d", "§c", "§6");
    private static final String[] CATEGORIES = {
            "Свои сообщения", "Сообщения игроков", "Личные сообщения", "Системные",
            "Смерти", "Достижения", "Сервер", "Плагины", "Команды", "Прочее"
    };

    public ChatTimeScreen(Screen parent) {
        super(Text.literal("ChatTime"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        calculateLayout();
        rebuild();
    }

    private void calculateLayout() {
        panelWidth = Math.min(460, Math.max(180, width - 16));
        panelLeft = (width - panelWidth) / 2;
        contentLeft = panelLeft + 14;
        contentWidth = Math.max(100, panelWidth - 28);
    }

    private void rebuild() {
        clearChildren();
        calculateLayout();

        ChatTimeConfig config = ChatTimeClient.CONFIG;
        if (config == null) {
            config = new ChatTimeConfig();
            ChatTimeClient.CONFIG = config;
        }
        final ChatTimeConfig cfg = config;

        addButton("Метки времени: " + (cfg.enabled ? "ВКЛ" : "ВЫКЛ"),
                contentLeft, 52, contentWidth, 23, b -> {
                    cfg.enabled = !cfg.enabled;
                    cfg.save();
                    rebuild();
                });

        int y = 98;
        if (page == 0) {
            addCycle("Формат", cfg.format, FORMATS, this::formatLabel, v -> cfg.format = v, y); y += 24;
            addCycle("Часовой пояс", cfg.zone, ZONES, this::zoneLabel, v -> cfg.zone = v, y); y += 24;
            addCycle("Положение", cfg.position, POSITIONS, this::positionLabel, v -> cfg.position = v, y); y += 24;
            addCycle("Разделитель", cfg.separator, SEPARATORS, Function.identity(), v -> cfg.separator = v, y); y += 24;
            addCycle("Цвет времени", cfg.timeColor, COLORS, this::colorLabel, v -> cfg.timeColor = v, y); y += 24;
            addCycle("Цвет разделителя", cfg.separatorColor, COLORS, this::colorLabel, v -> cfg.separatorColor = v, y); y += 24;
            addButton("Жирное время: " + (cfg.bold ? "ВКЛ" : "ВЫКЛ"),
                    contentLeft, y, contentWidth, 21, b -> {
                        cfg.bold = !cfg.bold;
                        cfg.save();
                        rebuild();
                    });
        } else {
            int columns = contentWidth >= 240 ? 2 : 1;
            int gap = 6;
            int rowSpacing = columns == 2 ? 24 : 19;
            int buttonHeight = columns == 2 ? 21 : 17;
            int buttonWidth = columns == 2 ? (contentWidth - gap) / 2 : contentWidth;
            int rows = (CATEGORIES.length + columns - 1) / columns;
            for (int i = 0; i < CATEGORIES.length; i++) {
                final int index = i;
                int col = i / rows;
                int row = i % rows;
                int x = contentLeft + col * (buttonWidth + gap);
                int yPos = y + row * rowSpacing;
                addButton(CATEGORIES[i] + ": " + (getCategory(cfg, i) ? "ВКЛ" : "ВЫКЛ"),
                        x, yPos, buttonWidth, buttonHeight, b -> {
                            setCategory(cfg, index, !getCategory(cfg, index));
                            cfg.save();
                            rebuild();
                        });
            }
        }

        int footerY = Math.max(0, height - 58);
        if (contentWidth >= 220) {
            addButton(page == 0 ? "Категории →" : "← Основные",
                    contentLeft, footerY - 26, contentWidth, 21, b -> {
                        page = 1 - page;
                        rebuild();
                    });
            int gap = 6;
            int resetWidth = (contentWidth - gap) * 2 / 5;
            int saveWidth = contentWidth - gap - resetWidth;
            addButton("Сбросить", contentLeft, footerY, resetWidth, 22, b -> resetSettings());
            addButton("Сохранить и закрыть", contentLeft + resetWidth + gap, footerY,
                    saveWidth, 22, b -> saveAndClose());
        } else {
            addButton(page == 0 ? "Категории →" : "← Основные",
                    contentLeft, footerY - 50, contentWidth, 20, b -> {
                        page = 1 - page;
                        rebuild();
                    });
            addButton("Сбросить", contentLeft, footerY - 25, contentWidth, 20, b -> resetSettings());
            addButton("Сохранить и закрыть", contentLeft, footerY, contentWidth, 22, b -> saveAndClose());
        }
    }

    private void addButton(String label, int x, int y, int w, int h, Consumer<ButtonWidget> action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.accept(b))
                .dimensions(x, y, w, h).build());
    }

    private void addCycle(String label, String current, List<String> options,
                          Function<String, String> display, Consumer<String> setter, int y) {
        String shown = display.apply(options.get(indexOf(options, current)));
        addButton(label + ": " + shown, contentLeft, y, contentWidth, 21, b -> {
            int next = (indexOf(options, current) + 1) % options.size();
            setter.accept(options.get(next));
            ChatTimeClient.CONFIG.save();
            rebuild();
        });
    }

    private int indexOf(List<String> values, String value) {
        int index = values.indexOf(value);
        return index < 0 ? 0 : index;
    }

    private void resetSettings() {
        ChatTimeClient.CONFIG = new ChatTimeConfig();
        ChatTimeClient.CONFIG.save();
        rebuild();
    }

    private boolean getCategory(ChatTimeConfig c, int i) {
        return switch (i) {
            case 0 -> c.ownMessages;
            case 1 -> c.playerMessages;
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

    private void setCategory(ChatTimeConfig c, int i, boolean value) {
        switch (i) {
            case 0 -> c.ownMessages = value;
            case 1 -> c.playerMessages = value;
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

    private String formatLabel(String value) {
        return switch (value) {
            case "HH" -> "Часы (24 ч)";
            case "HH:mm" -> "Часы и минуты";
            case "HH:mm:ss" -> "Часы, минуты, секунды";
            case "hh:mm a" -> "12 ч (AM/PM)";
            default -> value;
        };
    }

    private String zoneLabel(String value) {
        ChatTimeConfig temporary = new ChatTimeConfig();
        temporary.zone = value;
        return temporary.zoneLabel();
    }

    private String positionLabel(String value) {
        return switch (value) {
            case "AFTER_NAME" -> "После ника";
            case "END" -> "В конце";
            default -> "Перед сообщением";
        };
    }

    private String colorLabel(String value) {
        return switch (value) {
            case "§f" -> "§fБелый§r";
            case "§e" -> "§eЖёлтый§r";
            case "§a" -> "§aЗелёный§r";
            case "§b" -> "§bГолубой§r";
            case "§d" -> "§dРозовый§r";
            case "§c" -> "§cКрасный§r";
            case "§6" -> "§6Золотой§r";
            default -> "§7Серый§r";
        };
    }

    private void saveAndClose() {
        if (ChatTimeClient.CONFIG != null) ChatTimeClient.CONFIG.save();
        if (client != null) client.setScreen(parent);
    }

    private void renderCustomBackground(DrawContext context) {
        context.fill(0, 0, width, height, 0xF0080D15);
        int bottom = Math.max(12, height - 8);
        context.fill(panelLeft, 8, panelLeft + panelWidth, bottom, 0xE51A2330);
        context.fill(panelLeft, 8, panelLeft + panelWidth, 10, 0xFF4C8DFF);
        context.fill(panelLeft + 1, 10, panelLeft + 2, bottom - 1, 0x664C8DFF);
        context.fill(panelLeft + panelWidth - 2, 10, panelLeft + panelWidth - 1, bottom - 1, 0x443D526D);
        context.fill(panelLeft + 2, bottom - 2, panelLeft + panelWidth - 2, bottom - 1, 0x663D526D);
        context.fill(contentLeft, 43, contentLeft + contentWidth, 44, 0x553D526D);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderCustomBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 17, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                page == 0 ? Text.literal("ОСНОВНЫЕ ПАРАМЕТРЫ") : Text.literal("ФИЛЬТРЫ СООБЩЕНИЙ"),
                width / 2, 31, 0xFF9FB5D2);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Метка сохраняется, даже когда отображение выключено"),
                contentLeft, 82, 0xFF9FB5D2);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        saveAndClose();
    }
}
