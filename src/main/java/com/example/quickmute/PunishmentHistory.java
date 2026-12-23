package com.example.quickmute;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PunishmentHistory {
    private static final int MAX_ENTRIES = 50;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final List<Entry> ENTRIES = new ArrayList<>();

    public static class Entry {
        public final String time;
        public final String type; // "mute" или "ban"
        public final String player;
        public final String number;
        public final String durationLabel;
        public final String reason;

        public Entry(String time, String type, String player, String number, String durationLabel, String reason) {
            this.time = time;
            this.type = type;
            this.player = player;
            this.number = number;
            this.durationLabel = durationLabel;
            this.reason = reason;
        }
    }

    public static synchronized void add(String type, String player, String number, String durationLabel, String reason) {
        String now = LocalTime.now().format(TIME_FMT);
        ENTRIES.add(0, new Entry(now, type, player, number, durationLabel, reason));
        if (ENTRIES.size() > MAX_ENTRIES) {
            ENTRIES.remove(ENTRIES.size() - 1);
        }
    }

    public static synchronized List<Entry> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES));
    }

    public static synchronized void clear() {
        ENTRIES.clear();
    }
}
