package id.icraft.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Daftar lagu dan kontrol putar. */
public final class Player {
    private final Path folder;
    private final Sink.Factory output;

    private List<Path> songs = List.of();
    private Track track;
    private Path current;
    private Lyrics lyrics = Lyrics.EMPTY;
    private float volume = 0.7f;
    private int failures;
    private String message = "";

    public Player(Path folder, Sink.Factory output) {
        this.folder = folder;
        this.output = output;
    }

    public void refresh() {
        try {
            Files.createDirectories(folder);
            try (Stream<Path> files = Files.list(folder)) {
                songs = files.filter(Files::isRegularFile).filter(Player::isSong)
                        .sorted((a, b) -> title(a).compareToIgnoreCase(title(b)))
                        .toList();
            }
        } catch (IOException e) {
            songs = List.of();
            message = "Folder lagu tidak bisa dibaca";
        }
    }

    private static boolean isSong(Path p) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return !n.startsWith("._") && (n.endsWith(".mp3") || n.endsWith(".wav"));
    }

    public static String title(Path p) {
        String n = p.getFileName().toString();
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    public void play(Path song) {
        failures = 0;
        start(song);
    }

    private void start(Path song) {
        stopTrack();
        current = song;
        message = "";
        lyrics = Lyrics.load(song.resolveSibling(title(song) + ".lrc"));
        track = new Track(song, volume, output);
    }

    public void toggle() {
        if (track != null) track.setPaused(!track.paused());
        else if (current != null) play(current);
        else if (!songs.isEmpty()) play(songs.get(0));
    }

    public void next() { step(1, true); }
    public void previous() { step(-1, true); }

    private void step(int direction, boolean byUser) {
        if (songs.isEmpty()) return;
        int i = songs.indexOf(current);
        int n = i < 0 ? 0 : Math.floorMod(i + direction, songs.size());
        if (byUser) failures = 0;
        start(songs.get(n));
    }

    public void stop() {
        stopTrack();
        current = null;
        lyrics = Lyrics.EMPTY;
    }

    private void stopTrack() {
        if (track != null) track.stop();
        track = null;
    }

    /** Dipanggil tiap tick: lanjut ke lagu berikutnya kalau lagu selesai. */
    public void tick() {
        if (track == null || !track.finished()) return;
        if (track.error() == null) {
            failures = 0;
            step(1, false);
        } else {
            message = "Gagal memutar: " + title(current);
            String kept = message;
            // Jangan berputar terus kalau semua file rusak
            if (++failures < songs.size()) {
                step(1, false);
                message = kept;
            } else {
                track = null;
            }
        }
    }

    public void changeVolume(float delta) {
        setVolume(volume + delta);
    }

    public void setVolume(float v) {
        volume = Math.round(Math.max(0, Math.min(1, v)) * 10) / 10f;
        if (track != null) track.setVolume(volume);
    }

    public float volume() { return volume; }
    public List<Path> songs() { return songs; }
    public Path current() { return current; }
    public Path folder() { return folder; }
    public Lyrics lyrics() { return lyrics; }
    public String message() { return message; }
    public boolean active() { return track != null; }
    public boolean playing() { return track != null && !track.paused(); }
    public long positionMs() { return track == null ? 0 : track.positionMs(); }
}
