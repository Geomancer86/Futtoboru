package com.rndmodgames.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;

/** BUNDLE-FRAG: language fragments load, merge over the base, fall back to en_uk and report duplicates. */
@Tag("slow") // D111: 2.6 s, over the 2 s of a per-merge test
class BundleFragmentsTest {

    private static final ClassLoader CL = BundleFragmentsTest.class.getClassLoader();

    @TempDir
    Path temp;

    private I18NBundle previousBundle;

    @BeforeEach
    void remember() {
        previousBundle = LanguageModLoader.baseBundle;
    }

    @AfterEach
    void restore() {
        LanguageModLoader.setBundle(previousBundle);
    }

    @Test
    void fragmentsLoadSortedByFileName() {
        List<BundleFragments.Fragment> en = BundleFragments.list(CL, "fragtest/fragments", "en_uk", null);
        assertEquals(List.of("A-LANE.properties", "B-LANE.properties"), en.stream().map(BundleFragments.Fragment::name).toList());
        assertEquals("A UK", en.get(0).keys().getProperty("a.key"));
        assertTrue(BundleFragments.list(CL, "fragtest/fragments", "en_us", null).isEmpty(), "a language may have none");
    }

    @Test
    void fragmentsMergeOverTheBaseAndFallBackToEnglishUk() {
        List<String> problems = new ArrayList<>();
        Properties sp = BundleFragments.bundle(CL, "fragtest/fragments", "fragtest/BaseBundle_", "sp_sp", problems);
        assertEquals(List.of(), problems);
        assertEquals("Base SP", sp.getProperty("base.key"));
        assertEquals("A SP ñ", sp.getProperty("a.key"), "own fragment wins, read as UTF-8");
        assertEquals("Only UK", sp.getProperty("only.uk"), "en_uk fragment fills a key the language lacks");
        assertEquals("B UK", sp.getProperty("b.key"));
        // a language with neither base nor fragments still gets the en_uk fragment keys
        Properties us = BundleFragments.bundle(CL, "fragtest/fragments", "fragtest/BaseBundle_", "en_us", problems);
        assertEquals("A UK", us.getProperty("a.key"));
        assertNull(us.getProperty("base.key"), "base bundles never fall back through this layer");
    }

    @Test
    void keyInBaseAndFragmentOrInTwoFragmentsIsAProblem() {
        List<String> problems = new ArrayList<>();
        Properties en = BundleFragments.bundle(CL, "fragdup/fragments", "fragdup/BaseBundle_", "en_uk", problems);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.contains("'base.key' is in the base bundle")), problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.contains("'shared' is in fragments A.properties and B.properties")),
                problems.toString());
        assertEquals("Base", en.getProperty("base.key"), "the base keeps its value");
        assertEquals("first", en.getProperty("shared"), "the first fragment by name keeps its value");
    }

    @Test
    void keyTwiceInOneFragmentIsAProblem() throws IOException {
        List<String> problems = new ArrayList<>();
        Properties p = BundleFragments.load(new ByteArrayInputStream("k=1\nk=2\n".getBytes(StandardCharsets.UTF_8)),
                "X.properties", problems);
        assertEquals(List.of("X.properties: key 'k' twice"), problems);
        assertEquals("1", p.getProperty("k"));
    }

    @Test
    void fragmentsAreFoundInAJarWithoutFolderEntries() throws IOException {
        Path jar = temp.resolve("game.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            put(out, "mods/language/BaseBundle_en_uk.properties", "base=1\n");
            put(out, "mods/language/fragments/en_uk/Z.properties", "z=Z\n");
            put(out, "mods/language/fragments/en_uk/A.properties", "a=A\n");
            put(out, "mods/language/fragments/en_uk/sub/no.properties", "no=no\n");
        }
        try (URLClassLoader loader = new URLClassLoader(new URL[] { jar.toUri().toURL() }, null)) {
            List<BundleFragments.Fragment> found = BundleFragments.list(loader, BundleFragments.ROOT, "en_uk",
                    BundleFragments.BASE);
            assertEquals(List.of("A.properties", "Z.properties"),
                    found.stream().map(BundleFragments.Fragment::name).toList());
        }
    }

    /** The game loader: test-only fragments in src/test/resources/mods/language/fragments sit over the real bundles. */
    @Test
    void theGameReadsFragmentsAndFallsBackToEnglishUk() throws IOException {
        LanguageModLoader.setBundle(tinyBase("sp_sp", "language=Idioma\n"));
        assertEquals("SP fragment", LanguageModLoader.getValue("test.bundlefrag.both"));
        assertEquals("Only in the UK fragment", LanguageModLoader.getValue("test.bundlefrag.only_uk"));
        assertEquals("Idioma", LanguageModLoader.getValue("language"));

        LanguageModLoader.setBundle(tinyBase("en_uk", "language=Language\n"));
        assertEquals("UK fragment", LanguageModLoader.getValue("test.bundlefrag.both"));

        // the real classpath bundles see the fragment keys too (what the key tests read)
        assertEquals("Only in the UK fragment", BundleFragments.builtIn("sp_la").getProperty("test.bundlefrag.only_uk"));
        assertEquals("SP fragment", BundleFragments.builtIn("sp_sp").getProperty("test.bundlefrag.both"));
        assertEquals("Only in the UK fragment", BundleFragments.layer("en_us").getProperty("test.bundlefrag.only_uk"));
        assertNull(BundleFragments.layer("en_us").getProperty("language"), "the layer holds fragment keys only");
    }

    private static void put(JarOutputStream out, String name, String text) throws IOException {
        out.putNextEntry(new JarEntry(name));
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }

    private I18NBundle tinyBase(String id, String body) throws IOException {
        Path dir = Files.createDirectories(temp.resolve(id));
        Files.writeString(dir.resolve("BaseBundle_" + id + ".properties"), body, StandardCharsets.UTF_8);
        return I18NBundle.createBundle(new FileHandle(dir.resolve("BaseBundle").toFile()), new Locale(id), "UTF-8");
    }

    /** FIX-RED-361: a language's layer from a cold cache used to call builtIn() inside computeIfAbsent on the same map
     * (ConcurrentModificationException on the first Spanish load). */
    @Test
    void aLayerFromAColdCacheDoesNotThrow() {
        for (String lang : List.of("sp_sp", "sp_la", "en_us", "en_uk")) {
            BundleFragments.clearCache();
            java.util.Properties layer = org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> BundleFragments.layer(lang), lang);
            assertTrue(layer != null, lang);
            assertTrue(BundleFragments.builtIn(lang).size() >= layer.size(), lang);
        }
    }
}
