package com.rndmodgames.futtoboru.engine.officials;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * REF-01: the officials in words, pure (a key-to-template function, so tests read one bundle): their names, the
 * secretary's verdict ("Firm, misses little"), the referee's line at the kick-off and at an appeal in the minute
 * feed, and the report's sentence. Variants are hash-picked by the voices' {@link MatchVoices.Picker}: no draw.
 */
public final class OfficialsText {

    private OfficialsText() {
    }

    /** every bundle key these texts use besides the {@code voices_referee_*} variants (bundle tests) */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>(List.of("official_name", "official_name_town", "official_verdict",
                "official_referee", "official_umpire_of", "official_eye_tail", "official_heading",
                "official_umpire_own", "report_officials", "report_referee_stood", "report_referee_denied",
                "official_linesman_of", "official_linesman_neutral_1", "official_linesman_neutral_2", "report_officials_ln", "report_officials_lm", "report_referee_stood_lm", "report_referee_denied_lm"));
        for (int i = 1; i <= 5; i++) {
            keys.add("official_manner_" + i);
            keys.add("official_eye_" + i);
        }
        return keys;
    }

    /** "Mr J. Hartley (Bolton)" for a referee, "Mr J. Holden" for an umpire */
    public static String name(Official o, Function<String, String> text) {
        return o.town() != null ? fill(text.apply("official_name_town"), o.name(), o.town())
                : fill(text.apply("official_name"), o.name());
    }

    /** "Firm, misses little": his manner and the eye as the secretary sees it */
    public static String verdict(Official o, Perception.Range eye, Function<String, String> text) {
        return fill(text.apply("official_verdict"), text.apply(MatchOfficials.mannerKey(o)),
                text.apply(MatchOfficials.eyeKey(eye)));
    }

    /** a verdict with its stars in words, as letters and text lines tell them ("Firm, misses little (4 stars)") */
    public static String verdictWithStars(Official o, Perception.Range eye, Function<String, String> text) {
        return PerceptionStars.withText(verdict(o, eye, text), MatchOfficials.stars(eye));
    }

    /**
     * The referee's lines of the minute feed: who has charge at the kick-off, then each appeal and how he settled it.
     * An ECS match tells its own disputed goals ({@code facts.play()}); an instant match the one its report tells
     * ({@code instantDisputed}: the losing side, the away side in a draw, appealed the other's first goal; it stood).
     */
    public static List<MatchVoices.Line> feed(MatchOfficials.Crew crew, MatchFacts facts, boolean instantDisputed,
            Function<String, String> text) {
        List<MatchVoices.Line> out = new ArrayList<>();
        if (crew == null || facts == null) {
            return out;
        }
        MatchVoices.Picker picker = new MatchVoices.Picker(facts.matchKey(), text);
        out.add(new MatchVoices.Line(0, MatchVoices.Voice.REFEREE, MatchVoices.Side.NONE,
                picker.pick(kickoffToken(crew), 0, crew.referee().surname(),
                        crew.referee().town() != null ? crew.referee().town() : text.apply("referee_town_none"), // REV65-R3: never "of null"
                        crew.homeUmpire().surname(), facts.home(), crew.awayUmpire().surname(), facts.away())));
        if (facts.play() != null) {
            for (MatchFacts.Incident i : facts.play().incidents()) {
                if (i.type() == MatchEventType.DISPUTED_GOAL) {
                    out.add(appeal(picker, crew, facts, i.minute(), i.home(), i.detail() == 1));
                }
            }
        } else if (instantDisputed) {
            boolean homeScored = facts.homeGoals() >= facts.awayGoals();
            for (MatchFacts.Goal g : facts.goals()) {
                if (g.home() == homeScored && g.minute() > 0) {
                    out.add(appeal(picker, crew, facts, g.minute(), homeScored, true));
                    break;
                }
            }
        }
        return out;
    }

    /** FIX-MATCHREV: "" umpires, "_lm" club linesmen, "_ln" neutral linesmen (1965) */
    public static String suffix(MatchOfficials.Crew crew) {
        return crew.neutral() ? "_ln" : crew.linesmen() ? "_lm" : "";
    }

    /** the kick-off line's token for a crew */
    public static String kickoffToken(MatchOfficials.Crew crew) {
        return "referee_kickoff" + suffix(crew);
    }

    private static MatchVoices.Line appeal(MatchVoices.Picker picker, MatchOfficials.Crew crew, MatchFacts facts,
            int minute, boolean attackersHome, boolean stood) {
        Official appealing = crew.umpireOf(!attackersHome);
        String defenders = attackersHome ? facts.away() : facts.home();
        String attackers = attackersHome ? facts.home() : facts.away();
        return new MatchVoices.Line(minute, MatchVoices.Voice.REFEREE,
                attackersHome ? MatchVoices.Side.HOME : MatchVoices.Side.AWAY,
                picker.pick((stood ? "referee_appeal_stood" : "referee_appeal_denied") + suffix(crew),
                        minute, appealing.surname(),
                        defenders, crew.referee().surname(), attackers),
                true);
    }

    /**
     * The feed with the referee's lines in it: each after the lines already at its minute (the voices are in minute
     * order).
     */
    public static List<MatchVoices.Line> merge(List<MatchVoices.Line> voices, List<MatchVoices.Line> referee) {
        List<MatchVoices.Line> out = new ArrayList<>(voices != null ? voices : List.of());
        for (MatchVoices.Line l : referee) {
            int at = out.size();
            for (int i = 0; i < out.size(); i++) {
                if (out.get(i).minute() > l.minute()) {
                    at = i;
                    break;
                }
            }
            out.add(at, l);
        }
        return out;
    }

    /**
     * The report's sentence on the officials: who refereed and who stood for each club; when the report told of a
     * disputed goal ({@code disputed} true: it stood; false: the appeal was given; null: none), how the referee ruled.
     */
    public static String reportSentence(MatchOfficials.Crew crew, String home, String away, Boolean disputed,
            Function<String, String> text) {
        // ERA-1891-VIEW: from 1891-92 the referee has charge on the field and the club men run the lines
        String lm = crew.linesmen() ? "_lm" : "";
        String s = crew.neutral()
                ? fill(text.apply("report_officials_ln"), name(crew.referee(), text), name(crew.homeUmpire(), text),
                        name(crew.awayUmpire(), text))
                : fill(text.apply("report_officials" + lm), name(crew.referee(), text),
                        name(crew.homeUmpire(), text), home, name(crew.awayUmpire(), text), away);
        if (disputed != null) {
            s += " " + fill(text.apply((disputed ? "report_referee_stood" : "report_referee_denied") + lm),
                    crew.referee().surname());
        }
        return s;
    }

    /**
     * How the referee ruled on the disputed goal a report tells ({@code reportDisputed}): true it stood, false the
     * appeal was given, null when the report tells none. An instant match's disputed goal always stood (the report's
     * sentence says so); an ECS match's is its first disputed goal (the one its report tells).
     */
    public static Boolean ruling(MatchFacts facts, boolean reportDisputed) {
        if (!reportDisputed) {
            return null;
        }
        if (facts != null && facts.play() != null) {
            for (MatchFacts.Incident i : facts.play().incidents()) {
                if (i.type() == MatchEventType.DISPUTED_GOAL) {
                    return i.detail() == 1;
                }
            }
        }
        return Boolean.TRUE;
    }

    /** the template with its {@code {i}} filled */
    static String fill(String template, Object... args) {
        String result = template;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
