package com.rndmodgames.futtoboru.engine.messages;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LINK-ALL-01 (producer decision 8, 10 Dec): the names in a letter's text are links because the letter builder said so
 * when it wrote them, never because a name was matched afterwards. A builder wraps an entity where it puts its name
 * into the text ({@code format("...", LetterTokens.club(c))}), then sets the text with {@link #set} (or adds to it with
 * {@link #append}); that strips the markers, stores the plain text on the message and records the spans as
 * {@code start:end:kind:id}. Every other reader still sees plain text ({@code getPlainTextMessage}); a letter without
 * spans (an old save, or a builder not converted yet) renders as plain text. Spans resolve against the game; one that
 * no longer resolves stays plain.
 */
public final class LetterTokens {

    private static final char OPEN = '\u0001';
    private static final char SEP = '\u001F';
    private static final char CLOSE = '\u0002';

    private static final String PLAYER = "P";
    private static final String CLUB = "C";
    private static final String PERSON = "N";
    private static final String LEAGUE = "L";
    private static final String CUP = "K";
    private static final String BODY = "A";
    private static final String COUNTRY = "Y";

    private LetterTokens() {
    }

    /** what a span points at: exactly one field is set */
    public record Target(Player player, Club club, Person person, League league, Competition cup, Authority body,
            Country country) {
        public Target(Player player, Club club, Person person, League league, Competition cup, Authority body) {
            this(player, club, person, league, cup, body, null);
        }
    }

    /** a resolved span of the text: {@code [start, end)} */
    public record Span(int start, int end, Target target) {
    }

    // ------------------------------------------------------------------------------------------- writing tokens

    public static String player(Player p, String shown) {
        return token(PLAYER, p != null ? p.getId() : null, shown);
    }

    public static String club(Club c) {
        return club(c, c != null ? c.getName() : null);
    }

    public static String club(Club c, String shown) {
        return token(CLUB, c != null ? c.getId() : null, shown);
    }

    public static String person(Person p, String shown) {
        return token(PERSON, p != null ? p.getId() : null, shown);
    }

    public static String league(League l, String shown) {
        return token(LEAGUE, l != null ? l.getId() : null, shown);
    }

    public static String cup(Competition c, String shown) {
        return token(CUP, c != null ? c.getId() : null, shown);
    }

    public static String authority(Authority a, String shown) {
        return token(BODY, a != null ? a.getDataId() : null, shown);
    }

    /** LINK-ALL-02: a country named in a letter (opens the country page); a country without a data id stays plain */
    public static String country(Country c, String shown) {
        return token(COUNTRY, c != null ? c.getDataId() : null, shown);
    }

    private static String token(String kind, Object id, String shown) {
        if (id == null) {
            return plain(shown);
        }
        return OPEN + kind + ":" + id + SEP + plain(shown) + CLOSE;
    }

    private static String plain(String s) {
        if (s == null) {
            return "";
        }
        return s.replace(String.valueOf(OPEN), "").replace(String.valueOf(SEP), "").replace(String.valueOf(CLOSE), "");
    }

    // ------------------------------------------------------------------------------------------- setting the text

    /**
     * NAT66C-ROOT: trims whitespace at both ends of letter text but never a link marker. {@code String.trim()} drops every
     * char up to U+0020, which includes the leading U+0001 of a token, so the letter then showed raw "P:713171Name".
     * Use this (or {@code strip()}) for every letter body; a guard test bans {@code .trim()} on letter text.
     */
    public static String tidy(String marked) {
        if (marked == null) {
            return "";
        }
        int a = 0;
        int b = marked.length();
        while (a < b && isBlank(marked.charAt(a))) {
            a++;
        }
        while (b > a && isBlank(marked.charAt(b - 1))) {
            b--;
        }
        return marked.substring(a, b);
    }

    private static boolean isBlank(char c) {
        return c != OPEN && c != CLOSE && (c <= ' ' || Character.isWhitespace(c)) && c != SEP;
    }

    /** the text without its markers (for a title or a log line that cannot link) */
    public static String strip(String marked) {
        return marked == null ? "" : parse(marked, new ArrayList<>(), 0);
    }

    /** replaces the letter's text with {@code marked}, recording its spans; returns the letter */
    public static Message set(Message m, String marked) {
        List<String> spans = new ArrayList<>();
        m.setPlainTextMessage(parse(marked == null ? "" : marked, spans, 0));
        m.setTextLinks(spans.isEmpty() ? null : spans);
        return m;
    }

    /** adds {@code marked} to the end of the letter's text, keeping the spans already there; returns the letter */
    public static Message append(Message m, String marked) {
        String old = m.getPlainTextMessage() == null ? "" : m.getPlainTextMessage();
        List<String> spans = m.getTextLinks() == null ? new ArrayList<>() : new ArrayList<>(m.getTextLinks());
        String added = parse(marked == null ? "" : marked, spans, old.length());
        m.setPlainTextMessage(old + added);
        m.setTextLinks(spans.isEmpty() ? null : spans);
        return m;
    }

    private static String parse(String marked, List<String> spans, int offset) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < marked.length()) {
            char c = marked.charAt(i);
            int close = c == OPEN ? marked.indexOf(CLOSE, i) : -1;
            int sep = close > 0 ? marked.indexOf(SEP, i) : -1;
            if (c != OPEN || close < 0 || sep < 0 || sep > close) {
                if (c != OPEN && c != CLOSE && c != SEP) {
                    out.append(c);
                }
                i++;
                continue;
            }
            String ref = marked.substring(i + 1, sep);
            String shown = marked.substring(sep + 1, close);
            if (!shown.isEmpty()) {
                spans.add((offset + out.length()) + ":" + (offset + out.length() + shown.length()) + ":" + ref);
            }
            out.append(shown);
            i = close + 1;
        }
        return out.toString();
    }

    // ------------------------------------------------------------------------------------------ reading them back

    /** @return the letter's spans that resolve in {@code game}, in text order; empty for a letter without any */
    public static List<Span> resolve(SaveGame game, Message m) {
        List<Span> out = new ArrayList<>();
        if (game == null || m == null || m.getTextLinks() == null || m.getPlainTextMessage() == null) {
            return out;
        }
        int len = m.getPlainTextMessage().length();
        for (String s : m.getTextLinks()) {
            String[] p = s == null ? new String[0] : s.split(":", 4);
            if (p.length < 4) {
                continue;
            }
            try {
                int start = Integer.parseInt(p[0]);
                int end = Integer.parseInt(p[1]);
                Target t = target(game, p[2], p[3]);
                if (t != null && start >= 0 && end > start && end <= len) {
                    out.add(new Span(start, end, t));
                }
            } catch (NumberFormatException e) {
                // a damaged span stays plain text
            }
        }
        out.sort((a, b) -> Integer.compare(a.start(), b.start()));
        return out;
    }

    private static Target target(SaveGame game, String kind, String id) {
        if (BODY.equals(kind)) {
            Authority a = Mentions.authorityOf(game, id);
            return a == null ? null : new Target(null, null, null, null, null, a);
        }
        if (COUNTRY.equals(kind)) {
            DatabaseLoader db = DatabaseLoader.getInstance();
            Country c = db != null ? db.getCountryByDataId(id) : null;
            return c == null ? null : new Target(null, null, null, null, null, null, c);
        }
        long n = Long.parseLong(id);
        switch (kind) {
        case PLAYER:
            Player p = Registrations.findMan(game, n);
            return p == null ? null : new Target(p, null, null, null, null, null);
        case CLUB:
            Club c = game.getClubById(n);
            return c == null ? null : new Target(null, c, null, null, null, null);
        case PERSON:
            if (game.getAllPersons() != null) {
                for (Person x : game.getAllPersons()) {
                    if (x != null && x.getId() != null && x.getId() == n) {
                        return new Target(null, null, x, null, null, null);
                    }
                }
            }
            return null;
        case LEAGUE:
            for (League l : Leagues.all(game)) {
                if (l != null && l.getId() != null && l.getId() == n) {
                    return new Target(null, null, null, l, null, null);
                }
            }
            return null;
        case CUP:
            if (game.getAllCups() != null) {
                for (Competition x : game.getAllCups()) {
                    if (x != null && x.getId() != null && x.getId() == n) {
                        return new Target(null, null, null, null, x, null);
                    }
                }
            }
            return null;
        default:
            return null;
        }
    }
}
