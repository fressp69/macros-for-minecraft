package dev.fressp.macros;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static dev.fressp.macros.Model.*;
import static org.junit.jupiter.api.Assertions.*;

class StoreKeyDefaultsTest {
    @TempDir Path dir;

    private void writeConfig(int key, boolean legacy) throws Exception {
        Config config = new Config();
        config.editorKey = key;
        Macro macro = new Macro(); macro.name = "Preserved macro"; config.macros.add(macro);
        JsonObject json = Store.JSON.toJsonTree(config).getAsJsonObject();
        if (legacy) json.remove("keyDefaultsVersion");
        Files.writeString(dir.resolve("macros.json"), Store.JSON.toJson(json));
    }

    @Test void newInstallUsesEnd() {
        assertEquals(269, new Store(dir).config.editorKey);
    }

    @Test void upgradesPreviousDefaultAndPersistsWithoutLosingMacros() throws Exception {
        writeConfig(344, true);
        Store store = new Store(dir);
        assertEquals(269, store.config.editorKey);
        assertEquals("Preserved macro", store.config.macros.getFirst().name);
        assertEquals(269, new Store(dir).config.editorKey);
        assertTrue(Files.readString(dir.resolve("macros.json")).contains("keyDefaultsVersion"));
    }

    @Test void keepsExistingCustomKey() throws Exception {
        writeConfig(295, true);
        assertEquals(295, new Store(dir).config.editorKey);
    }

    @Test void migrationDoesNotOverrideLaterCustomizations() throws Exception {
        writeConfig(344, false);
        assertEquals(344, new Store(dir).config.editorKey);
    }
}
