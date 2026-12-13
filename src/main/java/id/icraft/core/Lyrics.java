package id.icraft.core;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lirik berformat .lrc: [menit:detik.ratusan] teks */
public record Lyrics(List<Line> lines) {
    public record Line(long ms, String text) {}

    public static final Lyrics EMPTY = new Lyrics(List.of());

    private static final Pattern TIME = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d{1,9})\\s*]");

    public static Lyrics load(Path file) {
        if (!Files.isRegularFile(file)) return EMPTY;
        try {
            try {
                return parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (CharacterCodingException e) {
                return parse(Files.readString(file, StandardCharsets.ISO_8859_1));
            }
        } catch (IOException e) {
            return EMPTY;
        }
    }

    public static Lyrics parse(String source) {
        List<Line> out = new ArrayList<>();
        long offset = 0;
        for (String raw : source.replace("﻿", "").split("\\R")) {
            String row = raw.strip();
            Matcher off = OFFSET.matcher(row);
            if (off.matches()) {
                offset = Long.parseLong(off.group(1));
                continue;
            }
            Matcher m = TIME.matcher(row);
            List<Long> times = new ArrayList<>();
            int end = 0;
            // Satu baris boleh punya beberapa cap waktu di depannya
            while (m.find(end) && m.start() == end) {
                String frac = m.group(3) == null ? "" : m.group(3);
                long ms = Long.parseLong((frac + "000").substring(0, 3));
                times.add(Long.parseLong(m.group(1)) * 60_000 + Long.parseLong(m.group(2)) * 1000 + ms);
                end = m.end();
            }
            String text = row.substring(end).replaceAll("<\\d{1,3}:\\d{1,2}(?:\\.\\d{1,3})?>", "").strip();
            for (long t : times) out.add(new Line(t, text));
        }
        long shift = offset; // offset positif = lirik muncul lebih cepat
        List<Line> shifted = new ArrayList<>(out.size());
        for (Line l : out) shifted.add(new Line(Math.max(0, l.ms() - shift), l.text()));
        shifted.sort(Comparator.comparingLong(Line::ms));
        return new Lyrics(List.copyOf(shifted));
    }

    /** Indeks baris yang sedang dinyanyikan, atau -1 kalau belum mulai. */
    public int indexAt(long ms) {
        int lo = 0, hi = lines.size() - 1, found = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines.get(mid).ms() <= ms) {
                found = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return found;
    }

    public String textAt(int i) {
        return i >= 0 && i < lines.size() ? lines.get(i).text() : "";
    }
}
