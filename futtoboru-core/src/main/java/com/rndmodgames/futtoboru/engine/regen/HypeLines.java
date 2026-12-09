package com.rndmodgames.futtoboru.engine.regen;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * RG-9 (D75, REGENS.md §5 and P3): the words of hype. Pure line builders over the stored {@link HypeClaim}s, so the
 * paper, the letters of the club's own staff and the man page print the same claim the same way: the voice named, "the
 * next {label}", and where the voice judges a word with its stars (D46, the spread is the voice's own: {@code
 * Hype.stars}), never a number. The wording of a line is picked from a few variants by a hash of the claim (stable, no
 * randomness). The paper prints only the claims everyone can hear (a paper's, the town's talk); the club's own staff
 * speak in a letter and on the man's page.
 */
public final class HypeLines {

    /** what happened to a public claim in the week; the order is the order the paper prefers when it has to choose */
    public enum Event {
        LIVED("lived"), BUST("bust"), RAISED("raised"), GREW("grew"), FADED("faded");

        private final String key;

        Event(String key) {
            this.key = key;
        }

        String key() {
            return key;
        }

        /** the lines of this event carry the claim's size word and stars */
        boolean judges() {
            return this == RAISED || this == GREW;
        }
    }

    /** one line of the paper: the claim, what happened and the words */
    public record Line(HypeClaim claim, Event event, LocalDate date, String text) {
    }

    /** the most claims one number of the paper prints (the paper's own talking-point budget keeps the rest out) */
    public static final int PAPER_LINES = 2;

    private static final int VARIANTS = 2;

    private HypeLines() {
    }

    /** Every language key the lines can use (for the bundle tests). */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>(List.of("hype_voice_talk", "hype_voice_staff", "hype_role_secretary",
                "hype_role_trainer", "hype_role_committee", "hype_role_captain", "hype_role_staff", "hype_page_label",
                "hype_page_line", "hype_page_line_talk", "hype_staff_title", "hype_staff_text"));
        for (int n = 1; n <= 5; n++) {
            keys.add("hype_size_" + n);
        }
        for (String kind : new String[] { HypeClaim.BY_PRESS, HypeClaim.BY_TALK }) {
            for (Event e : Event.values()) {
                for (int v = 1; v <= variants(e); v++) {
                    keys.add(lineKey(e, kind, v));
                }
            }
        }
        for (Event e : Event.values()) { // RG-18: the paper's lines of a lad in no club (a boy at school)
            for (int v = 1; v <= variants(e); v++) {
                keys.add(boyKey(e, v));
            }
        }
        keys.add("hype_boy_place_none");
        return keys;
    }

    private static int variants(Event e) {
        return e.judges() ? VARIANTS : 1;
    }

    private static String lineKey(Event e, String kind, int variant) {
        return "hype_paper_" + e.key() + "_" + (HypeClaim.BY_PRESS.equals(kind) ? "press" : "talk") + "_" + variant;
    }

    /** RG-18: the paper's line of a man in no club: a boy of the youth list, or a lad of the pools */
    private static String boyKey(Event e, int variant) {
        return "hype_paper_" + e.key() + "_boy_" + variant;
    }

    // ------------------------------------------------------------------------------------------------ the paper

    /**
     * The public claims that had a day in the week ({@code from} exclusive to {@code monday} inclusive: Hype runs on the
     * Monday before the paper is made), one line each, the story's endings first, then the newest; at most
     * {@link #PAPER_LINES}. A claim with several events in the week prints its first in the order of {@link Event}.
     *
     * @param paperName the paper printing it: it speaks for the claims of a paper
     */
    public static List<Line> paperLines(SaveGame game, LocalDate from, LocalDate monday, Function<String, String> text,
            Function<HypeClaim, String> paperName, boolean showStars) {
        List<Line> out = new ArrayList<>();
        if (game == null || from == null || monday == null || !Hype.enabled(game)) {
            return out;
        }
        for (HypeClaim c : game.getHypeClaims()) {
            if (c == null || !c.isPublic() || !HypeClaim.NEXT.equals(c.getKind()) || c.getSubject() == null
                    || c.getComparedLabel() == null) {
                continue;
            }
            Event e = eventOf(c, from, monday);
            Player p = e == null ? null : man(game, c.getSubject());
            if (p == null) {
                continue;
            }
            LocalDate when = dateOf(c, e);
            out.add(new Line(c, e, when, line(game, c, e, p, text, paperName.apply(c), showStars)));
        }
        out.sort(Comparator.comparing(Line::event).thenComparing(Line::date, Comparator.reverseOrder())
                .thenComparing(l -> l.claim().getSubject()).thenComparing(l -> String.valueOf(l.claim().getBy())));
        return out.size() > PAPER_LINES ? new ArrayList<>(out.subList(0, PAPER_LINES)) : out;
    }

    /** @return the event of the claim inside the window, null when none */
    static Event eventOf(HypeClaim c, LocalDate from, LocalDate monday) {
        if (c.isSettled() && inWindow(c.getSettledOn(), from, monday)) {
            return Boolean.TRUE.equals(c.getLivedUp()) ? Event.LIVED : Event.BUST;
        }
        if (inWindow(c.getDate(), from, monday)) {
            return Event.RAISED;
        }
        if (inWindow(c.getGrownOn(), from, monday)) {
            return Event.GREW;
        }
        if (inWindow(c.getFadedOn(), from, monday)) {
            return Event.FADED;
        }
        return null;
    }

    private static LocalDate dateOf(HypeClaim c, Event e) {
        switch (e) {
        case LIVED:
        case BUST:
            return c.getSettledOn();
        case RAISED:
            return c.getDate();
        case GREW:
            return c.getGrownOn();
        default:
            return c.getFadedOn();
        }
    }

    private static boolean inWindow(LocalDate d, LocalDate from, LocalDate monday) {
        return d != null && d.isAfter(from) && !d.isAfter(monday);
    }

    /** @return the one line of a public claim's event, in the voice that said it */
    static String line(SaveGame game, HypeClaim c, Event e, Player p, Function<String, String> text, String paperName,
            boolean showStars) {
        boolean press = HypeClaim.BY_PRESS.equals(c.getByKind());
        int variant = 1 + Math.floorMod(stable(c), variants(e));
        Club club = clubOf(game, p);
        // RG-18: the paper's claim about a man in no club reads as the word of a boy at school, from the stored claim
        boolean lad = club == null && press;
        String template = text.apply(lad ? boyKey(e, variant) : lineKey(e, c.getByKind(), variant));
        String size = e.judges() ? sizePhrase(c, text, showStars) : "";
        String place = lad ? placeOf(game, p, text) : club == null ? "" : club.getName();
        return fill(template, press ? paperName : text.apply("hype_voice_talk"), nameOf(p), place,
                c.getComparedLabel(), size);
    }

    /** a hash of the claim that is the same on every run (no identity hash, no randomness) */
    private static int stable(HypeClaim c) {
        int h = 17;
        h = 31 * h + Long.hashCode(c.getSubject());
        h = 31 * h + String.valueOf(c.getBy()).hashCode();
        h = 31 * h + String.valueOf(c.getComparedTo()).hashCode();
        h = 31 * h + (c.getDate() == null ? 0 : Long.hashCode(c.getDate().toEpochDay()));
        return h;
    }

    /** ENGREV-20: a lower-case word met again, capitalised, straight after: "young Young" is a man named Young */
    private static final java.util.regex.Pattern DOUBLED = java.util.regex.Pattern
            .compile("\\b(\\p{Ll}\\p{L}*) (?=(?i:\\1)\\b)(?=\\p{Lu})");

    public static String fill(String template, Object... args) {
        String result = template;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return DOUBLED.matcher(result).replaceAll("");
    }

    // ------------------------------------------------------------------------------------------------ words + stars

    /** @return the claim's size as a word ("a rare prospect") and, when stars show, its stars ("4 stars", "3 to 5 stars") */
    public static String sizePhrase(HypeClaim c, Function<String, String> text, boolean showStars) {
        PerceptionStars.Rating r = Hype.stars(c);
        if (!r.seen()) {
            return "";
        }
        String word = text.apply("hype_size_" + band(r));
        if (!showStars) {
            return word;
        }
        String stars = r.exact() ? fill(text.apply("stars_text_exact"), PerceptionStars.starsText(r.lo()))
                : fill(text.apply("stars_text_range"), PerceptionStars.starsText(r.lo()),
                        PerceptionStars.starsText(r.hi()));
        return fill(text.apply("stars_in_words"), word, stars);
    }

    /** @return the size word's band, 1..5 (the middle of the rating, in whole stars) */
    public static int band(PerceptionStars.Rating r) {
        int halves = (r.lo() + r.hi()) / 2;
        return Math.max(1, Math.min(5, (halves + 1) / 2));
    }

    // ------------------------------------------------------------------------------------------------ own staff, man page

    /**
     * @return the voice of a claim as said: the paper's name, "the town's talk", or "the trainer, Mr Smith" for the
     *         club's own staff
     */
    public static String voice(HypeClaim c, Function<String, String> text, Function<HypeClaim, String> paperName) {
        if (HypeClaim.BY_PRESS.equals(c.getByKind())) {
            return paperName.apply(c);
        }
        if (HypeClaim.BY_TALK.equals(c.getByKind())) {
            return text.apply("hype_voice_talk");
        }
        String role = c.getByRole() == null ? "staff" : c.getByRole();
        String word = text.apply("hype_role_" + role);
        return c.getByName() == null || c.getByName().isBlank() ? word
                : fill(text.apply("hype_voice_staff"), word, c.getByName());
    }

    /** @return "The trainer, Mr Smith, calls him the next W. Goodall." (the man page's line of a live claim) */
    public static String pageLine(HypeClaim c, Function<String, String> text, Function<HypeClaim, String> paperName) {
        if (HypeClaim.BY_TALK.equals(c.getByKind())) {
            return fill(text.apply("hype_page_line_talk"), c.getComparedLabel());
        }
        return fill(text.apply("hype_page_line"), voice(c, text, paperName), c.getComparedLabel());
    }

    /** @return the claims the club's own staff raised on {@code day} about men of their own club, in id order */
    public static List<HypeClaim> staffRaisedOn(SaveGame game, Club club, LocalDate day) {
        List<HypeClaim> out = new ArrayList<>();
        if (game == null || club == null || club.getId() == null || day == null || !Hype.enabled(game)) {
            return out;
        }
        for (HypeClaim c : game.getHypeClaims()) {
            if (c != null && HypeClaim.BY_OWN.equals(c.getByKind()) && HypeClaim.NEXT.equals(c.getKind())
                    && club.getId().equals(c.getClubId()) && day.equals(c.getDate()) && c.getSubject() != null) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(HypeClaim::getSubject));
        return out;
    }

    /** @return the letter title and body of an own-staff claim: the voice named, "the next X", a word and its stars */
    public static String[] staffLetter(SaveGame game, HypeClaim c, Function<String, String> text, boolean showStars) {
        Player p = man(game, c.getSubject());
        if (p == null || c.getComparedLabel() == null) {
            return null;
        }
        String voice = voice(c, text, x -> "");
        return new String[] { fill(text.apply("hype_staff_title"), voice, nameOf(p)),
                fill(text.apply("hype_staff_text"), voice, nameOf(p), c.getComparedLabel(),
                        sizePhrase(c, text, showStars)) };
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** @return the paper that speaks for a claim: the first paper of the claim's country ({@code paper:<country>}) */
    public static String paperName(Press press, HypeClaim c) {
        String by = c.getBy();
        String country = by != null && by.startsWith("paper:") ? by.substring("paper:".length()) : null;
        Press p = press == null ? Press.none() : press;
        Press local = "world".equals(country) ? p : p.forCountry(country);
        return local.all().get(0).name();
    }

    static String nameOf(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return "";
        }
        return person.getLastname() != null && !person.getLastname().isBlank() ? person.getLastname() : person.getName();
    }

    private static Player man(SaveGame game, Long id) {
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && p.getId().equals(id)) {
                    return p;
                }
            }
        }
        for (Boy b : game.getBoys()) { // RG-18: a boy of the youth list
            if (b != null && b.getPlayer() != null && b.getPlayer().getId() != null && b.getPlayer().getId().equals(id)) {
                return b.getPlayer();
            }
        }
        return id == null ? null : Shortlists.men(game).get(id); // a boy turned candidate, or a free man
    }

    /** RG-18: where the lad lives as words ("Lancashire"), from his youth record; a general word once he is in the pools */
    private static String placeOf(SaveGame game, Player p, Function<String, String> text) {
        for (Boy b : game.getBoys()) {
            if (b != null && b.getPlayer() == p) {
                return area(b.getHomeArea());
            }
        }
        return text.apply("hype_boy_place_none");
    }

    /** "england-other" as "England other": an area id as words */
    static String area(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        String s = id.replace('-', ' ').replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static Club clubOf(SaveGame game, Player man) {
        for (Club club : game.getAllClubs()) {
            if (club.getPlayers().contains(man)) {
                return club;
            }
        }
        return null;
    }
}
