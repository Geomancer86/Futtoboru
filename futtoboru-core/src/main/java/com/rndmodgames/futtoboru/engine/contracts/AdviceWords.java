package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Reason;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.TrainerFacts;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Voice;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02c (docs/design/RETAINED_LIST.md section 4): the advice's reason codes as plain period sentences, and one
 * voice as a line ("Trainer: keep, played 19 of 22; among our best of late."). Words only: the verdicts and codes are
 * {@link RetainedAdvice}'s. Each reason has the bundle key {@code retained_reason_<code>}; the numbers it names come
 * from what the trainer knows ({@link TrainerFacts}) and the man's ask. The replies letter (RET-02e) can use the same
 * sentences.
 */
public final class AdviceWords {

    /** the key prefix of the reasons' sentences */
    public static final String REASON_PREFIX = "retained_reason_";

    private AdviceWords() {
    }

    /** @return the bundle key of a reason's sentence */
    public static String reasonKey(Reason r) {
        return REASON_PREFIX + r.code();
    }

    /** @return every reason key (for the bundle test) */
    public static List<String> allKeys() {
        List<String> keys = new ArrayList<>();
        for (Reason r : Reason.values()) {
            keys.add(reasonKey(r));
        }
        for (Verdict v : Verdict.values()) {
            keys.add(verdictKey(v));
        }
        keys.add("retained_verdict_keep_if_cheap_at");
        keys.add(ON_EXPENSES);
        return keys;
    }

    /** FIX-LINDEBT2: the committee keeps a professional on expenses only, as last year's books carry no wage */
    public static final String ON_EXPENSES = "retained_verdict_keep_on_expenses";

    /** @return the bundle key of a verdict's word ({@code retained_verdict_keep}, {@code _keep_if_cheap}, {@code _let_go}) */
    public static String verdictKey(Verdict v) {
        return "retained_verdict_" + v.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return the verdict in words; keep if cheap names the wage when there is one ("keep at 25s or under") */
    public static String verdict(Verdict v, BigDecimal wage) {
        if (v == Verdict.KEEP_IF_CHEAP && wage != null && wage.signum() > 0) {
            return LanguageModLoader.format("retained_verdict_keep_if_cheap_at",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(wage));
        }
        if (v == Verdict.KEEP_IF_CHEAP && wage != null) {
            return LanguageModLoader.getValue(ON_EXPENSES); // FIX-LINDEBT2: the books carry no wage
        }
        return LanguageModLoader.getValue(verdictKey(v));
    }

    /**
     * @param facts  what the trainer knows of the man (games, age, injury), or null when not known
     * @param asking his asking wage for next season, or null
     * @return one reason as a sentence part ("played 19 of 22", "asks 45s: the top of what we pay")
     */
    public static String sentence(Reason r, TrainerFacts facts, BigDecimal asking) {
        String key = reasonKey(r);
        String ask = asking != null ? com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(asking) : ""; // terms: book money
        switch (r) {
        case FIRST_ELEVEN:
        case SELDOM_PICKED:
            return facts != null ? LanguageModLoader.format(key, facts.picked(), facts.clubMatches())
                    : LanguageModLoader.getValue(key + "_plain");
        case AGE_RISING:
        case AGE_PRIME:
        case AGE_VETERAN:
            return facts != null ? LanguageModLoader.format(key, facts.age())
                    : LanguageModLoader.getValue(key + "_plain");
        case LONG_INJURY:
            return facts != null ? LanguageModLoader.format(key, facts.injuredDays())
                    : LanguageModLoader.getValue(key + "_plain");
        case WAGE_LOW:
        case WAGE_FAIR:
        case WAGE_HIGH:
            return asking != null && asking.signum() > 0 ? LanguageModLoader.format(key, ask)
                    : LanguageModLoader.getValue(key + "_plain");
        default:
            return LanguageModLoader.getValue(key);
        }
    }

    /** @return the reasons that need a "_plain" form (no number known) */
    public static List<String> plainKeys() {
        List<String> keys = new ArrayList<>();
        for (Reason r : List.of(Reason.FIRST_ELEVEN, Reason.SELDOM_PICKED, Reason.AGE_RISING, Reason.AGE_PRIME,
                Reason.AGE_VETERAN, Reason.LONG_INJURY, Reason.WAGE_LOW, Reason.WAGE_FAIR, Reason.WAGE_HIGH)) {
            keys.add(reasonKey(r) + "_plain");
        }
        return keys;
    }

    /** @return the voice's first {@code n} reasons as sentence parts joined ("played 19 of 22; 24, in his prime") */
    public static String reasons(Voice voice, int n, TrainerFacts facts, BigDecimal asking) {
        StringBuilder sb = new StringBuilder();
        for (Reason r : voice.top(n)) {
            if (sb.length() > 0) {
                sb.append(LanguageModLoader.getValue("retained_reason_join"));
            }
            sb.append(sentence(r, facts, asking));
        }
        return sb.toString();
    }

    /**
     * @return the voice's advice without its name: "keep, played 19 of 22; among our best of late." or "let go." when
     *         it gives no reason
     */
    public static String advice(Voice voice, int n, TrainerFacts facts, BigDecimal asking) {
        String verdict = verdict(voice.verdict(), voice.wage());
        String why = reasons(voice, n, facts, asking);
        return why.isEmpty() ? LanguageModLoader.format("retained_advice_bare", verdict)
                : LanguageModLoader.format("retained_advice_why", verdict, why);
    }

    /**
     * RET-02g: one man another club let go, for the close-season letter's "Not retained elsewhere": "John Holmes,
     * half-back, let go by Bolton Wanderers. Their committee: "his pace is going."" (the followed voice's first reason).
     *
     * @param position his position in words ("" when none)
     */
    public static String elsewhere(String name, String position, String club, AiRetainedList.Choice choice) {
        String why = reasons(choice.voice(), 1, choice.advice().facts(), choice.advice().asking());
        if (why.isEmpty()) {
            return LanguageModLoader.format("retained_elsewhere_bare", name, position, club);
        }
        String voice = LanguageModLoader.getValue(choice.followed() == AiRetainedList.Followed.TRAINER
                ? "retained_elsewhere_trainer" : "retained_elsewhere_committee");
        return LanguageModLoader.format("retained_elsewhere_line", name, position, club, voice, why);
    }

    /** @return the whole line: "Trainer: keep, played 19 of 22; among our best of late." */
    public static String line(String voiceKey, Voice voice, int n, TrainerFacts facts, BigDecimal asking) {
        return LanguageModLoader.format("retained_advice_line", LanguageModLoader.getValue(voiceKey),
                advice(voice, n, facts, asking));
    }
}
