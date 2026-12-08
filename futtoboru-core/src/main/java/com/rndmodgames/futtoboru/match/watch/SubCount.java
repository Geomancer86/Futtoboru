package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-UX-5: what the Substitute button reads, from the laws of the match's era and competition: "Substitute 0/1"
 * and the short why ("The laws of the day allow 1 substitute, for an injured man only."). Pure; nothing but the rules
 * profile (data, D80) and the count of substitutes used.
 */
record SubCount(int used, int allowed, String label, String why) {

    /** substitutes are allowed at all */
    boolean any() {
        return allowed > 0;
    }

    /**
     * @param rules          the match's laws ({@code rules.maxSubstitutes}, {@code rules.substituteReason})
     * @param used           substitutes the manager's side has used
     * @param competitionWhy the competition's own why when its rules allow none (null: none)
     */
    static SubCount of(RulesProfile rules, int used, String competitionWhy) {
        boolean allowed = rules.substitutesAllowed();
        return of(allowed ? rules.maxSubstitutes() : 0, allowed ? rules.substituteReason() : SubstituteReason.NONE,
                used, competitionWhy);
    }

    static SubCount of(int max, SubstituteReason reason, int used, String competitionWhy) {
        int allowed = reason == SubstituteReason.NONE ? 0 : Math.max(0, max);
        String label = LanguageModLoader.format("watch_sub_count", used, allowed);
        String why;
        if (allowed == 0) {
            why = competitionWhy != null && !competitionWhy.isEmpty() ? competitionWhy
                    : LanguageModLoader.getValue("watch_sub_count_why_none");
        } else {
            why = LanguageModLoader.format(whyKey(reason), allowed);
        }
        return new SubCount(used, allowed, label, why);
    }

    static String whyKey(SubstituteReason reason) {
        return switch (reason) {
            case GOALKEEPER_INJURY -> "watch_sub_count_why_keeper";
            case INJURY -> "watch_sub_count_why_injury";
            case ANY -> "watch_sub_count_why_any";
            default -> "watch_sub_count_why_none";
        };
    }
}
