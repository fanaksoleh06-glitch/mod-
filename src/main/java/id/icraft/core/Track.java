package id.icraft.core;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Satu kali pemutaran. File dibaca sedikit demi sedikit (streaming),
 * jadi lagu panjang pun tidak memakan banyak memori.
 */
public final class Track {
    private final Path file;
    private final Sink.Factory output;
    private final Thread thread;

    private volatile boolean cancelled, paused, finished;
    private volatile float volume;
    private volatile String error;
    private volatile Sink sink;
    private volatile long lastPosition;

    public Track(Path file, float volume, Sink.Factory output) {
        this.file = file;
        this.volume = volume;
        this.output = output;
        thread = new Thread(this::run, "iCraft-musik");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() { cancelled = true; }
    public void setPaused(boolean p) { paused = p; }
    public boolean paused() { return paused; }
    public void setVolume(float v) { volume = v; }
    public boolean finished() { return finished; }
    public String error() { return error; }

    public long positionMs() {
        Sink s = sink;
        return s == null ? lastPosition : s.positionMs();
    }

    void join(long ms) throws InterruptedException { thread.join(ms); }

    private void run() {
        try {
            String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
            if (name.endsWith(".mp3")) playMp3();
            else playWav();
            while (!cancelled && sink != null && (paused || !sink.drained())) {
                waitIfPaused();
                Thread.sleep(10);
            }
        } catch (Throwable t) {
            error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
        } finally {
            Sink s = sink;
            if (s != null) {
                lastPosition = s.positionMs();
                sink = null;
                s.close();
            }
            finished = true;
        }
    }

    private void playMp3() throws Exception {
        try (var in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream stream = new Bitstream(in);
            Decoder decoder = new Decoder();
            byte[] bytes = new byte[0];
            Header header;
            while (!cancelled && (header = stream.readFrame()) != null) {
                SampleBuffer pcm = (SampleBuffer) decoder.decodeFrame(header, stream);
                int count = pcm.getBufferLength();
                if (bytes.length < count * 2) bytes = new byte[count * 2];
                short[] samples = pcm.getBuffer();
                for (int i = 0; i < count; i++) {
                    bytes[i * 2] = (byte) samples[i];
                    bytes[i * 2 + 1] = (byte) (samples[i] >> 8);
                }
                if (sink == null) sink = output.open(pcm.getSampleFrequency(), pcm.getChannelCount());
                feed(bytes, count * 2);
                stream.closeFrame();
            }
        }
        if (!cancelled && sink == null) throw new IllegalStateException("MP3 tidak terbaca");
    }

    private void playWav() throws Exception {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat in = source.getFormat();
            int channels = in.getChannels();
            AudioFormat target = new AudioFormat(in.getSampleRate(), 16, channels, true, false);
            try (AudioInputStream pcm = AudioSystem.getAudioInputStream(target, source)) {
                sink = output.open((int) target.getSampleRate(), channels);
                byte[] buffer = new byte[2048 * target.getFrameSize()];
                int n;
                while (!cancelled && (n = pcm.readNBytes(buffer, 0, buffer.length)) > 0) feed(buffer, n);
            }
        }
    }

    private void feed(byte[] data, int len) throws InterruptedException {
        float v = volume;
        for (int i = 0; i + 1 < len; i += 2) {
            int s = (short) ((data[i] & 0xFF) | (data[i + 1] << 8));
            s = Math.round(s * v);
            data[i] = (byte) s;
            data[i + 1] = (byte) (s >> 8);
        }
        int done = 0;
        while (!cancelled && done < len) {
            waitIfPaused();
            int n = sink.write(data, done, len - done);
            done += n;
            if (n == 0) Thread.sleep(5);
        }
    }

    private void waitIfPaused() throws InterruptedException {
        if (!paused) return;
        sink.pause();
        while (paused && !cancelled) Thread.sleep(20);
        if (!cancelled) sink.resume();
    }
}
