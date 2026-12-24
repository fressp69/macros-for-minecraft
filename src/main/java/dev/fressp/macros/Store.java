package dev.fressp.macros;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static dev.fressp.macros.Model.*;

public final class Store {
    public static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public final Path dir;
    public Config config;
    public String error = "";
    private boolean writable = true;
    public Store(Path dir) {
        this.dir = dir;
        Path file = dir.resolve("macros.json");
        boolean migratedKeys = false;
        try {
            if (Files.exists(file)) {
                JsonObject data = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                config = JSON.fromJson(data, Config.class);
                // Upgrade the previous default once while preserving deliberately customized keys.
                if (!data.has("keyDefaultsVersion")) {
                    if (config.editorKey == 344) config.editorKey = 269;
                    config.keyDefaultsVersion = 1;
                    migratedKeys = true;
                }
            } else config = new Config();
            validate(config);
        } catch (Exception e) {
            config = new Config(); writable = false;
            error = "Config could not be loaded; original preserved: " + e.getMessage();
        }
        if (config.profiles.isEmpty()) config.profiles.add(new Profile());
        if (config.profiles.stream().noneMatch(p -> p.id.equals(config.activeProfile))) config.activeProfile = config.profiles.getFirst().id;
        if (config.macros.isEmpty()) config.macros.add(new Macro());
        if (migratedKeys && writable) save();
    }
    public static void validate(Config c) {
        if (c == null || c.schema != 1 || c.macros == null || c.profiles == null || c.switches == null) throw new IllegalArgumentException("Invalid schema");
        Set<String> ids = new HashSet<>();
        for (Macro m : c.macros) {
            validateMacro(m);
            if (!ids.add(m.id)) throw new IllegalArgumentException("Duplicate macro ID");
        }
        ids.clear();
        for (Profile p : c.profiles) {
            if (p == null || p.id == null || p.name == null || p.binds == null || !ids.add(p.id)) throw new IllegalArgumentException("Invalid profile");
            for (Bind b : p.binds) if (b == null || b.id == null || b.mode == null || b.macroId == null || b.code < -1 || b.code > (b.mouse ? 7 : 348)) throw new IllegalArgumentException("Invalid bind");
        }
        for (Switch s : c.switches) if (s == null || s.first == null || s.second == null || s.code < -1 || s.code > (s.mouse ? 7 : 348)) throw new IllegalArgumentException("Invalid profile switch");
    }
    public static void validateMacro(Macro m) {
        if (m == null || m.id == null || m.name == null || m.folder == null || m.steps == null || m.steps.size() > 100000 || m.defaultDelay < 0 || m.defaultDelay > 86400000) throw new IllegalArgumentException("Invalid macro");
        int depth = 0;
        for (Step s : m.steps) {
            if (s == null || s.type == null || s.ms < 0 || s.ms > 86400000 || s.count < 1 || s.count > 10000) throw new IllegalArgumentException("Invalid step");
            if ((s.type == Type.KEY && (s.code < 32 || s.code > 348)) || (s.type == Type.MOUSE && (s.code < 0 || s.code > 7))) throw new IllegalArgumentException("Invalid input");
            if (s.type == Type.LOOP_START && ++depth > 16) throw new IllegalArgumentException("Loop nesting exceeds 16");
            if (s.type == Type.LOOP_END && --depth < 0) throw new IllegalArgumentException("Unmatched loop end");
        }
        if (depth != 0) throw new IllegalArgumentException("Unmatched loop start");
    }
    public void save() {
        if (!writable) return;
        try {
            validate(config); Files.createDirectories(dir);
            Path temp = dir.resolve("macros.json.tmp");
            Files.writeString(temp, JSON.toJson(config));
            try { Files.move(temp, dir.resolve("macros.json"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, dir.resolve("macros.json"), StandardCopyOption.REPLACE_EXISTING); }
            error = "";
        } catch (Exception e) { error = "Save failed: " + e.getMessage(); }
    }
    public Profile active() { return config.profiles.stream().filter(p -> p.id.equals(config.activeProfile)).findFirst().orElse(config.profiles.getFirst()); }
    public Macro macro(String id) { return config.macros.stream().filter(m -> m.id.equals(id)).findFirst().orElse(null); }
    public static Macro copy(Macro m) { return JSON.fromJson(JSON.toJson(m), Macro.class); }
}
