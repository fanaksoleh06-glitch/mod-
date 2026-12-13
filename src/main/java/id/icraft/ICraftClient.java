package id.icraft;

import com.mojang.blaze3d.platform.InputConstants;
import id.icraft.core.Player;
import id.icraft.core.Sink;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ICraftClient implements ClientModInitializer {
    static Player player;
    static boolean showHud = true;

    @Override
    public void onInitializeClient() {
        player = new Player(FabricLoader.getInstance().getGameDir().resolve("icraft"), Sink::speakers);
        player.refresh();
        loadSettings();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("icraft", "main"));
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_K, category);
        KeyMapping pause = key("pause", GLFW.GLFW_KEY_BACKSLASH, category);
        KeyMapping next = key("next", GLFW.GLFW_KEY_RIGHT_BRACKET, category);
        KeyMapping previous = key("previous", GLFW.GLFW_KEY_LEFT_BRACKET, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                player.refresh();
                client.gui.setScreen(new MusicScreen());
            }
            while (pause.consumeClick()) player.toggle();
            while (next.consumeClick()) player.next();
            while (previous.consumeClick()) player.previous();
            player.tick();
            // Matikan musik bawaan Minecraft selama lagu kita diputar
            if (player.playing()) client.getMusicManager().stopPlaying();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> player.stop());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("icraft", "lyrics"), LyricsHud::draw);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.icraft." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private static Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("icraft.properties");
    }

    private static void loadSettings() {
        if (!Files.isRegularFile(settingsFile())) return;
        try (Reader in = Files.newBufferedReader(settingsFile())) {
            Properties p = new Properties();
            p.load(in);
            player.setVolume(Float.parseFloat(p.getProperty("volume", "0.7")));
            showHud = Boolean.parseBoolean(p.getProperty("hud", "true"));
        } catch (IOException | IllegalArgumentException ignored) {
            // file rusak: pakai pengaturan bawaan
        }
    }

    static void saveSettings() {
        Properties p = new Properties();
        p.setProperty("volume", Float.toString(player.volume()));
        p.setProperty("hud", Boolean.toString(showHud));
        try (Writer out = Files.newBufferedWriter(settingsFile())) {
            p.store(out, "iCraft");
        } catch (IOException ignored) {
            // tidak fatal
        }
    }
}
