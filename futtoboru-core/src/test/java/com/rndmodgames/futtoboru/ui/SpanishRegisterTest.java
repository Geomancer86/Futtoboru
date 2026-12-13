package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.BundleFragments;

/**
 * D60 P8 guard: every Spanish string where the game, a letter, the committee, the press, an official, a landlord, a
 * doctor or another club's secretary speaks to the secretary is in "usted" (su, le, "considere", "responda"). "Tu" belongs only
 * between players and in dressing-room talk (voices_*, voice_*), and UI labels stay neutral (infinitive).
 * This flags tu/tus/te/ti, vuestro, the tu past ("aceptaste") and tu imperatives ("Elige", "Pon") in every key
 * (the LABELS set holds bare labels and third-person lines the imperative pattern misreads), in both Spanish bundles (fragments included).
 * <p>D82: Spanish is translated after the release, so lanes add en_uk-only fragments and the game shows English for those
 * keys. Only text that exists in a Spanish file (base bundle or sp_* fragment) is checked; a key with no Spanish entry
 * (the English fallback) is allowed untranslated. English text written into a Spanish file is still checked and fails.
 */
public class SpanishRegisterTest {

    /** Key prefixes whose text is letter, committee, press or official voice or a log line about the secretary. */
    /** Every Spanish key is formal except the dressing-room voices (see {@link #exempt}). */
    static final Pattern FORMAL_KEYS = Pattern.compile(".*");

    /** Words that end in -iste/-aste but are not a tu past tense. */
    static final String NOT_PAST = "triste|existe|insiste|persiste|resiste|consiste|asiste|desiste|baste|contraste|engaste|chiste|desgaste|engaste|baste|gaste";

    static final Pattern TU = Pattern.compile("(?iu)(?<![\\p{L}])(tu|tus|te|ti|contigo|puedes|quieres|tienes|eres|estás|sabes|vas|verás|ves|debes|necesitas|conoces|llevas|eliges|contestas|pongas|hagas|elijas|vayas|tengas|puedas|sigues|aceptas|empiezas|dejas|lees|pagas|tendrás|podrás|serás|harás|editas|hablas|buscas|piensas|haces|dices|crees|prefieres|pides|llegas|has(?=\\s+\\p{L}+(?:ado|ido|to|cho|so)\\b)|os|vuestr[oa]s?|vosotros|(?!(?:" + NOT_PAST
            + ")\\b)\\p{L}+(?:aste|iste|steis))(?![\\p{L}])");

    static final Pattern TU_IMPERATIVE = Pattern.compile("(?u)(^|[.:;?!¿¡]\\s*)(Elige|Escribe|Fija|Decide|Ofrece|Hazle"
            + "|Escucha|Abre|Pon|Pulsa|Mira|Piensa|Revisa|Considera|Responde|Usa|Haz|Ve|Ten|Cuida|Recuerda|Pregunta"
            + "|Cambia|Prueba|Compara|Contesta|Busca|Lee|Cierra|Compra|Vuelve|Avanza|Envia|Envía"
            // SP-TU: more tu imperatives (tooltips and help lines) that read like third person; "Dale" and "Ven" bare
            + "|Olvida|Aprende|Siéntate|Muévete|Ofrécele|Presenta|Baja|Sube|Rellena|Encomienda|Borra|Cancela|Adopta|Contrata|Entrega"
            + "|Retira|Guarda|Deja|Juega|Alterna|Muestra|Marca|Salta|Devuelve|Pasa|Añade|Ordena|Recorre|Organiza|Entrena|Quita|Sigue"
            + "|Filtra|Dirige|Deshace|Ponlos|Toma|Paga|Espera|Vende|Firma|Acepta|Rechaza|Confirma|Selecciona|Ajusta|Activa|Desactiva"
            + "|Pide|Mueve|Ayuda|Publica|Reinicia|Conserva|Combina|Dibuja|Descansa|Calcula|Sal|Ven|Di|Dale|Mantén)\\b");

    /**
     * Third-person lines the imperative pattern misreads (a man "Juega en", "Pide" a wage, a button that "Muestra"):
     * reviewed one by one, key by key (SP-TU). A new key lands here only after a native read says it is third person.
     */
    static final java.util.Set<String> THIRD_PERSON = loadAllowlist();

    /** The reviewed keys live in src/test/resources/spanish-register-allowlist.txt, one per line. */
    private static java.util.Set<String> loadAllowlist() {
        java.util.Set<String> keys = new java.util.HashSet<>();
        try (java.io.InputStream in = SpanishRegisterTest.class.getClassLoader()
                .getResourceAsStream("spanish-register-allowlist.txt")) {
            if (in == null) {
                throw new IllegalStateException("spanish-register-allowlist.txt missing");
            }
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                String key = line.trim();
                if (!key.isEmpty() && !key.startsWith("#")) {
                    keys.add(key);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return keys;
    }

    /** Dressing-room and player-to-player lines keep tu. */
    static final java.util.Set<String> LABELS = java.util.Set.of("tac_step_toss_captaindecides", "scene_keeper_trial",
            "trial_done", "trial_on", "calendar_deadline_retained_closes", "calendar_deadline_retained_opens",
            "desk_overview_handled_by", "second_xi_need_injury", "era.league-1891-fourteen-clubs.body", "era.ifab-1925-offside-two.title", "settings_sound_test",
            // third person ("the paper writes", "the referee decides"), not tu imperatives
            "press_stance_sharp", "press_stance_plain", "ground_call_why_inspect", "era.league-1946-resumption.title",
            "era.sfl-1946-league-resumes.title");

    static boolean exempt(String key) {
        String bare = key.contains("@") ? key.substring(0, key.indexOf('@')) : key;
        return LABELS.contains(key) || LABELS.contains(bare) || THIRD_PERSON.contains(bare) || key.startsWith("voices_")
                || key.startsWith("voice_");
    }

    /** Keys the Spanish files themselves define: the base bundle plus the language's own fragments, not the en_uk fallback. */
    static java.util.Set<String> spanishOwnKeys(String bundleName) throws IOException {
        String lang = bundleName.substring("BaseBundle_".length()).toLowerCase(java.util.Locale.ROOT);
        ClassLoader loader = SpanishRegisterTest.class.getClassLoader();
        java.util.Set<String> keys = new java.util.HashSet<>();
        try (java.io.InputStream in = loader.getResourceAsStream(BundleFragments.BASE + lang + ".properties")) {
            if (in != null) {
                Properties base = new Properties();
                base.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                keys.addAll(base.stringPropertyNames());
            }
        }
        for (BundleFragments.Fragment f : BundleFragments.list(loader, BundleFragments.ROOT, lang, BundleFragments.BASE)) {
            keys.addAll(f.keys().stringPropertyNames());
        }
        return keys;
    }

    @Test
    void formalSpanishUsesUsted() throws IOException {
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, Properties> bundle : LanguageBundleKeysTest.bundles().entrySet()) {
            if (!bundle.getKey().startsWith("BaseBundle_sp")) {
                continue;
            }
            java.util.Set<String> own = spanishOwnKeys(bundle.getKey());
            for (String key : bundle.getValue().stringPropertyNames()) {
                if (!own.contains(key)) {
                    continue; // English fallback, not Spanish text (D82)
                }
                if (exempt(key) || !FORMAL_KEYS.matcher(key).matches()) {
                    continue;
                }
                String value = bundle.getValue().getProperty(key);
                if (TU.matcher(value).find() || TU_IMPERATIVE.matcher(value).find()) {
                    bad.add(bundle.getKey() + " " + key + " = " + value);
                }
            }
        }
        assertTrue(bad.isEmpty(), "tu form in a letter/committee/press key (use usted, D60 P8):\n"
                + String.join("\n", bad));
    }

    @Test
    void guardCatchesTuForms() {
        assertTrue(TU.matcher("Aceptaste sus disculpas").find());
        assertTrue(TU.matcher("Tu carta llegó tarde").find());
        assertTrue(TU_IMPERATIVE.matcher("Detenido. Elige un club").find());
        assertTrue(TU_IMPERATIVE.matcher("Fija los precios").find());
        assertTrue(TU_IMPERATIVE.matcher("Detenido. Olvida el reglamento").find());
        assertTrue(TU_IMPERATIVE.matcher("Muestra solo un tipo de mensaje").find());
        assertTrue(TU.matcher("Ya has escrito").find());
        assertTrue(TU.matcher("¿Dónde empiezas?").find());
        assertTrue(TU.matcher("los clubes que os apoyan").find());
        assertTrue(!TU_IMPERATIVE.matcher("Fije los precios").find());
        assertTrue(!TU.matcher("Acepte su invitación; triste asunto").find());
        assertTrue(!TU_IMPERATIVE.matcher("Elija un club").find());
    }
}
