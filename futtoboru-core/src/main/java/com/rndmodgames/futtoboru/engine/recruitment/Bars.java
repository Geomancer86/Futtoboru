package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-03: the bars on a man ({@link Person#getBars()}), read by every check that used the single SFA flag, with the
 * why line a screen shows. Same for the player's club and AI clubs (D31): the bar is on the man, not the club.
 * An old save's {@code sfaBanned} becomes one SFA bar on load ({@link #migrate(SaveGame)}); until then the flag still
 * counts, so nothing reads differently.
 */
public final class Bars {

    /** bundle key prefixes of the why line parts */
    static final String BODY_KEY = "trf03_body_";
    static final String KIND_KEY = "trf03_kind_";
    static final String REASON_KEY = "trf03_reason_";

    private Bars() {
    }

    /** @return the bars on him, oldest first (never null, never made on a man without any) */
    public static List<PersonBar> of(Player p) {
        Person person = p != null ? p.getPerson() : null;
        return person != null && person.hasBars() ? person.getBars() : List.of();
    }

    /**
     * @return the bars standing on {@code day}, oldest first; an SFA bar stands only while the SFA's ban on
     *         professionals does ({@link Registrations#scottishBan}: to 1893)
     */
    public static List<PersonBar> inForce(Player p, LocalDate day) {
        List<PersonBar> out = new ArrayList<>();
        for (PersonBar b : of(p)) {
            if (standing(b, day)) {
                out.add(b);
            }
        }
        return out;
    }

    /** @return the SFA's bar on him standing on {@code day} (null day: any not lifted), or null */
    public static PersonBar sfa(Player p, LocalDate day) {
        for (PersonBar b : of(p)) {
            if (b.is(PersonBar.KIND_PROFESSIONAL, PersonBar.BODY_SFA) && b.inForce(day)) {
                return b;
            }
        }
        return null;
    }

    /** @return true when the SFA bars him (a bar not lifted, or an old save's flag not yet migrated) */
    public static boolean sfaBarred(Player p) {
        return p != null && (p.legacySfaBanned() || sfa(p, null) != null);
    }

    /** @return true when the SFA's bar on him stands on {@code day} */
    public static boolean sfaBarred(Player p, LocalDate day) {
        return p != null && (p.legacySfaBanned() || sfa(p, day) != null);
    }

    /** SCOT-PRO: the SFA bars him from {@code day} (once: a man already barred keeps his first bar). */
    public static void barBySfa(Player p, LocalDate day) {
        if (p == null || p.getPerson() == null) {
            if (p != null) {
                p.setLegacySfaBanned(true); // no person to carry it: the flag keeps the same answer
            }
            return;
        }
        if (sfa(p, null) == null) {
            p.getPerson().getBars().add(PersonBar.sfa(day));
        }
    }

    /** TRF-03: an old save's single flag becomes one SFA bar of unknown date on his person; idempotent. */
    public static boolean migrate(Player p) {
        if (p == null || !p.legacySfaBanned() || p.getPerson() == null) {
            return false;
        }
        if (sfa(p, null) == null) {
            p.getPerson().getBars().add(PersonBar.sfa(null));
        }
        p.setLegacySfaBanned(false);
        return true;
    }

    /** @return how many men of the game had their old flag turned into a bar */
    public static int migrate(SaveGame game) {
        int n = 0;
        if (game == null) {
            return n;
        }
        if (game.getAllPlayers() != null) {
            for (Player p : game.getAllPlayers()) {
                if (migrate(p)) {
                    n++;
                }
            }
        }
        // a man on a club's books the game list does not hold (an AI club's) is migrated alike (D31)
        for (com.rndmodgames.futtoboru.data.Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (club != null && club.getPlayers() != null) {
                for (Player p : club.getPlayers()) {
                    if (migrate(p)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /**
     * The why line of a bar: who laid it, since when (when known), why, and what it stops ("Barred by the SFA since
     * 3 March 1890: he went south to play as a professional. No Scottish club may engage him and Scotland will not cap
     * him while the ban stands.").
     */
    public static String whyLine(PersonBar b) {
        if (b == null) {
            return null;
        }
        String body = text(BODY_KEY, b.getBody());
        String reason = text(REASON_KEY, b.getReason());
        String stops = text(KIND_KEY, b.getKind() + "_" + b.getBody());
        if (b.getUntil() != null) {
            return LanguageModLoader.format("trf03_why_lifted", body,
                    b.getFrom() != null ? GameFormat.longDate(b.getFrom()) : "?", GameFormat.longDate(b.getUntil()), reason);
        }
        if (b.getFrom() != null) {
            return LanguageModLoader.format("trf03_why_since", body, GameFormat.longDate(b.getFrom()), reason, stops);
        }
        return LanguageModLoader.format("trf03_why", body, reason, stops);
    }

    /** @return the why lines of the bars standing on {@code day}, oldest first */
    public static List<String> whyLines(Player p, LocalDate day) {
        List<String> out = new ArrayList<>();
        for (PersonBar b : inForce(p, day)) {
            out.add(whyLine(b));
        }
        if (out.isEmpty() && p != null && p.legacySfaBanned() && (day == null || Registrations.scottishBan(day))) {
            out.add(whyLine(PersonBar.sfa(null)));
        }
        return out;
    }

    /** @return true when the bar stands on {@code day}, its body's rule included */
    public static boolean standing(PersonBar b, LocalDate day) {
        if (b == null || !b.inForce(day)) {
            return false;
        }
        if (PersonBar.KIND_OUTLAW.equals(b.getKind()) && day != null && !day.isBefore(OutlawLeagues.amnesty())) {
            return false; // TRF-14: the Pact of Lima amnesty lifted every outlaw bar
        }
        return !b.is(PersonBar.KIND_PROFESSIONAL, PersonBar.BODY_SFA) || day == null || Registrations.scottishBan(day);
    }

    private static String text(String prefix, String id) {
        return LanguageModLoader.getValue(prefix + id);
    }
}
