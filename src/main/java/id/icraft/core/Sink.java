package id.icraft.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Keluaran suara. Semua method dipanggil dari thread pemutar, kecuali positionMs. */
public interface Sink {
    /** Tulis sebanyak yang muat tanpa menunggu, kembalikan jumlah byte yang tertulis. */
    int write(byte[] data, int off, int len);
    long positionMs();
    void pause();
    void resume();
    boolean drained();
    void close();

    interface Factory {
        Sink open(int sampleRate, int channels) throws LineUnavailableException;
    }

    static Sink speakers(int sampleRate, int channels) throws LineUnavailableException {
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
        SourceDataLine line = AudioSystem.getSourceDataLine(format);
        int frame = format.getFrameSize();
        line.open(format, sampleRate / 5 * frame); // penyangga 0,2 detik
        line.start();
        return new Sink() {
            public int write(byte[] d, int off, int len) {
                int n = Math.min(len, line.available());
                n -= n % frame;
                return n > 0 ? line.write(d, off, n) : 0;
            }
            public long positionMs() { return line.getMicrosecondPosition() / 1000; }
            public void pause() { line.stop(); }
            public void resume() { line.start(); }
            public boolean drained() { return line.available() >= line.getBufferSize(); }
            public void close() { line.close(); }
        };
    }
}
