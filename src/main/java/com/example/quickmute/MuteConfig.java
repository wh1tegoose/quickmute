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
    public String accentTheme = "purple"; // "purple", "cyan", "green"
    public List<MuteRule> rules = new ArrayList<>();
    public List<MacroBind> binds = new ArrayList<>();

    public static class MuteRule {
        public String type;          // "mute" или "ban"
        public String number;        // "2.1", "3.1" и т.д.
        public String reason;        // Причина
        public String duration;      // Значение по умолчанию
        public String durationLabel; // Отображение в меню
        public String command;       // Шаблон команды сервера
        public boolean customTime;   // true = открыть окно ручного ввода срока

        public MuteRule(String type, String number, String reason, String duration, String durationLabel, String command, boolean customTime) {
            this.type = type;
            this.number = number;
            this.reason = reason;
            this.duration = duration;
            this.durationLabel = durationLabel;
            this.command = command;
            this.customTime = customTime;
        }
    }

    public static class MacroBind {
        public String title;   // Название кнопки
        public String command; // Команда, например: unmute {player}

        public MacroBind(String title, String command) {
            this.title = title;
            this.command = command;
        }
    }

    public static MuteConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                MuteConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), MuteConfig.class);
                if (loaded != null) {
                    if (loaded.rules == null) loaded.rules = new ArrayList<>();
                    if (loaded.binds == null || loaded.binds.isEmpty()) loaded.binds = defaultBinds();
                    if (loaded.accentTheme == null || loaded.accentTheme.isEmpty()) loaded.accentTheme = "purple";
                    if (loaded.localChatFormat == null) {
                        loaded.localChatFormat = "§a[QuickMute] §fВы наказали §e{player} §fна §c{durationLabel} §fпо пункту §e{number} §7({reason})";
                    }
                    return loaded;
                }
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

    public void resetToDefault() {
        MuteConfig def = createDefault();
        this.localChatFormat = def.localChatFormat;
        this.accentTheme = def.accentTheme;
        this.rules = def.rules;
        this.binds = def.binds;
        save();
    }

    private static List<MacroBind> defaultBinds() {
        List<MacroBind> list = new ArrayList<>();
        list.add(new MacroBind("Размут", "unmute {player}"));
        list.add(new MacroBind("Разбан", "unban {player}"));
        list.add(new MacroBind("Вызов на проверку", "helpop Проверка игрока {player}"));
        list.add(new MacroBind("Предупреждение", "msg {player} Соблюдайте правила чата."));
        return list;
    }

    private static MuteConfig createDefault() {
        MuteConfig cfg = new MuteConfig();
        cfg.binds = defaultBinds();

        // --- ПРАВИЛА ДЛЯ МУТА (/m ник) ---
        cfg.rules.add(new MuteRule("mute", "2.1", "Флуд / спам / CAPS", "1h", "1 час", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.2", "Нецензурная лексика / завуал. мат", "2h", "2 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.3", "Оскорбление игрока / угрозы", "2h", "2 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.4", "Оскорбление / упоминание родных", "5h", "5 часов", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.5", "Разжигание межнациональной розни", "4h", "4 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.6", "Организация флуда", "30m", "30 минут", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.8", "Упоминание сторонних проектов", "3h", "3 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.9", "Попрошайничество", "1h", "1 час", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.12", "Провокация / призывы к нарушению", "2h", "2 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.13", "Выдача себя за администрацию", "4h", "4 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.14", "Продажа за реальные деньги", "4h", "4 часа", "mute {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("mute", "2.15", "Обход наказания (твинк)", "3h", "3 часа", "mute {player} {duration} {number} {reason}", false));

        // --- ПРАВИЛА ДЛЯ БАНА (/ban ник) ---
        cfg.rules.add(new MuteRule("ban", "2.7", "Оскорбление администрации", "12h", "12 часов", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "2.10", "Реклама сторонних ресурсов", "perm", "свой срок / навсегда", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "2.11", "Распространение личных данных (доксинг)", "3d", "3 дня", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.1", "Использование багов и недоработок сервера", "7d", "1-30 дней (свой срок)", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.2", "Взаимодействие с читером (тим)", "14d", "14 дней", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.3", "Намеренное причинение вреда проекту", "30d", "свой срок", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.4", "Использование читов / запрещённого ПО", "30d", "30 дней", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.4.1", "Признание в использовании запрещённого ПО", "14d", "14 дней", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.5", "Передача или продажа аккаунта", "perm", "свой срок / бан IP", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.6", "Постройка свастики и нацистской символики", "3d", "3 дня", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.7", "Никнейм, нарушающий правила", "perm", "свой срок / навсегда", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.8", "Попытка взлома аккаунтов", "perm", "свой срок / навсегда", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.9", "Реклама сторонних проектов или читов", "perm", "свой срок / навсегда", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.10", "Продажа/покупка за реальные деньги", "perm", "свой срок / навсегда", "ban {player} {duration} {number} {reason}", true));
        cfg.rules.add(new MuteRule("ban", "3.11", "Выдача наказания без доказательств", "15m", "15 минут", "ban {player} {duration} {number} {reason}", false));
        cfg.rules.add(new MuteRule("ban", "3.12", "Постройка лаг-механизмов", "15d", "15 дней", "ban {player} {duration} {number} {reason}", false));

        return cfg;
    }
}
