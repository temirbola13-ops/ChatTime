package ru.temirbola.chattime;

import net.minecraft.text.Text;
import java.time.Instant;

public record ChatTimeMessageData(Text originalText, Instant receivedAt) {
}
