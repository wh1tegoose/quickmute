java
package com.example.quickmute;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MuteConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("quickmute.json");

    public String serverMuteCommand = "tempmute {player} {duration} {reason}";
    public String localChatFormat = "§a[QuickMute] §fВы замутили §e{player} §fна §c{durationLabel} §fпо причине: §6{reason}";
    public List<MuteRule> rules = new ArrayList<>();

    public static class MuteRule {
        public String number;
        public String reason;
        public String duration;
        public String durationLabel;

        public MuteRule(String number, String reason, String duration, String durationLabel) {
            this.number = number;
            this.reason = reason;
            this.duration = duration;
            this.durationLabel = durationLabel;
        }
    }

    public static MuteConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                return GSON.fromJson(Files.readString(CONFIG_PATH), MuteConfig.class);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        MuteConfig def = createDefault();
        def.save();
        return def;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static MuteConfig createDefault() {
        MuteConfig cfg = new MuteConfig();
        cfg.rules.add(new MuteRule("1", "Флуд / Спам", "30m", "30 минут"));
        cfg.rules.add(new MuteRule("2", "Капс в чате", "15m", "15 минут"));
        cfg.rules.add(new MuteRule("3", "Попрошайничество", "1h", "1 час"));
        cfg.rules.add(new MuteRule("4", "Реклама сторонних ресурсов", "1d", "1 день"));
        cfg.rules.add(new MuteRule("5", "Оскорбление игроков", "2h", "2 часа"));
        return cfg;
    }
}
