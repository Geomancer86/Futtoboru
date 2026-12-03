package com.rndmodgames.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import com.rndmodgames.MemoryPreferences;
import com.rndmodgames.PreferencesManager;

/** MOD-01: language packs from a mods folder (load, fallback per key, override, bad packs, the saved choice). */
class LanguageModLoaderTest {

    @TempDir
    Path mods;
    @TempDir
    Path bases;

    private I18NBundle previousBundle;

    @BeforeEach
    void remember() {
        previousBundle = LanguageModLoader.baseBundle;
    }

    @AfterEach
    void restore() {
        LanguageModLoader.loadMods(null);
        LanguageModLoader.setBundle(previousBundle);
    }

    @Test
    void aPackLoadsAndIsListedAsAMod() throws IOException {
        catalan();
        assertEquals(List.of("ca_ES"), LanguageModLoader.loadMods(mods.toFile()));
        Language[] all = LanguageModLoader.getAllAvailableLanguages();
        assertEquals(5, all.length);
        Language pack = all[4];
        assertEquals("ca_ES", pack.getId());
        assertTrue(pack.isMod());
        assertEquals("Catala " + LanguageModLoader.getValue("language_mod_marker"), pack.toString());
        assertEquals(mods.toFile(), LanguageModLoader.loadedFolder());
    }

    @Test
    void aMissingKeyFallsBackToTheBaseThenEnglishUk() throws IOException {
        catalan();
        LanguageModLoader.loadMods(mods.toFile());
        assertEquals("sp_SP", LanguageModLoader.bundleIdFor("ca_es"));
        LanguageModLoader.setBundle(tinyBase("sp_sp", "language=Idioma\nlanguage_help=Ayuda\n"), "ca_es");

        assertEquals("Llengua", LanguageModLoader.getValue("language"), "the pack's own key");
        assertEquals("Ayuda", LanguageModLoader.getValue("language_help"), "the base language's key");
        assertEquals(englishUk().getProperty("autosave"), LanguageModLoader.getValue("autosave"), "English (UK) last");
        assertEquals("no_such_key_anywhere", LanguageModLoader.getValue("no_such_key_anywhere"));
        assertEquals("ca_ES", LanguageModLoader.getCurrentLanguage().getId());
        assertEquals(Locale.forLanguageTag("ca-ES"), GameFormat.locale(), "the pack's locale for dates");
    }

    @Test
    void anOverridePackChangesOnlyItsKeys() throws IOException {
        Path fix = Files.createDirectories(mods.resolve("wording"));
        Files.writeString(fix.resolve("language.json"), "{ \"id\": \"en_uk\", \"name\": \"ignored\" }");
        Files.writeString(fix.resolve("BaseBundle_en_UK.properties"), "language=Tongue\n");
        assertEquals(List.of("en_UK"), LanguageModLoader.loadMods(mods.toFile()));
        assertEquals(4, LanguageModLoader.getAllAvailableLanguages().length, "not listed twice");

        LanguageModLoader.setBundle(tinyBase("en_uk", "language=Language\nlanguage_help=Help\n"));
        assertEquals("Tongue", LanguageModLoader.getValue("language"));
        assertEquals("Help", LanguageModLoader.getValue("language_help"));
        assertEquals("en_UK", LanguageModLoader.getCurrentLanguage().getId());

        LanguageModLoader.setBundle(tinyBase("sp_sp", "language=Idioma\n"));
        assertEquals("Idioma", LanguageModLoader.getValue("language"), "only for its own language");
    }

    @Test
    void badPacksAreSkippedNeverACrash() throws IOException {
        catalan();
        pack("badjson", "{ id: ", "BaseBundle_xx.properties", "a=b\n");
        pack("badid", "{ \"id\": \"../evil\" }", "BaseBundle_evil.properties", "a=b\n");
        pack("nobundle", "{ \"id\": \"pt_PT\" }", "BaseBundle_pt_BR.properties", "a=b\n");
        pack("empty", "{ \"id\": \"eu\" }", "BaseBundle_eu.properties", "# nothing\n");
        pack("escape", "{ \"id\": \"gl\" }", "BaseBundle_gl.properties", "a=\\uZZZZ\n");
        Path latin1 = pack("latin1", "{ \"id\": \"it\" }", "BaseBundle_it.properties", "a=b\n");
        Files.write(latin1.resolve("BaseBundle_it.properties"), new byte[] { 'a', '=', (byte) 0xE9, '\n' });
        pack("twin", "{ \"id\": \"CA_es\" }", "BaseBundle_ca_es.properties", "a=b\n");
        Files.createDirectories(mods.resolve("not-a-pack"));
        Files.writeString(mods.resolve("stray.txt"), "hello");

        assertEquals(List.of("ca_ES"), LanguageModLoader.loadMods(mods.toFile()));
        assertEquals(List.of(), LanguageModLoader.loadMods(mods.resolve("missing").toFile()));
    }

    @Test
    void anUnknownBaseFallsBackToEnglishUk() throws IOException {
        pack("pt", "{ \"id\": \"pt_PT\", \"name\": \"Portugues\", \"base\": \"klingon\" }", "BaseBundle_pt_PT.properties",
                "language=Idioma\n");
        LanguageModLoader.loadMods(mods.toFile());
        assertEquals("en_UK", LanguageModLoader.bundleIdFor("pt_PT"));
        assertEquals("en_US", LanguageModLoader.bundleIdFor("removed_pack"));
    }

    @Test
    void theChoicePersists() throws IOException {
        catalan();
        LanguageModLoader.loadMods(mods.toFile());
        PreferencesManager preferences = new PreferencesManager(new MemoryPreferences());
        preferences.saveLocale(new Locale("ca_ES"));

        // the next start: the saved id, its base bundle, the pack on top
        String saved = new PreferencesManager(preferences.prefs).getSavedLocale().toString();
        LanguageModLoader.setBundle(tinyBase(LanguageModLoader.bundleIdFor(saved).toLowerCase(Locale.ROOT),
                "language_help=Ayuda\n"), saved);
        assertEquals("ca_ES", LanguageModLoader.getCurrentLanguage().getId());
        assertEquals("Llengua", LanguageModLoader.getValue("language"));
        assertTrue(Arrays.stream(LanguageModLoader.getAllAvailableLanguages())
                .anyMatch(l -> l.getId().equalsIgnoreCase(saved)), "Settings can select it");
    }

    @Test
    void withoutPacksNothingChanges() {
        assertEquals(List.of(), LanguageModLoader.loadMods(null));
        assertEquals(4, LanguageModLoader.getAllAvailableLanguages().length);
        assertFalse(LanguageModLoader.getAllAvailableLanguages()[0].isMod());
    }

    private void catalan() throws IOException {
        pack("catalan", "{ \"id\": \"ca_ES\", \"name\": \"Catala\", \"base\": \"sp_SP\", \"locale\": \"ca-ES\" }",
                "BaseBundle_ca_ES.properties", "language=Llengua\n");
    }

    private Path pack(String folder, String json, String bundleName, String bundle) throws IOException {
        Path dir = Files.createDirectories(mods.resolve(folder));
        Files.writeString(dir.resolve("language.json"), json);
        Files.writeString(dir.resolve(bundleName), bundle, StandardCharsets.UTF_8);
        return dir;
    }

    /** a built-in-like bundle with only the given keys, so a missing key really is missing */
    private I18NBundle tinyBase(String id, String body) throws IOException {
        Path dir = Files.createDirectories(bases.resolve(id));
        Files.writeString(dir.resolve("BaseBundle_" + id + ".properties"), body, StandardCharsets.UTF_8);
        return I18NBundle.createBundle(new FileHandle(dir.resolve("BaseBundle").toFile()), new Locale(id), "UTF-8");
    }

    private static Properties englishUk() throws IOException {
        Properties p = new Properties();
        try (InputStream in = LanguageModLoaderTest.class.getResourceAsStream("/mods/language/BaseBundle_en_uk.properties")) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }
}
