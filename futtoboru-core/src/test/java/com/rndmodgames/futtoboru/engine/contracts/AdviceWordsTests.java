package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Reason;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.TrainerFacts;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Voice;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/** RET-02c: the advice's reason codes as plain period sentences, and a voice as one line. */
class AdviceWordsTests extends BaseTest {

    private static final TrainerFacts FACTS = new TrainerFacts(7.1, 19, 22, 34, 80, 28, 60, 1, 2);

    @Test
    void everyReasonAndVerdictHasItsWordsInAllFourBundles() throws IOException {
        for (String key : AdviceWords.allKeys()) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
        for (String key : AdviceWords.plainKeys()) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
        for (String key : List.of("retained_reason_join", "retained_advice_line", "retained_advice_bare",
                "retained_advice_why", "retained_advice_disagree", "retained_voice_trainer", "retained_voice_committee",
                "retained_col_trainer", "retained_follow_trainer", "retained_follow_committee", "retained_follow_hint",
                "retained_follow_none", "retained_follow_done", "retained_follow_as_trainer",
                "retained_follow_as_committee", "retained_follow_nobody", "retained_follow_comma")) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
    }

    @Test
    void everyReasonIsASentenceWithItsNumbersFilledIn() {
        for (Reason r : Reason.values()) {
            String withFacts = AdviceWords.sentence(r, FACTS, ContractBand.ofShillings(45));
            String plain = AdviceWords.sentence(r, null, null);
            for (String s : List.of(withFacts, plain)) {
                assertFalse(s.isBlank(), r + " has no words");
                assertFalse(s.contains("{"), r + " left a placeholder: " + s);
                assertFalse(s.startsWith("retained_"), r + " shows its key: " + s);
            }
        }
        assertEquals(LanguageModLoader.format("retained_reason_first_eleven", 19, 22),
                AdviceWords.sentence(Reason.FIRST_ELEVEN, FACTS, null));
        assertTrue(AdviceWords.sentence(Reason.FIRST_ELEVEN, FACTS, null).contains("19"));
        assertTrue(AdviceWords.sentence(Reason.FIRST_ELEVEN, FACTS, null).contains("22"));
        assertTrue(AdviceWords.sentence(Reason.AGE_VETERAN, FACTS, null).contains("34"));
        assertTrue(AdviceWords.sentence(Reason.LONG_INJURY, FACTS, null).contains("28"));
        String money = Money.format(ContractBand.ofShillings(45));
        assertTrue(AdviceWords.sentence(Reason.WAGE_HIGH, FACTS, ContractBand.ofShillings(45)).contains(money));
        // no number known: the plain form
        assertEquals(LanguageModLoader.getValue("retained_reason_wage_high_plain"),
                AdviceWords.sentence(Reason.WAGE_HIGH, FACTS, null));
        assertEquals(LanguageModLoader.getValue("retained_reason_first_eleven_plain"),
                AdviceWords.sentence(Reason.FIRST_ELEVEN, null, null));
        assertEquals(LanguageModLoader.getValue("retained_reason_no_cover"),
                AdviceWords.sentence(Reason.NO_COVER, FACTS, null));
    }

    @Test
    void aVoiceReadsAsOneLineWithItsTopReasons() {
        Voice keep = new Voice(Verdict.KEEP, List.of(Reason.FIRST_ELEVEN, Reason.FORM_GOOD, Reason.AGE_PRIME), null);
        String line = AdviceWords.line("retained_voice_trainer", keep, 2, FACTS, null);
        String expected = LanguageModLoader.getValue("retained_voice_trainer") + " "
                + LanguageModLoader.getValue("retained_verdict_keep") + ", "
                + LanguageModLoader.format("retained_reason_first_eleven", 19, 22)
                + LanguageModLoader.getValue("retained_reason_join")
                + LanguageModLoader.getValue("retained_reason_form_good") + ".";
        assertEquals(expected, line);
        assertFalse(line.contains(LanguageModLoader.format("retained_reason_age_prime", 34)), "only two reasons");

        Voice letGo = new Voice(Verdict.LET_GO, List.of(), null);
        assertEquals(LanguageModLoader.getValue("retained_verdict_let_go") + ".",
                AdviceWords.advice(letGo, 2, FACTS, null));
    }

    @Test
    void keepIfCheapNamesItsWage() {
        Voice cheap = new Voice(Verdict.KEEP_IF_CHEAP, List.of(Reason.AGE_VETERAN), ContractBand.ofShillings(25));
        String advice = AdviceWords.advice(cheap, 2, FACTS, ContractBand.ofShillings(32));
        assertTrue(advice.startsWith(
                LanguageModLoader.format("retained_verdict_keep_if_cheap_at", Money.format(ContractBand.ofShillings(25)))),
                advice);
        assertEquals(LanguageModLoader.getValue("retained_verdict_keep_if_cheap"),
                AdviceWords.verdict(Verdict.KEEP_IF_CHEAP, null));
    }

    @Test
    void theJoinAndCommaKeepTheirSpace() {
        assertEquals("; ", LanguageModLoader.getValue("retained_reason_join"));
        assertEquals(", ", LanguageModLoader.getValue("retained_follow_comma"));
    }
}
