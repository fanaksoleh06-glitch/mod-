package id.icraft;

import id.icraft.core.Player;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

final class MusicScreen extends net.minecraft.client.gui.screens.Screen {
    private int page;
    private Path shownSong;

    MusicScreen() {
        super(Component.literal("iCraft"));
    }

    @Override
    protected void init() {
        Player player = ICraftClient.player;
        List<Path> songs = player.songs();
        shownSong = player.current();
        int perPage = Math.max(1, (height - 110) / 22);
        int pages = Math.max(1, (songs.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int x = width / 2 - 150;
        for (int i = page * perPage, y = 34; i < Math.min(songs.size(), (page + 1) * perPage); i++, y += 22) {
            Path song = songs.get(i);
            String label = (song.equals(shownSong) ? "> " : "") + Player.title(song);
            button(font.plainSubstrByWidth(label, 290), x, y, 300, () -> player.play(song));
        }

        int y = height - 52;
        button("<<", x, y, 58, player::previous);
        button(player.playing() ? "Jeda" : "Putar", x + 60, y, 58, player::toggle);
        button(">>", x + 120, y, 58, player::next);
        button("Stop", x + 180, y, 58, player::stop);
        button("Hal " + (page + 1) + "/" + pages, x + 240, y, 60, () -> page = (page + 1) % pages);

        y += 22;
        button("Suara -", x, y, 58, () -> player.changeVolume(-0.1f));
        button("Suara +", x + 60, y, 58, () -> player.changeVolume(0.1f));
        button(ICraftClient.showHud ? "Lirik: ON" : "Lirik: OFF", x + 120, y, 78,
                () -> ICraftClient.showHud = !ICraftClient.showHud);
        button("Muat ulang", x + 200, y, 100, player::refresh);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void tick() {
        // Lagu pindah sendiri: perbarui tanda di daftar
        if (ICraftClient.player.current() != shownSong) rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        Player player = ICraftClient.player;
        String header = "iCraft  |  Suara " + Math.round(player.volume() * 100) + "%";
        graphics.centeredText(font, header, width / 2, 8, 0xFFFFFFFF);
        if (!player.message().isEmpty()) {
            graphics.centeredText(font, player.message(), width / 2, 20, 0xFFFF5555);
        }
        if (player.songs().isEmpty()) {
            graphics.centeredText(font, "Belum ada lagu. Taruh file .mp3 atau .wav di folder:",
                    width / 2, height / 2 - 20, 0xFFFFFFFF);
            graphics.centeredText(font, font.plainSubstrByWidth(player.folder().toString(), width - 20),
                    width / 2, height / 2 - 6, 0xFFFFFF55);
        }
    }

    @Override
    public void removed() {
        ICraftClient.saveSettings();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
