package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * D60 P8 guard: every Spanish string where the game, a letter, the committee, the press, an official, a landlord, a
 * doctor or another club's secretary speaks to the secretary is in "usted" (su, le, "considere", "responda"). "Tu" belongs only
 * between players and in dressing-room talk (voices_*, voice_*), and UI labels stay neutral (infinitive).
 * This flags tu/tus/te/ti, vuestro, the tu past ("aceptaste") and tu imperatives ("Elige", "Pon") in every key
 * (the LABELS set holds bare labels and third-person lines the imperative pattern misreads), in both Spanish bundles (fragments included).
 */
public class SpanishRegisterTest {

    /** Key prefixes whose text is letter, committee, press or official voice or a log line about the secretary. */
    /** Every Spanish key is formal except the dressing-room voices (see {@link #exempt}). */
    static final Pattern FORMAL_KEYS = Pattern.compile(".*");

    /** Words that end in -iste/-aste but are not a tu past tense. */
    static final String NOT_PAST = "triste|existe|insiste|persiste|resiste|consiste|asiste|desiste|baste|contraste|engaste|chiste|desgaste|engaste|baste|gaste";

    static final Pattern TU = Pattern.compile("(?iu)(?<![\\p{L}])(tu|tus|te|ti|contigo|puedes|quieres|tienes|eres|estás|sabes|vas|verás|ves|debes|necesitas|conoces|llevas|eliges|contestas|pongas|hagas|elijas|vayas|tengas|puedas|vuestr[oa]s?|vosotros|(?!(?:" + NOT_PAST
            + ")\\b)\\p{L}+(?:aste|iste|steis))(?![\\p{L}])");

    static final Pattern TU_IMPERATIVE = Pattern.compile("(?u)(^|[.:;?!¿¡]\\s*)(Elige|Escribe|Fija|Decide|Ofrece|Hazle"
            + "|Escucha|Abre|Pon|Pulsa|Mira|Piensa|Revisa|Considera|Responde|Usa|Haz|Ve|Ten|Cuida|Recuerda|Pregunta"
            + "|Cambia|Prueba|Compara|Contesta|Busca|Lee|Cierra|Compra|Vuelve|Avanza|Envia|Envía)\\b");

    /** Dressing-room and player-to-player lines keep tu. */
    static final java.util.Set<String> LABELS = java.util.Set.of("tac_step_toss_captaindecides", "scene_keeper_trial",
            "trial_done", "trial_on", "calendar_deadline_retained_closes", "calendar_deadline_retained_opens",
            "desk_overview_handled_by", "second_xi_need_injury", "era.league-1891-fourteen-clubs.body", "era.ifab-1925-offside-two.title", "settings_sound_test",
            // third person ("the paper writes", "the referee decides"), not tu imperatives
            "press_stance_sharp", "press_stance_plain", "ground_call_why_inspect", "era.league-1946-resumption.title",
            "era.sfl-1946-league-resumes.title");

    static boolean exempt(String key) {
        return LABELS.contains(key) || key.startsWith("voices_") || key.startsWith("voice_");
    }

    @Test
    void formalSpanishUsesUsted() throws IOException {
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, Properties> bundle : LanguageBundleKeysTest.bundles().entrySet()) {
            if (!bundle.getKey().startsWith("BaseBundle_sp")) {
                continue;
            }
            for (String key : bundle.getValue().stringPropertyNames()) {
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
        assertTrue(!TU.matcher("Acepte su invitación; triste asunto").find());
        assertTrue(!TU_IMPERATIVE.matcher("Elija un club").find());
    }
}
