package com.rndmodgames.futtoboru.history;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.HistoryName;
import com.rndmodgames.futtoboru.system.data.HistoryText;

/**
 * G-10: the history facts the club and player screens show (H-05 data), looked up headless so they can be tested:
 * a club's hook, history, season narratives, nicknames, rivals and name history; a person's fan-love tier,
 * nicknames, known-as name and bio. Texts fall back to English. Nothing here touches the UI.
 */
public final class HistoryFacts {

    /** Highest fan-love tier (legend); the labels are the bundle keys {@code fan_tier_0} .. {@code fan_tier_5}. */
    public static final int MAX_TIER = 5;

    private final GameData data;
    private final String lang;
    private final Map<String, Map<String, Integer>> tiersByClub = new HashMap<>();

    /** @param data the loaded game data (may be null: everything is then empty); @param lang text language, e.g. "en" */
    public HistoryFacts(GameData data, String lang) {
        this.data = data;
        this.lang = lang == null ? "en" : lang;
    }

    /** @return the data text language of a bundle language id ({@code sp_SP} is Spanish, everything else English) */
    public static String dataLanguage(String bundleLanguageId) {
        return bundleLanguageId != null && bundleLanguageId.toLowerCase(Locale.ROOT).startsWith("sp") ? "es" : "en";
    }

    /** @return the bundle key of a tier's label, the tier clamped to 0..5 */
    public static String tierKey(int tier) {
        return "fan_tier_" + Math.max(0, Math.min(MAX_TIER, tier));
    }

    /** What the club panel shows; every list may be empty and the strings null. */
    public static final class ClubHistory {
        public final String hook;
        public final List<String> history;
        /** season id to narrative, in file order */
        public final Map<String, String> seasons;
        public final List<HistoryName> nicknames;
        /** canonical ids of the rival clubs */
        public final List<String> rivals;
        public final List<HistoryName> nameHistory;
        /** G-10: how the club began ({@code club_origin} enum: church, cricket, works...), or null */
        public final String origin;

        ClubHistory(String origin, String hook, List<String> history, Map<String, String> seasons, List<HistoryName> nicknames,
                List<String> rivals, List<HistoryName> nameHistory) {
            this.hook = hook;
            this.history = history;
            this.seasons = seasons;
            this.nicknames = nicknames;
            this.rivals = rivals;
            this.nameHistory = nameHistory;
            this.origin = origin;
        }

        public boolean isEmpty() {
            return (hook == null || hook.isEmpty()) && history.isEmpty() && seasons.isEmpty() && nicknames.isEmpty()
                    && rivals.isEmpty() && nameHistory.isEmpty() && origin == null;
        }
    }

    /** What the player screen shows. */
    public static final class PersonHistory {
        /** fan-love tier 0..5 (0 = unknown) */
        public final int tier;
        public final List<HistoryName> nicknames;
        /** the display name where it differs, or null */
        public final String knownAs;
        public final String bio;

        PersonHistory(int tier, List<HistoryName> nicknames, String knownAs, String bio) {
            this.tier = tier;
            this.nicknames = nicknames;
            this.knownAs = knownAs;
            this.bio = bio;
        }

        /** G-10: the same facts with the tier the fans give him now (the runtime meter). */
        public PersonHistory withTier(int tier) {
            return new PersonHistory(Math.max(0, Math.min(MAX_TIER, tier)), nicknames, knownAs, bio);
        }
    }

    /** @return the history of a club by data id (never null), all of it, whatever the date */
    public ClubHistory club(String clubDataId) {
        return club(clubDataId, null);
    }

    /**
     * REV88-02: the history of a club as it stood on a game date: a paragraph, the hook, a season narrative (over at
     * 30 June of its end year), a nickname or a name shows only once its date has passed. A null date shows all.
     */
    public ClubHistory club(String clubDataId, LocalDate asOf) {
        DataRecord rec = data == null || clubDataId == null ? null : data.get(GameData.CLUB, clubDataId);
        if (rec == null) {
            return new ClubHistory(null, null, Collections.<String>emptyList(), Collections.<String, String>emptyMap(),
                    Collections.<HistoryName>emptyList(), Collections.<String>emptyList(),
                    Collections.<HistoryName>emptyList());
        }
        HistoryText t = data.historyText(GameData.CLUB, clubDataId, lang);
        List<String> rivals = new ArrayList<>();
        for (String r : rec.refs("rivals")) {
            String canonical = data.resolve(GameData.CLUB, r);
            if (canonical != null && !rivals.contains(canonical)) {
                rivals.add(canonical);
            }
        }
        List<String> paragraphs = new ArrayList<>();
        Map<String, String> seasons = new java.util.LinkedHashMap<>();
        String hook = t == null ? null : t.getHook();
        if (t != null) {
            for (int i = 0; i < t.getHistory().size(); i++) {
                if (reached(asOf, t.historyFrom(i))) {
                    paragraphs.add(t.getHistory().get(i));
                }
            }
            for (Map.Entry<String, String> s : t.getSeasons().entrySet()) {
                if (reached(asOf, seasonEnd(s.getKey()))) {
                    seasons.put(s.getKey(), s.getValue());
                }
            }
            if (!reached(asOf, t.getHookFrom())) {
                hook = null;
            }
        }
        int year = asOf == null ? 0 : asOf.getYear();
        return new ClubHistory(rec.str("origin"), hook, paragraphs, seasons,
                started(data.nicknames(rec), year), rivals, started(data.nameHistory(rec), year));
    }

    private static boolean reached(LocalDate asOf, LocalDate from) {
        return asOf == null || from == null || !asOf.isBefore(from);
    }

    /** @return 30 June of a season id's end year ({@code 1888-89} gives 1889-06-30), null when it does not parse */
    static LocalDate seasonEnd(String season) {
        try {
            return LocalDate.of(Integer.parseInt(season.substring(0, 4)) + 1, 6, 30);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static List<HistoryName> started(List<HistoryName> names, int year) {
        List<HistoryName> out = new ArrayList<>();
        for (HistoryName n : names) {
            if (year == 0 || n.getFrom() == 0 || n.getFrom() <= year) {
                out.add(n);
            }
        }
        return out;
    }

    /** @return the history of a person by data id (never null); {@code clubDataId} picks the squad for the fan tier */
    public PersonHistory person(String personDataId, String clubDataId) {
        DataRecord rec = data == null || personDataId == null ? null : data.get(GameData.PERSON, personDataId);
        if (rec == null) {
            return new PersonHistory(0, Collections.<HistoryName>emptyList(), null, null);
        }
        HistoryText t = data.historyText(GameData.PERSON, personDataId, lang);
        String knownAs = rec.str("knownAs");
        return new PersonHistory(fanTier(personDataId, clubDataId), data.nicknames(rec),
                knownAs == null || knownAs.isEmpty() ? null : knownAs, t == null ? null : t.getBio());
    }

    /** @return the fan-love tier 0..5 of a person in a club's squad; 0 when the data holds none */
    public int fanTier(String personDataId, String clubDataId) {
        if (data == null || personDataId == null || clubDataId == null) {
            return 0;
        }
        String club = data.resolve(GameData.CLUB, clubDataId);
        String person = data.resolve(GameData.PERSON, personDataId);
        if (club == null || person == null) {
            return 0;
        }
        Map<String, Integer> tiers = tiersByClub.get(club);
        if (tiers == null) {
            tiers = data.squadFanTiers(data.squadOf(club));
            tiersByClub.put(club, tiers);
        }
        Integer tier = tiers.get(person);
        return tier == null ? 0 : Math.max(0, Math.min(MAX_TIER, tier));
    }

    /** @return the bundle key of a club origin's label ({@code club_origin_other} for an unknown value) */
    public static String originKey(String origin) {
        switch (origin == null ? "" : origin) {
        case "church": return "club_origin_church";
        case "cricket": return "club_origin_cricket";
        case "works": return "club_origin_works";
        case "school": return "club_origin_school";
        case "old-boys": return "club_origin_old_boys";
        case "rugby": return "club_origin_rugby";
        case "merger": return "club_origin_merger";
        default: return "club_origin_other";
        }
    }

    /** @return the club's name from the data, or the id when unknown */
    public String clubName(String clubDataId) {
        DataRecord rec = data == null || clubDataId == null ? null : data.get(GameData.CLUB, clubDataId);
        return rec == null ? clubDataId : rec.str("name", clubDataId);
    }

    /** @return "1888-1890", "1888-" (open) or "-1890" for a name's years, "" when none are known */
    public static String years(HistoryName n) {
        if (n.getFrom() == 0 && n.getTo() == 0) {
            return "";
        }
        if (n.getTo() == 0) {
            return n.getFrom() + "-";
        }
        return (n.getFrom() == 0 ? "" : String.valueOf(n.getFrom())) + "-" + n.getTo();
    }
}
