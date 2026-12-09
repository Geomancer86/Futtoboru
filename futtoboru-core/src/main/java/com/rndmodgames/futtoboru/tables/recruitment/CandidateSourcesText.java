package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Newspaper;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.localization.LanguageModLoader;

/** R-05: the shown text of a shortlist entry's source and suggester, a man's name, a paper in the advert box. */
final class CandidateSourcesText {

    /** bundle key prefix of a source ({@code recruit_source_letter}) */
    static final String SOURCE_KEY = "recruit_source_";

    private static final String[] LEVEL_KEYS = { "opinion_level_0", "opinion_level_1", "opinion_level_2",
            "opinion_level_3", "opinion_level_4", "opinion_level_5" };
    /** by {@code CandidateOpinions.Wage} ordinal: AMATEUR, WITHIN, OVER */
    private static final String[] WAGE_KEYS = { "opinion_wage_amateur", "opinion_wage_within", "opinion_wage_over" };

    private CandidateSourcesText() {
    }

    /** the trainer's level 0-5 as the words "a fair player, no more" (keys are listed here for the key guard) */
    static String levelWord(int level) {
        return LanguageModLoader.getValue(LEVEL_KEYS[Math.max(0, Math.min(LEVEL_KEYS.length - 1, level))]);
    }

    static String name(Person person) {
        return ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
    }

    /** "His letter", "Advert (Athletic News)", "Tip", "Agent", "Not retained (Stoke)", "Our choice" */
    static String source(ShortlistEntry e) {
        String source = e.getSource() != null ? e.getSource() : ShortlistEntry.OWN;
        String label = LanguageModLoader.getValue(SOURCE_KEY + source);
        if (ShortlistEntry.ADVERT.equals(source) || ShortlistEntry.RELEASED.equals(source)) {
            String detail = e.getDetail();
            if (ShortlistEntry.ADVERT.equals(source)) {
                RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
                Newspaper n = data != null && detail != null ? data.getNewspapers().get(detail) : null;
                detail = n != null ? n.name() : detail;
            }
            return detail == null ? label : LanguageModLoader.format("recruit_source_with", label, detail);
        }
        return label;
    }

    /** "Trainer Jack Hill", "Mr J. McIntyre", the paper, or "-" for his own letter or our choice */
    static String suggestedBy(ShortlistEntry e) {
        if (e.getSuggestedBy() == null) {
            return "-";
        }
        if (e.getSuggestedRole() != null) {
            return LanguageModLoader.format("recruit_suggested_role",
                    LanguageModLoader.getValue(PerceptionCard.ROLE_KEY + e.getSuggestedRole()), e.getSuggestedBy());
        }
        return e.getSuggestedBy();
    }

    /** "Athletic News (Manchester, Lancashire) 0.15" */
    static String paper(Newspaper n) {
        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        String region = data != null && data.getPools().get(n.region()) != null ? data.getPools().get(n.region()).name()
                : n.region();
        return LanguageModLoader.format("shortlist_advert_paper_line", n.name(), n.place(), region,
                Money.format(Shortlists.pounds(n.costPence())));
    }

    /** PT-C04: "A good player (a fair idea): a rare turn of speed", or "Not seen yet" */
    static String trainerLine(CandidateOpinions.Opinion o, java.util.Map<Perception.Attr, Perception.Range> ranges,
            com.rndmodgames.futtoboru.data.Player p) {
        String level = LanguageModLoader.getValue(LEVEL_KEYS[o.level()]);
        if (!o.seen()) {
            return capital(level);
        }
        boolean keeper = p.getPosition() == com.rndmodgames.futtoboru.data.Position.GOALKEEPER;
        StringBuilder words = new StringBuilder();
        for (String key : Perception.phraseKeys(ranges, keeper)) {
            words.append(words.length() == 0 ? "" : LanguageModLoader.getValue("perceive_join"))
                    .append(LanguageModLoader.getValue(key));
        }
        String sure = o.confidenceKey() != null ? LanguageModLoader.getValue(o.confidenceKey()) : "?";
        return LanguageModLoader.format("opinion_line", capital(level), sure, words.toString());
    }

    /** PT1-04: the trainer's level alone, capitalised: "A good player", "Not seen yet" (the key word, shown strong) */
    static String trainerLevel(CandidateOpinions.Opinion o) {
        return capital(LanguageModLoader.getValue(LEVEL_KEYS[o.level()]));
    }

    /**
     * D46: the stars of the trainer's level, as precise as his own view: the width of his range is his doubt, the
     * cuts are the level words' (a star and its word never disagree); none when he has not seen the man
     */
    static PerceptionStars.Rating levelStars(java.util.Map<Perception.Attr, Perception.Range> ranges, boolean keeper) {
        return PerceptionStars.onScale(CandidateOpinions.abilityRange(ranges, keeper), CandidateOpinions.LEVEL_CUTS);
    }

    /** D46: the stars of one judge's rating of the man (his own range); none when his range is not kept */
    static PerceptionStars.Rating judgeStars(CandidateOpinions.Judge j) {
        return PerceptionStars.onScale(j.ability(), CandidateOpinions.LEVEL_CUTS);
    }

    /** PT1-04: the rest of his line: "A fair idea: a rare turn of speed"; empty when he has not seen him */
    static String trainerDetail(CandidateOpinions.Opinion o, java.util.Map<Perception.Attr, Perception.Range> ranges,
            com.rndmodgames.futtoboru.data.Player p) {
        if (!o.seen()) {
            return "";
        }
        boolean keeper = p.getPosition() == com.rndmodgames.futtoboru.data.Position.GOALKEEPER;
        StringBuilder words = new StringBuilder();
        for (String key : Perception.phraseKeys(ranges, keeper)) {
            words.append(words.length() == 0 ? "" : LanguageModLoader.getValue("perceive_join"))
                    .append(LanguageModLoader.getValue(key));
        }
        String sure = o.confidenceKey() != null ? LanguageModLoader.getValue(o.confidenceKey()) : "?";
        return LanguageModLoader.format("opinion_detail", capital(sure), words.toString());
    }

    /** PT-C04: "His wage is within our band; a local man; well known" */
    static String committeeLine(CandidateOpinions.Favour f) {
        StringBuilder sb = new StringBuilder(capital(LanguageModLoader.getValue(WAGE_KEYS[f.wage().ordinal()])));
        if (f.local()) {
            sb.append("; ").append(LanguageModLoader.getValue("opinion_local"));
        }
        if (f.reputationBand() != 0) {
            sb.append("; ").append(LanguageModLoader.getValue(f.reputationBand() > 0 ? "opinion_known_high"
                    : "opinion_known_low"));
        }
        return sb.toString();
    }

    /** PT-C04a: "Trainer: fast, good wind. Captain: shirks a charge." on lines of their own, and the doubt */
    static String judgeLines(java.util.List<CandidateOpinions.Judge> judges) {
        StringBuilder sb = new StringBuilder();
        for (CandidateOpinions.Judge j : judges) {
            sb.append('\n').append(judgeLine(j));
        }
        if (CandidateOpinions.disagree(judges)) {
            sb.append('\n').append(disagreeLine(judges));
        }
        return sb.toString();
    }

    /** "Trainer: fast, good wind." */
    static String judgeLine(CandidateOpinions.Judge j) {
        StringBuilder words = new StringBuilder();
        for (String key : j.phraseKeys()) {
            words.append(words.length() == 0 ? "" : LanguageModLoader.getValue("perceive_join"))
                    .append(LanguageModLoader.getValue(key));
        }
        return LanguageModLoader.format("opinion_judge",
                LanguageModLoader.getValue(PerceptionCard.roleKey(j.role())), words.toString());
    }

    /** the doubt line when two judges differ by two levels or more, or empty */
    static String disagreeLine(java.util.List<CandidateOpinions.Judge> judges) {
        return CandidateOpinions.disagree(judges) ? LanguageModLoader.getValue("opinion_disagree") : "";
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
