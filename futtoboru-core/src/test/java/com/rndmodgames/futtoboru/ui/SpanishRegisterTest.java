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
 * D60 P8 guard: Spanish text that a letter, the committee, the press, an official, a landlord, a doctor or another
 * club's secretary addresses to the secretary is in "usted" (su, le, "considere", "responda"). "Tu" belongs only
 * between players and in dressing-room talk (voices_*, voice_*), and UI labels stay neutral (infinitive).
 * This flags tu/tus/te/ti, vuestro, the tu past ("aceptaste") and tu imperatives ("Elige", "Pon") in the keys of
 * those families, in both Spanish bundles (fragments included).
 */
public class SpanishRegisterTest {

    /** Key prefixes whose text is letter, committee, press or official voice or a log line about the secretary. */
    static final Pattern FORMAL_KEYS = Pattern.compile("^(friendly_(reason|letter|accepted|declined|cancelled|invitation|lapsed|alliance)"
            + "|discipline_|unrest_|petition_|alliance_answer|rumour_(done|him|text|why)|health_rumour_|ground_rent|ground_landlord"
            + "|ground_lease|ground_seek|trainer_note|retained_(row|status|terms|follow|open|answer|books)|poach_|negotiation_"
            + "|watch_trip|inbox_deleg|trial_(taken|confirm|letter)|jobs_(application|counter|accept)|club_application"
            + "|agm_|committee_|motion_|msg_|paper_|regs_|turnpro_|continue_stop|training_booking|drink_why).*");

    /** Words that end in -iste/-aste but are not a tu past tense. */
    static final String NOT_PAST = "triste|existe|insiste|persiste|resiste|consiste|asiste|desiste|baste|contraste|engaste|chiste";

    static final Pattern TU = Pattern.compile("(?iu)(?<![\\p{L}])(tu|tus|te|ti|contigo|vuestr[oa]s?|vosotros|(?!(?:" + NOT_PAST
            + ")\\b)\\p{L}+(?:aste|iste|steis))(?![\\p{L}])");

    static final Pattern TU_IMPERATIVE = Pattern.compile("(?u)(^|[.:;?!¿¡]\\s*)(Elige|Escribe|Fija|Decide|Ofrece|Hazle"
            + "|Escucha|Abre|Pon|Pulsa|Mira|Piensa|Revisa|Considera|Responde|Usa|Haz|Ve|Ten|Cuida|Recuerda|Pregunta"
            + "|Cambia|Prueba|Compara|Contesta|Busca|Lee|Cierra|Compra|Envia|Envía)\\b");

    /** Dressing-room and player-to-player lines keep tu. */
    static boolean exempt(String key) {
        return key.startsWith("voices_") || key.startsWith("voice_");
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
