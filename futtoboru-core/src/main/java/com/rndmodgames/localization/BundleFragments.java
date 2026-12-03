package com.rndmodgames.localization;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import com.rndmodgames.futtoboru.system.Log;

/**
 * BUNDLE-FRAG (D57): language fragments. A lane puts its new keys in
 * {@code mods/language/fragments/<lang>/<LANE-ID>.properties} instead of the four base bundles, so lanes never edit the
 * same file. Each fragment is optional per language. Fragments merge over the base bundle in file-name order; a key a
 * language's fragment lacks falls back to the English (UK) fragment. A key in both a base bundle and a fragment, in two
 * fragments of one language, or twice in one fragment is a problem ({@code BundleDuplicateKeysTest} fails on it; the
 * game logs it and keeps the first value). {@code tools/i18n/fold_fragments.py} folds fragments into the base bundles.
 */
public final class BundleFragments {

    /** classpath folder of the fragments, one sub-folder per built-in language id */
    public static final String ROOT = "mods/language/fragments";
    /** classpath prefix of the base bundles ({@code + id + ".properties"}) */
    public static final String BASE = "mods/language/BaseBundle_";
    /** the language a key missing from a language's fragments falls back to */
    public static final String FALLBACK = "en_uk";
    /** the built-in bundle ids (file suffixes, lower case) */
    public static final List<String> BUILT_IN = List.of("en_us", "en_uk", "sp_sp", "sp_la");

    private static final Map<String, Properties> CACHE = new HashMap<>();

    /** Tests: forget every cached bundle, so a layer is built from a cold cache. */
    static synchronized void clearCache() {
        CACHE.clear();
    }

    private BundleFragments() {
    }

    /** One fragment file: its name and keys. */
    public record Fragment(String name, Properties keys) {
    }

    /**
     * The built-in bundle {@code id} as the game sees it: base bundle, the language's fragments, then the English (UK)
     * fragments for keys still missing. Cached; problems are logged once.
     */
    public static synchronized Properties builtIn(String id) {
        String key = id == null ? FALLBACK : id.toLowerCase(Locale.ROOT);
        // no computeIfAbsent: layer() calls builtIn() while filling the same cache (ConcurrentModificationException)
        Properties cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        List<String> problems = new ArrayList<>();
        Properties bundle = bundle(loader(), ROOT, BASE, key, problems);
        for (String problem : problems) {
            Log.warn(Log.DATA_LOADING, "language fragment: " + problem);
        }
        CACHE.put(key, bundle);
        return bundle;
    }

    /**
     * Only the fragment keys the game adds to bundle {@code id} (its own fragments, then English (UK) fragment keys it
     * lacks); keys of the base bundle are left out. Cached with {@link #builtIn}.
     */
    public static synchronized Properties layer(String id) {
        String lang = id == null ? FALLBACK : id.toLowerCase(Locale.ROOT);
        String key = lang + "#layer";
        Properties cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Properties base = read(loader(), BASE + lang + ".properties", null);
        Properties full = builtIn(lang); // fills the cache itself: never inside a computeIfAbsent on CACHE
        Properties layer = new Properties();
        for (String name : full.stringPropertyNames()) {
            if (base == null || !base.containsKey(name)) {
                layer.setProperty(name, full.getProperty(name));
            }
        }
        CACHE.put(key, layer);
        return layer;
    }

    /**
     * Base bundle {@code baseResource + id + ".properties"} (may be missing), then {@code root/id/*.properties}, then
     * {@code root/en_uk/*.properties} for keys still missing. Problems (duplicates) go to {@code problems}.
     */
    public static Properties bundle(ClassLoader loader, String root, String baseResource, String id,
            List<String> problems) {
        String lang = id.toLowerCase(Locale.ROOT);
        Properties out = new Properties();
        Properties base = read(loader, baseResource + lang + ".properties", null);
        if (base != null) {
            out.putAll(base);
        }
        Properties own = merge(list(loader, root, lang, baseResource), lang, problems);
        for (String key : own.stringPropertyNames()) {
            if (out.containsKey(key)) {
                problems.add(lang + ": key '" + key + "' is in the base bundle and in a fragment");
                continue;
            }
            out.setProperty(key, own.getProperty(key));
        }
        if (!lang.equals(FALLBACK)) {
            Properties english = merge(list(loader, root, FALLBACK, baseResource), FALLBACK, new ArrayList<>());
            for (String key : english.stringPropertyNames()) {
                out.putIfAbsent(key, english.getProperty(key));
            }
        }
        return out;
    }

    /** The fragments, merged in list order; a key in two fragments keeps the first and is a problem. */
    public static Properties merge(List<Fragment> fragments, String lang, List<String> problems) {
        Properties out = new Properties();
        Map<String, String> from = new HashMap<>();
        for (Fragment fragment : fragments) {
            for (String key : fragment.keys().stringPropertyNames()) {
                String first = from.putIfAbsent(key, fragment.name());
                if (first != null) {
                    problems.add(lang + ": key '" + key + "' is in fragments " + first + " and " + fragment.name());
                } else {
                    out.setProperty(key, fragment.keys().getProperty(key));
                }
            }
        }
        return out;
    }

    /**
     * The fragment files of {@code lang} under classpath folder {@code root}, sorted by file name. A key twice in one
     * file is reported by {@link #read} (logged). {@code anchorPrefix} names a classpath resource prefix whose jar is
     * also scanned (a jar built without folder entries); null skips that.
     */
    public static List<Fragment> list(ClassLoader loader, String root, String lang, String anchorPrefix) {
        String folder = root + "/" + lang.toLowerCase(Locale.ROOT);
        TreeMap<String, Fragment> found = new TreeMap<>();
        try {
            Enumeration<URL> urls = loader.getResources(folder);
            while (urls.hasMoreElements()) {
                scan(urls.nextElement(), folder, found);
            }
            if (anchorPrefix != null) {
                URL anchor = loader.getResource(anchorPrefix + FALLBACK + ".properties");
                if (anchor != null && "jar".equals(anchor.getProtocol())) {
                    scanJar(anchor, folder, found);
                }
            }
        } catch (IOException | URISyntaxException | RuntimeException e) {
            Log.warn(Log.DATA_LOADING, "language fragments of " + lang + " unreadable: " + e.getMessage());
        }
        return new ArrayList<>(found.values());
    }

    private static void scan(URL url, String folder, TreeMap<String, Fragment> found)
            throws IOException, URISyntaxException {
        if ("file".equals(url.getProtocol())) {
            Path dir = Paths.get(url.toURI());
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".properties"))
                        .filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    if (!found.containsKey(name)) {
                        try (InputStream in = Files.newInputStream(file)) {
                            found.put(name, new Fragment(name, load(in, name, null)));
                        }
                    }
                }
            }
        } else if ("jar".equals(url.getProtocol())) {
            scanJar(url, folder, found);
        }
    }

    private static void scanJar(URL url, String folder, TreeMap<String, Fragment> found) throws IOException {
        URLConnection connection = url.openConnection();
        if (!(connection instanceof JarURLConnection jarConnection)) {
            return;
        }
        jarConnection.setUseCaches(false);
        String prefix = folder + "/";
        try (JarFile jar = jarConnection.getJarFile()) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String path = entry.getName();
                if (entry.isDirectory() || !path.startsWith(prefix) || !path.endsWith(".properties")) {
                    continue;
                }
                String name = path.substring(prefix.length());
                if (name.contains("/") || found.containsKey(name)) {
                    continue;
                }
                try (InputStream in = jar.getInputStream(entry)) {
                    found.put(name, new Fragment(name, load(in, name, null)));
                }
            }
        }
    }

    /** A classpath properties file as UTF-8, or null when missing. */
    static Properties read(ClassLoader loader, String resource, List<String> problems) {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            return in == null ? null : load(in, resource, problems);
        } catch (IOException e) {
            Log.warn(Log.DATA_LOADING, "language bundle " + resource + " unreadable: " + e.getMessage());
            return null;
        }
    }

    /** UTF-8 properties; a key twice in the file keeps the first value and is a problem (logged when null). */
    static Properties load(InputStream in, String name, List<String> problems) throws IOException {
        Properties out = new Properties() {
            private static final long serialVersionUID = 1L;

            @Override
            public synchronized Object put(Object key, Object value) {
                if (containsKey(key)) {
                    String problem = name + ": key '" + key + "' twice";
                    if (problems != null) {
                        problems.add(problem);
                    } else {
                        Log.warn(Log.DATA_LOADING, "language fragment: " + problem);
                    }
                    return get(key);
                }
                return super.put(key, value);
            }
        };
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            out.load(reader);
        }
        Properties plain = new Properties();
        plain.putAll(out);
        return plain;
    }

    private static ClassLoader loader() {
        ClassLoader loader = BundleFragments.class.getClassLoader();
        return loader != null ? loader : ClassLoader.getSystemClassLoader();
    }
}
