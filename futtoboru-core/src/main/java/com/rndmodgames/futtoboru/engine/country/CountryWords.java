package com.rndmodgames.futtoboru.engine.country;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-15 (Council FUT-05, D80): the local terms of a country in the text of its letters. The table is data: the bundle
 * key {@code country_terms_<country data id>} lists {@code english>local} pairs separated by {@code ;}
 * ({@code transfer>pase;members>socios}); a country with no key reads the English words unchanged. Words only: the
 * table is applied to a letter's title and body when it reaches the player's desk, matched whole-word and
 * case-aware ("Transfer" becomes "Pase"), longest phrase first. Nothing seeded moves.
 */
public final class CountryWords {

    public static final String KEY_PREFIX = "country_terms_";

    private CountryWords() {
    }

    /** @return the text read in the country's words (the text itself when the country has no table) */
    public static String localise(String text, String country) {
        if (text == null || text.isEmpty() || country == null) {
            return text;
        }
        String key = KEY_PREFIX + country;
        if (!LanguageModLoader.hasValue(key)) {
            return text;
        }
        List<String[]> pairs = new ArrayList<>();
        for (String entry : LanguageModLoader.getValue(key).split(";")) {
            String[] p = entry.split(">", 2);
            if (p.length == 2 && !p[0].trim().isEmpty()) {
                pairs.add(new String[] { p[0].trim(), p[1].trim() });
            }
        }
        pairs.sort((a, b) -> b[0].length() - a[0].length());
        String out = text;
        for (String[] p : pairs) {
            Matcher m = Pattern.compile("\\b" + Pattern.quote(p[0]) + "\\b", Pattern.CASE_INSENSITIVE).matcher(out);
            StringBuffer sb = new StringBuffer();
            while (m.find()) {
                String local = p[1];
                if (!local.isEmpty() && Character.isUpperCase(m.group().charAt(0))) {
                    local = Character.toUpperCase(local.charAt(0)) + local.substring(1);
                }
                m.appendReplacement(sb, Matcher.quoteReplacement(local));
            }
            m.appendTail(sb);
            out = sb.toString();
        }
        return out;
    }

    /** reads a letter's title and body in the words of the player's country (a no-op for a country with no table) */
    public static void localise(Message message, SaveGame game) {
        if (message == null || game == null || game.getCurrentClub() == null) {
            return;
        }
        String country = CountryContext.of(game.getCurrentClub());
        message.setTitle(localise(message.getTitle(), country));
        message.setPlainTextMessage(localise(message.getPlainTextMessage(), country));
    }
}
