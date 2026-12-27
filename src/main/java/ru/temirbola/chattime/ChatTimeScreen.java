package ru.temirbola.chattime;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.text.Text;
import java.util.List;

public class ChatTimeScreen extends Screen {
    private final Screen parent;
    private int page = 0;
    public ChatTimeScreen(Screen parent) { super(Text.literal("ChatTime — настройки")); this.parent = parent; }

    @Override protected void init() { rebuild(); }
    private void rebuild() {
        clearChildren();
        int cx = width / 2, y = 42, w = 250;
        addDrawableChild(ButtonWidget.builder(Text.literal("Время: " + (ChatTimeClient.CONFIG.enabled ? "ВКЛ" : "ВЫКЛ")), b -> { ChatTimeClient.CONFIG.enabled = !ChatTimeClient.CONFIG.enabled; rebuild(); }).dimensions(cx-w/2,y,w,20).build()); y += 25;
        if (page == 0) {
            addDrawableChild(CyclingButtonWidget.<String>builder(v -> Text.literal("Формат: " + v)).values(List.of("HH", "HH:mm", "HH:mm:ss", "hh:mm a")).initially(ChatTimeClient.CONFIG.format).build(cx-w/2,y,w,20,(b,v)->{ChatTimeClient.CONFIG.format=v;})); y += 25;
            addDrawableChild(CyclingButtonWidget.<String>builder(v -> Text.literal("Часовой пояс: " + zoneLabel(v))).values(List.of("SYSTEM", "UTC", "Europe/Moscow", "Europe/London", "Europe/Amsterdam", "Asia/Tokyo", "America/New_York", "OFFSET:+03:00", "OFFSET:+05:00")).initially(ChatTimeClient.CONFIG.zone).build(cx-w/2,y,w,20,(b,v)->{ChatTimeClient.CONFIG.zone=v;})); y += 25;
            addDrawableChild(CyclingButtonWidget.<String>builder(v -> Text.literal("Позиция: " + posLabel(v))).values(List.of("BEFORE_MESSAGE", "AFTER_NAME", "END")).initially(ChatTimeClient.CONFIG.position).build(cx-w/2,y,w,20,(b,v)->{ChatTimeClient.CONFIG.position=v;})); y += 25;
            addDrawableChild(CyclingButtonWidget.<String>builder(v -> Text.literal("Разделитель: " + v)).values(List.of("│", "|", "•", "◈", "»", "—")).initially(ChatTimeClient.CONFIG.separator).build(cx-w/2,y,w,20,(b,v)->{ChatTimeClient.CONFIG.separator=v;})); y += 25;
            addDrawableChild(CyclingButtonWidget.<String>builder(v -> Text.literal("Цвет времени: " + colorLabel(v))).values(List.of("§7", "§f", "§e", "§a", "§b", "§d", "§c", "§6")).initially(ChatTimeClient.CONFIG.timeColor).build(cx-w/2,y,w,20,(b,v)->{ChatTimeClient.CONFIG.timeColor=v;})); y += 25;
            addDrawableChild(ButtonWidget.builder(Text.literal("Жирное время: " + (ChatTimeClient.CONFIG.bold ? "Да" : "Нет")), b -> {ChatTimeClient.CONFIG.bold=!ChatTimeClient.CONFIG.bold; rebuild();}).dimensions(cx-w/2,y,w,20).build()); y += 25;
        } else {
            String[] labels = {"Сообщения игроков", "Свои сообщения", "Личные сообщения", "Системные", "Смерти", "Достижения", "Уведомления сервера", "Сообщения плагинов", "Команды", "Прочее"};
            for (int i=0;i<labels.length;i++) { final int n=i; boolean val=getCategory(i); addDrawableChild(ButtonWidget.builder(Text.literal(labels[i]+": "+(val?"ВКЛ":"ВЫКЛ")), b->{setCategory(n,!getCategory(n)); rebuild();}).dimensions(cx-w/2,y,w,19).build()); y+=21; }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal(page==0?"Категории →":"← Основные"),b->{page=1-page;rebuild();}).dimensions(cx-w/2, height-76, w,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить настройки"),b->{ChatTimeClient.CONFIG=new ChatTimeConfig();rebuild();}).dimensions(cx-w/2,height-51,w,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить и закрыть"),b->{ChatTimeClient.CONFIG.save();client.setScreen(parent);}).dimensions(cx-w/2,height-26,w,20).build());
    }
    private boolean getCategory(int i) { var c=ChatTimeClient.CONFIG; return switch(i){case 0->c.playerMessages;case 1->c.ownMessages;case 2->c.privateMessages;case 3->c.systemMessages;case 4->c.deathMessages;case 5->c.advancementMessages;case 6->c.serverMessages;case 7->c.pluginMessages;case 8->c.commandMessages;default->c.otherMessages;}; }
    private void setCategory(int i, boolean v) { var c=ChatTimeClient.CONFIG; switch(i){case 0->c.playerMessages=v;case 1->c.ownMessages=v;case 2->c.privateMessages=v;case 3->c.systemMessages=v;case 4->c.deathMessages=v;case 5->c.advancementMessages=v;case 6->c.serverMessages=v;case 7->c.pluginMessages=v;case 8->c.commandMessages=v;default->c.otherMessages=v;} }
    private String zoneLabel(String s){return s.equals("SYSTEM")?"Авто / системный":s;}
    private String posLabel(String s){return switch(s){case "AFTER_NAME"->"После ника";case "END"->"В конце";default->"Перед сообщением";};}
    private String colorLabel(String s){return s.replace("§", "Цвет ");}
    @Override public void render(DrawContext context,int mouseX,int mouseY,float delta){renderBackground(context,mouseX,mouseY,delta);context.drawCenteredTextWithShadow(textRenderer,title,width/2,18,0xFFFFFF);super.render(context,mouseX,mouseY,delta);}
    @Override public void close(){if(client!=null)client.setScreen(parent);}
}
