package com.rndmodgames.futtoboru.history;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.HistoryText;

/**
 * U-20b: the main menu's "From the archive" line: one dated sentence from a club's history text (H-05 data), from
 * before the 1888-89 season so it never tells the player what is about to happen. Headless.
 */
public final class ArchiveLine {

    /** the last year a sentence may name (the game starts in the 1888-89 season) */
    static final int LAST_YEAR = 1888;

    /** a sentence longer than this does not fit the menu card */
    static final int MAX_LENGTH = 200;

    private static final Pattern YEAR = Pattern.compile("\\b(1[78]\\d\\d)\\b");
    /** sentence ends: ". " followed by a capital letter or a quote (keeps "F.C." and initials together) */
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+(?=[A-Z\"“])");

    /** words of a sentence about how a League season went (its outcome is the game's to play) */
    private static final Pattern FUTURE = Pattern.compile(
            "(?i)\\b(season|finish(ed|ing)?|champions?|title|relegat\\w*|runners?-up|points|unbeaten|invincible)\\b");

    public final String club;
    public final int year;
    public final String text;

    ArchiveLine(String club, int year, String text) {
        this.club = club;
        this.year = year;
        this.text = text;
    }

    /**
     * @param data the game data (null: no line)
     * @param lang the text language ({@link HistoryFacts#dataLanguage(String)})
     * @param pick any number; the same number picks the same line (the menu passes the launch time)
     * @return a dated sentence, or null when the data holds none
     */
    public static ArchiveLine pick(GameData data, String lang, long pick) {
        List<ArchiveLine> all = candidates(data, lang);
        if (all.isEmpty()) {
            return null;
        }
        return all.get((int) Math.floorMod(pick, (long) all.size()));
    }

    /** every sentence of the club histories that names a year up to {@value #LAST_YEAR} and none after it */
    static List<ArchiveLine> candidates(GameData data, String lang) {
        List<ArchiveLine> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        HistoryFacts facts = new HistoryFacts(data, lang);
        for (DataRecord club : data.all(GameData.CLUB)) {
            HistoryText text = data.historyText(GameData.CLUB, club.id(), lang);
            if (text == null || text.getHistory() == null) {
                continue;
            }
            for (String paragraph : text.getHistory()) {
                for (String sentence : SENTENCE_END.split(paragraph)) {
                    int year = yearOf(sentence);
                    if (year > 0 && sentence.length() <= MAX_LENGTH) {
                        out.add(new ArchiveLine(facts.clubName(club.id()), year, sentence.trim()));
                    }
                }
            }
        }
        return out;
    }

    /** the first year a sentence names, or 0 when it names none or any after {@value #LAST_YEAR} */
    static int yearOf(String sentence) {
        Matcher m = YEAR.matcher(sentence);
        int first = 0;
        while (m.find()) {
            int year = Integer.parseInt(m.group(1));
            if (year > LAST_YEAR) {
                return 0;
            }
            if (first == 0) {
                first = year;
            }
        }
        // "1888-89" names the season being played, and a sentence about how a season went tells the future
        if (sentence.matches("(?s).*\\b1888-\\d\\d.*") || FUTURE.matcher(sentence).find()) {
            return 0;
        }
        return first;
    }
}
