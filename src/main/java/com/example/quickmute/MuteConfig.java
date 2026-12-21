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

    public String localChatFormat = "§a[QuickMute] §fВы наказали §e{player} §fна §c{durationLabel} §fпо пункту §e{number} §7({reason})";
    public List<MuteRule> rules = new ArrayList<>();

    public static class MuteRule {
        public String number;
        public String reason;
        public String duration;
        public String durationLabel;
        public String command;

        public MuteRule(String number, String reason, String duration, String durationLabel, String command) {
            this.number = number;
            this.reason = reason;
            this.duration = duration;
            this.durationLabel = durationLabel;
            this.command = command;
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
        cfg.rules.add(new MuteRule("2.1", "Флуд / спам / CAPS", "1h", "1 час (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.2", "Нецензурная лексика / завуал. мат", "2h", "2 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.3", "Оскорбление игрока / угрозы", "2h", "2 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.4", "Оскорбление / упоминание родных", "5h", "5 часов (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.5", "Разжигание межнациональной розни", "4h", "4 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.6", "Организация флуда", "30m", "30 минут (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.7", "Оскорбление администрации", "12h", "12 часов (бан)", "ban {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.8", "Упоминание сторонних проектов", "3h", "3 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.9", "Попрошайничество", "1h", "1 час (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.10", "Реклама сторонних ресурсов", "perm", "навсегда (бан)", "ban {player} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.11", "Распространение личных данных (доксинг)", "3d", "3 дня (бан)", "ban {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.12", "Провокация / призывы к нарушению", "2h", "2 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.13", "Выдача себя за администрацию", "4h", "4 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.14", "Продажа за реальные деньги", "4h", "4 часа (мут)", "mute {player} {duration} {number} {reason}"));
        cfg.rules.add(new MuteRule("2.15", "Обход наказания (твинк)", "3h", "3 часа (мут)", "mute {player} {duration} {number} {reason}"));
        return cfg;
    }
}
