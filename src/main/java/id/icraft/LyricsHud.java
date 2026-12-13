package id.icraft;

import id.icraft.core.Lyrics;
import id.icraft.core.Player;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kotak kecil di kiri atas: judul, waktu, dan tiga baris lirik. */
final class LyricsHud {
    private static final int WIDTH = 190;

    static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Player player = ICraftClient.player;
        if (!ICraftClient.showHud || !player.active()) return;
        Font font = Minecraft.getInstance().font;
        Lyrics lyrics = player.lyrics();
        long ms = player.positionMs();
        boolean hasLyrics = !lyrics.lines().isEmpty();

        graphics.fill(4, 4, 4 + WIDTH, hasLyrics ? 58 : 22, 0x90000000);
        String time = String.format("%d:%02d", ms / 60_000, ms / 1000 % 60);
        int timeWidth = font.width(time);
        line(graphics, font, Player.title(player.current()), 8, WIDTH - 14 - timeWidth, 0xFF55FFFF);
        graphics.text(font, time, WIDTH - timeWidth, 8, 0xFFAAAAAA, true);
        if (hasLyrics) {
            int i = lyrics.indexAt(ms);
            line(graphics, font, lyrics.textAt(i - 1), 22, WIDTH - 8, 0xFF888888);
            line(graphics, font, lyrics.textAt(i), 34, WIDTH - 8, 0xFFFFFF55);
            line(graphics, font, lyrics.textAt(i + 1), 46, WIDTH - 8, 0xFF888888);
        }
    }

    private static void line(GuiGraphicsExtractor graphics, Font font, String text, int y, int max, int color) {
        graphics.text(font, font.plainSubstrByWidth(text, max), 8, y, color, true);
    }
}
