package com.rndmodgames.localization;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Language Mod Loader v2
 *
 * The four built-in languages come from the classpath ({@code /mods/language/BaseBundle_<id>.properties}). MOD-01:
 * the player's language packs come from {@link #modsFolder()}: each pack is a folder holding a {@code language.json}
 * (id, name, base language, optional locale tag) and a {@code BaseBundle_<id>.properties}. A key missing from a pack
 * falls back to its base language, then to English (UK). A pack whose id is a built-in language's only overrides the
 * keys it defines. A bad pack is skipped with one log line, never a crash. Format: {@code docs/MODDING.md}.
 * BUNDLE-FRAG: the language fragments ({@link BundleFragments}) sit over each built-in bundle.
 *
 * NOTE: The bundle needs to be preloaded while loading the game assets or will be null here
 *
 * @author Geomancer86
 */
public class LanguageModLoader {

	public static Language ENGLISH_US = new Language("en_US", LanguageModLoader.getValue("en_US"), null);
	public static Language ENGLISH_UK = new Language("en_UK", LanguageModLoader.getValue("en_UK"), null);
	public static Language SPANISH_SPAIN = new Language("sp_SP", LanguageModLoader.getValue("sp_SP"), null);
	public static Language SPANISH_LA = new Language("sp_LA", LanguageModLoader.getValue("sp_LA"), null);

	private static final Language [] builtInLanguages = new Language [] { ENGLISH_US,
																		  ENGLISH_UK,
																		  SPANISH_SPAIN,
																		  SPANISH_LA };

	/** MOD-01: the language packs folder under the game folder (next to {@code savegames/}) */
	public static final String MODS_FOLDER = "mods/language";
	/** MOD-01: the pack description file in each pack folder */
	public static final String PACK_FILE = "language.json";

	/** A pack id: letters, then an optional {@code _} and a region ("ca", "ca_ES", "pt_BR") */
	private static final Pattern PACK_ID = Pattern.compile("[A-Za-z]{2,8}(_[A-Za-z0-9]{2,8})?");

	public static I18NBundle baseBundle = null;

	/** MOD-01: the packs found by {@link #loadMods}, by lower-case id, in folder order */
	private static final Map<String, LanguagePack> packs = new LinkedHashMap<>();
	/** MOD-01: the pack chosen as the game language (a new language, not an override); null for a built-in one */
	private static LanguagePack activePack;
	/** MOD-01: the override pack of the loaded built-in bundle's language, if any */
	private static LanguagePack baseOverride;
	private static File loadedFolder;
	/** BUNDLE-FRAG: the built-in bundle id loaded ("en_us"...), whose fragments sit over the bundle */
	private static String loadedId = "";

	/** MOD-01: one player language pack */
	static final class LanguagePack {
		final Language language;
		/** the built-in language id a missing key falls back to (the built-in itself for an override pack) */
		final String base;
		final Properties keys;
		/** the "locale" tag for dates and numbers, or null to use the base language's */
		final Locale locale;
		final boolean override;

		LanguagePack(Language language, String base, Properties keys, Locale locale, boolean override) {
			this.language = language;
			this.base = base;
			this.keys = keys;
			this.locale = locale;
			this.override = override;
		}
	}

	/** The built-in languages, then the player's language packs (override packs are not listed twice). */
	public static synchronized Language [] getAllAvailableLanguages() {
		List<Language> all = new ArrayList<>(Arrays.asList(builtInLanguages));
		for (LanguagePack pack : packs.values()) {
			if (!pack.override) {
				all.add(pack.language);
			}
		}
		return all.toArray(new Language[0]);
	}

	/**
	 * U-12: the language in use among {@link #getAllAvailableLanguages()} (ids compared without case: the preference
	 * and the bundle loader keep "en_us"); English (US) when no bundle is loaded or it is unknown.
	 */
	public static synchronized Language getCurrentLanguage() {
		if (activePack != null) {
			return activePack.language;
		}
		String loaded = baseBundle != null && baseBundle.getLocale() != null ? baseBundle.getLocale().toString() : "";
		Language builtIn = builtIn(loaded);
		return builtIn != null ? builtIn : ENGLISH_US;
	}

	/** Loads a built-in language's bundle (any override pack of that language applies on top of it). */
	public static synchronized void setBundle(I18NBundle bundle) {
		String loaded = bundle != null && bundle.getLocale() != null ? bundle.getLocale().toString() : "";
		setBundle(bundle, loaded);
	}

	/**
	 * MOD-01: makes {@code languageId} the game language; {@code bundle} is the built-in bundle of
	 * {@link #bundleIdFor(String) bundleIdFor(languageId)}.
	 */
	public static synchronized void setBundle(I18NBundle bundle, String languageId) {

		baseBundle = bundle;

		// DO NOT FAIL ON MISSING KEY
		I18NBundle.setExceptionOnMissingKey(false);

		String loaded = bundle != null && bundle.getLocale() != null ? bundle.getLocale().toString() : "";
		loadedId = loaded.toLowerCase(Locale.ROOT);
		LanguagePack chosen = languageId == null ? null : packs.get(languageId.toLowerCase(Locale.ROOT));
		activePack = chosen != null && !chosen.override ? chosen : null;
		baseOverride = packs.get(loaded.toLowerCase(Locale.ROOT));
		if (baseOverride != null && !baseOverride.override) {
			baseOverride = null;
		}

		// dates and numbers follow the game language, not the machine's locale (U-12)
		if (activePack != null && activePack.locale != null) {
			GameFormat.setLocale(activePack.locale);
		} else {
			GameFormat.setLanguage(bundle != null ? bundle.getLocale() : null);
		}
	}

	/**
	 * MOD-01: the built-in bundle to load for {@code languageId}: the id itself for a built-in language, a pack's base
	 * language for a pack, English (US) for an unknown id (a pack that was removed).
	 */
	public static synchronized String bundleIdFor(String languageId) {
		Language builtIn = builtIn(languageId);
		if (builtIn != null) {
			return builtIn.getId();
		}
		LanguagePack pack = languageId == null ? null : packs.get(languageId.toLowerCase(Locale.ROOT));
		if (pack != null) {
			return pack.base;
		}
		Log.warn(Log.DATA_LOADING, "language " + languageId + " not found, using " + ENGLISH_US.getId());
		return ENGLISH_US.getId();
	}

	/** MOD-01: the folder {@link #loadMods} read last, or null before (and in test runs) */
	public static synchronized File loadedFolder() {
		return loadedFolder;
	}

	/** MOD-01: the player's language packs folder ({@code <game folder>/mods/language}) */
	public static File modsFolder(File gameFolder) {
		return new File(gameFolder, MODS_FOLDER);
	}

	/**
	 * MOD-01: forgets the packs loaded before and loads every valid pack in {@code folder} (each sub-folder holding a
	 * {@link #PACK_FILE}, or the folder itself). A missing folder means no packs.
	 *
	 * @return the ids of the packs loaded, in folder order
	 */
	public static synchronized List<String> loadMods(File folder) {
		packs.clear();
		activePack = null;
		baseOverride = null;
		loadedFolder = folder;
		if (folder == null || !folder.isDirectory()) {
			return Collections.emptyList();
		}
		List<File> candidates = new ArrayList<>();
		if (new File(folder, PACK_FILE).isFile()) {
			candidates.add(folder);
		}
		File[] children = folder.listFiles(File::isDirectory);
		if (children != null) {
			Arrays.sort(children);
			candidates.addAll(Arrays.asList(children));
		}
		List<String> loaded = new ArrayList<>();
		for (File dir : candidates) {
			LanguagePack pack = readPack(dir);
			if (pack == null) {
				continue;
			}
			String key = pack.language.getId().toLowerCase(Locale.ROOT);
			if (packs.containsKey(key)) {
				Log.warn(Log.DATA_LOADING, "language pack " + dir.getName() + " skipped: id " + pack.language.getId()
						+ " already loaded");
				continue;
			}
			packs.put(key, pack);
			loaded.add(pack.language.getId());
			Log.info(Log.DATA_LOADING, "language pack " + pack.language.getId() + " loaded from " + dir.getName() + " ("
					+ pack.keys.size() + " keys" + (pack.override ? ", overrides the built-in" : ", base " + pack.base)
					+ ")");
		}
		return loaded;
	}

	/** One pack folder, or null (logged once) when it is not a valid pack. */
	private static LanguagePack readPack(File dir) {
		File description = new File(dir, PACK_FILE);
		if (!description.isFile()) {
			return null; // not a pack folder (no line: any folder may sit here)
		}
		try {
			JsonValue json = new JsonReader().parse(utf8(description));
			if (json == null || !json.isObject()) {
				return skip(dir, PACK_FILE + " is not a JSON object");
			}
			String id = json.getString("id", null);
			if (id == null || !PACK_ID.matcher(id).matches()) {
				return skip(dir, "bad or missing id " + id);
			}
			Language builtIn = builtIn(id);
			File bundle = bundleFile(dir, id);
			if (bundle == null) {
				return skip(dir, "no BaseBundle_" + id + ".properties");
			}
			Properties keys = new Properties();
			try (Reader reader = new StringReader(utf8(bundle))) {
				keys.load(reader);
			}
			if (keys.isEmpty()) {
				return skip(dir, bundle.getName() + " has no keys");
			}
			if (builtIn != null) {
				return new LanguagePack(builtIn, builtIn.getId(), keys, null, true);
			}
			String name = json.getString("name", id);
			String baseId = json.getString("base", ENGLISH_UK.getId());
			Language base = builtIn(baseId);
			if (base == null) {
				Log.warn(Log.DATA_LOADING, "language pack " + id + ": unknown base " + baseId + ", using "
						+ ENGLISH_UK.getId());
				base = ENGLISH_UK;
			}
			String tag = json.getString("locale", null);
			Locale locale = tag == null || tag.isBlank() ? null : Locale.forLanguageTag(tag);
			Language language = new Language(id, name, null);
			language.setMod(true);
			return new LanguagePack(language, base.getId(), keys, locale, false);
		} catch (IOException | RuntimeException e) {
			return skip(dir, e.getClass().getSimpleName() + ": " + e.getMessage());
		}
	}

	private static LanguagePack skip(File dir, String why) {
		Log.warn(Log.DATA_LOADING, "language pack " + dir.getName() + " skipped: " + why);
		return null;
	}

	/** the pack's {@code BaseBundle_<id>.properties}, the id's case ignored */
	private static File bundleFile(File dir, String id) {
		String wanted = ("BaseBundle_" + id + ".properties").toLowerCase(Locale.ROOT);
		File[] files = dir.listFiles(File::isFile);
		if (files != null) {
			Arrays.sort(files);
			for (File file : files) {
				if (file.getName().toLowerCase(Locale.ROOT).equals(wanted)) {
					return file;
				}
			}
		}
		return null;
	}

	/** the file as UTF-8 text; a file that is not valid UTF-8 throws */
	private static String utf8(File file) throws IOException {
		byte[] bytes = Files.readAllBytes(file.toPath());
		try {
			return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
		} catch (CharacterCodingException e) {
			throw new IOException(file.getName() + " is not UTF-8", e);
		}
	}

	private static Language builtIn(String id) {
		if (id != null) {
			for (Language language : builtInLanguages) {
				if (language.getId().equalsIgnoreCase(id)) {
					return language;
				}
			}
		}
		return null;
	}

	/** GP-15: the data id of the career's country ({@code key@country} overrides read first); null for none */
	private static volatile String countryScope;

	/** GP-15: reads the country's own words ({@code key@<country id>}) from now on; null clears */
	public static void useCountry(String countryDataId) {
	    countryScope = countryDataId;
	    countrySource = null;
	}

	private static volatile java.util.function.Supplier<String> countrySource;

	/** GP-15: the country is asked of {@code source} on each read (the career's club may change); null clears */
	public static void useCountrySource(java.util.function.Supplier<String> source) {
	    countrySource = source;
	    countryScope = null;
	}

	/** REV65-07: the career club's role rung ("manager"...), or null on the base rung; {@code key@<rung>} overrides read second */
	private static volatile java.util.function.Supplier<String> rungSource;

	/** REV65-07: the rung is asked of {@code source} on each read (null, or the base rung's id, means none); null clears */
	public static void useRungSource(java.util.function.Supplier<String> source) {
	    rungSource = source;
	}

	/**
	 * Returns a value from the loaded language: the chosen pack, then the override pack of its base language, then the
	 * built-in bundle, then English (UK).
	 *
	 * @param key
	 * @return
	 */
	public static String getValue(String key) {
	    return countryWords(getValueRaw(key));
	}

	private static final java.util.regex.Pattern TRAINER_WORD =
	        java.util.regex.Pattern.compile("\\b(?:([Aa])\\s+)?([Tt])rainer(s?)\\b");

	/**
	 * ARGMD-03: a country's word for the trainer ({@code word_trainer@<country>}, {@code word_trainers@<country>}): the
	 * English "trainer" of any text reads as the country's own word while a career of that country is on (Argentine
	 * text says "entrenador"; the head coach of 1965 is the "director t\u00e9cnico", keyed by hand). No key: the text as is.
	 */
	public static String countryWords(String value) {
	    if (value == null || value.indexOf("rainer") < 0) {
	        return value;
	    }
	    java.util.function.Supplier<String> source = countrySource;
	    String scope = source != null ? source.get() : countryScope;
	    if (scope == null) {
	        return value;
	    }
	    // the words switch on with the rung, as the "<key>@<country>@manager" keys do: a British-run club of 1891 (the
	    // secretary rung) keeps its English trainer
	    java.util.function.Supplier<String> rungs = rungSource;
	    String rung = rungs != null ? rungs.get() : null;
	    if (rung == null) {
	        return value;
	    }
	    String one = lookup("word_trainer@" + scope + "@" + rung);
	    String many = lookup("word_trainers@" + scope + "@" + rung);
	    if (one == null) {
	        return value;
	    }
	    java.util.regex.Matcher m = TRAINER_WORD.matcher(value);
	    StringBuilder out = new StringBuilder();
	    while (m.find()) {
	        boolean plural = !m.group(3).isEmpty();
	        String w = plural && many != null ? many : one;
	        if (m.group(2).equals("T")) {
	            w = Character.toUpperCase(w.charAt(0)) + w.substring(1);
	        }
	        // "a trainer" -> "an entrenador": the article of the new word (a vowel opens it)
	        String art = m.group(1) == null ? "" : (m.group(1) + (isVowel(w.charAt(0)) ? "n " : " "));
	        m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(art + w));
	    }
	    m.appendTail(out);
	    return out.toString();
	}

	private static boolean isVowel(char c) {
	    return "aeiouAEIOU".indexOf(c) >= 0;
	}

	/** FIX-FH-ENG: the keys {@link #getValue} could not find, with how many times, for scripts that read the log's gaps */
	private static final java.util.Map<String, Integer> MISSING_SEEN = new java.util.concurrent.ConcurrentHashMap<>();

	/** FIX-FH-ENG: the missing keys asked for since the last call (key -> times), then forgotten */
	public static java.util.Map<String, Integer> drainMissingKeys() {
	    java.util.Map<String, Integer> out = new java.util.TreeMap<>(MISSING_SEEN);
	    MISSING_SEEN.clear();
	    return out;
	}

	private static String getValueRaw(String key) {
	    // GP-15 (D80): a country's own words: "<key>@<country id>" wins over "<key>" while a career of that country is on
	    java.util.function.Supplier<String> source = countrySource;
	    String scope = source != null ? source.get() : countryScope;
	    // REV-ARG67: a country's words for one rung ("<key>@<country>@<rung>") win over the country's plain words, so an
	    // Argentine technical director is not called a secretary by the country's secretary-era text
	    java.util.function.Supplier<String> rungFirst = rungSource;
	    String rungNow = rungFirst != null ? rungFirst.get() : null;
	    if (scope != null && rungNow != null && key.indexOf('@') < 0) {
	        String both = key + "@" + scope + "@" + rungNow;
	        if (hasValue(both)) {
	            return getValueRaw(both);
	        }
	    }
	    if (scope != null && key.indexOf('@') < 0) {
	        String scoped = key + "@" + scope;
	        if (hasValue(scoped)) {
	            return getValueRaw(scoped);
	        }
	    }

	    // REV65-07: the wording of the club's rung ("<key>@manager"): after the country's words, before the plain key
	    java.util.function.Supplier<String> rungs = rungSource;
	    String rung = rungs != null ? rungs.get() : null;
	    if (rung != null && key.indexOf('@') < 0) {
	        String scoped = key + "@" + rung;
	        if (hasValue(scoped)) {
	            return getValueRaw(scoped);
	        }
	    }

	    if (baseBundle == null && activePack == null) {
	        // no bundle loaded yet (headless tests, early statics): the English (US) file from the classpath
	        String value = fallback().getProperty(key);
	        return value == null || value.isEmpty() ? key : value.replace("???", "");
	    }

	    String value = lookup(key);
	    if (value == null) {
	        Log.info(Log.DATA_LOADING, "missing bundle key: " + key);
	        MISSING_SEEN.merge(key, 1, Integer::sum);
	        return key;
	    }
	    return value.replace("???", "");
	}

	/** TAC65-11: true when the loaded language (or its fallbacks) has a value for {@code key}; logs nothing. */
	public static boolean hasValue(String key) {
	    if (baseBundle == null && activePack == null) {
	        String value = fallback().getProperty(key);
	        return value != null && !value.isEmpty();
	    }
	    return lookup(key) != null;
	}

	private static String lookup(String key) {
	    LanguagePack pack = activePack;
	    if (pack != null) {
	        String value = pack.keys.getProperty(key);
	        if (value != null && !value.isEmpty()) {
	            return value;
	        }
	    }
	    LanguagePack override = baseOverride;
	    if (override != null) {
	        String value = override.keys.getProperty(key);
	        if (value != null && !value.isEmpty()) {
	            return value;
	        }
	    }
	    I18NBundle bundle = baseBundle;
	    if (bundle != null) {
	        // BUNDLE-FRAG: the language's fragments (and the English (UK) fragments for keys it lacks)
	        String value = BundleFragments.layer(loadedId.isEmpty() ? BundleFragments.FALLBACK : loadedId)
	                .getProperty(key);
	        if (value != null && !value.isEmpty()) {
	            return value;
	        }
	    }
	    if (bundle != null) {
	        String value = bundle.get(key);
	        if (value != null && !value.isEmpty() && !value.equals("???" + key + "???")) {
	            return value;
	        }
	    }
	    if (pack != null || override != null) {
	        String value = englishUk().getProperty(key);
	        if (value != null && !value.isEmpty()) {
	            return value;
	        }
	    }
	    return null;
	}

	/**
	 * The label of {@code key} with {0}, {1}... replaced by {@code args}. The bundles hold plain patterns (no
	 * MessageFormat quoting, so an apostrophe is just an apostrophe).
	 */
	public static String format(String key, Object... args) {
	    String result = getValue(key);
	    for (int i = 0; i < args.length; i++) {
	        result = result.replace("{" + i + "}", String.valueOf(args[i]));
	    }
	    return args.length == 0 ? result : noDoubleArticle(result);
	}

	private static final java.util.regex.Pattern DOUBLE_THE = java.util.regex.Pattern.compile("\\b([Tt]he) [Tt]he\\b(?= [A-Za-z])");

	/**
	 * FIX-POL88 (POL88-02): a pattern that says "the {0}" given a name that already carries its article ("The Football
	 * Association") would read "the The Football Association"; the second article goes, so no call site has to care.
	 */
	public static String noDoubleArticle(String text) {
	    return text == null || text.length() < 7 ? text : DOUBLE_THE.matcher(text).replaceAll("$1");
	}

	private static Properties fallback;
	private static Properties englishUk;

	private static synchronized Properties fallback() {
	    if (fallback == null) {
	        fallback = BundleFragments.builtIn("en_us");
	    }
	    return fallback;
	}

	/** MOD-01: the last fallback of a language pack's missing key */
	private static synchronized Properties englishUk() {
	    if (englishUk == null) {
	        englishUk = BundleFragments.builtIn("en_uk");
	    }
	    return englishUk;
	}
}
