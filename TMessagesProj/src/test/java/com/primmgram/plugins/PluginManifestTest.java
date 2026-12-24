/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.primmgram.plugins.PluginManifest.InvalidPlugin;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class PluginManifestTest {
    private static String with(String... lines) {
        StringBuilder s = new StringBuilder("// ==PrimmPlugin==\n// @id a.b\n// @name Name\n");
        for (String line : lines) s.append("// ").append(line).append('\n');
        return s + "// ==/PrimmPlugin==\ncode();";
    }

    private static void rejects(String source) {
        try {
            PluginManifest.parse(source);
        } catch (InvalidPlugin expected) {
            return;
        }
        fail(source);
    }

    @Test public void bundledPluginsAreValid() throws Exception {
        File[] files = new File("src/main/assets/primm_plugins").listFiles((d, n) -> n.endsWith(".pgplugin"));
        assertEquals(4, files.length);
        for (File file : files) {
            PluginManifest m = PluginManifest.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            assertFalse(m.name.ru.isEmpty() || m.description.ru.isEmpty());
        }
    }

    @Test public void readsEverythingDeclared() throws Exception {
        PluginManifest m = PluginManifest.parse("\uFEFF" + with("@name:ru Имя", "@send", "@action go | Go | Иди",
                "@switch s | on | S", "@slider n | -4 | 6 | 2 | 0 | N | Н").replace("\n", "\r\n"));
        assertTrue(m.send);
        assertEquals("Имя", m.name.get(true));
        assertEquals("Иди", m.actions.get(0).title.get(true));
        assertEquals("S", m.options.get(0).title.get(true));
        assertEquals(1, m.options.get(0).initial);
        assertEquals(6, m.options.get(1).clamp(99));
        assertEquals(-4, m.options.get(1).clamp(-99));
    }

    @Test public void refusesBadHeaders() {
        rejects(null);
        rejects("");
        rejects("alert(1)");
        rejects(with()); // asks for nothing
        rejects(with("@send").replace("// ==/PrimmPlugin==", ""));
        rejects(with("@send", "@network")); // an ability this version does not have
        rejects(with("@send", "@name Twice"));
        rejects(with("@action go"));
        rejects(with("@action go | A", "@switch go | on | B"));
        rejects(with("@slider n | 0 | 10 | 3 | 0 | N", "@send"));
        rejects(with("@slider n | 0 | 10 | 5 | 1 | N", "@send"));
        rejects(with("@send").replace("@id a.b", "@id ../../evil"));
        rejects(with("@send").replace("@id a.b", "@id a..b"));
        rejects(with("@send").replace("@id a.b", "@id A/B"));
    }

    @Test public void namesCannotHideText() throws Exception {
        assertEquals("a b", PluginManifest.parse(with("@send").replace("@name Name", "@name a\u202Eb")).name.en);
    }
}
