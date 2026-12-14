package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-14a (D88): what the national desk shows on a day, read from the game (no draw, no change): the player's side and
 * since when, his standing with it (the NAT-13 manager state of his side), the side's coming fixtures, the men called
 * up for the next one with their clubs, and the side's last results from the {@link NationalRecord}. Null when he holds
 * no national post. FIX-NATARG-A: before the letters go (a week ahead), {@code squad} is the provisional one, the men
 * the call-up would send if it went today ({@code provisional} true), so the desk never sits at "0 called up".
 */
public record NationalDesk(String country, LocalDate since, int confidence, int played, List<CallUps.Fixture> fixtures,
        CallUps.Fixture next, List<Man> squad, List<NationalRecord.Entry> results, boolean provisional) {

    /** Fixtures shown ahead. */
    public static final int FIXTURES = 5;
    /** Results shown, newest first. */
    public static final int RESULTS = 10;

    /** One man called up: his player and club. */
    public record Man(Player player, Club club) {
    }

    /** NAT66C-06: days ahead the desk looks for the next open friendly window. */
    public static final int WINDOW_LOOKAHEAD_DAYS = 400;

    /**
     * NAT66C-06: the first day from {@code day} on which a friendly or tour window of the player's body is open
     * (dated {@code windows.json} rows), or null with no post, no data or no window within the lookahead.
     */
    public static LocalDate nextWindow(SaveGame game, LocalDate day) {
        String mine = NationalJob.country(game);
        AwayWindows w = AwayWindows.current();
        if (mine == null || day == null || w.national() == null) {
            return null;
        }
        for (int i = CallUps.NOTICE_DAYS; i <= WINDOW_LOOKAHEAD_DAYS; i++) { // NATARG-15: the Arrange card's rule
            LocalDate d = day.plusDays(i);
            if (NationalFriendlies.offerable(game, w, mine, d)) {
                return d;
            }
        }
        return null;
    }

    /**
     * NAT66C-06: the day a window opens when it opens before the first fixture the desk lists (or none is listed),
     * else null: the desk then says "no fixture set yet; window opens ..." instead of showing only a far fixture.
     */
    public LocalDate windowBeforeFixtures(SaveGame game, LocalDate day) {
        LocalDate open = nextWindow(game, day);
        if (open == null) {
            return null;
        }
        return next == null || open.isBefore(next.date()) ? open : null;
    }

    /** NAT66C-06: the desk's words for a window found by {@link #windowBeforeFixtures} (open today, or opening on its day). */
    public static String windowLine(LocalDate window, LocalDate day) {
        return !window.isAfter(day.plusDays(CallUps.NOTICE_DAYS)) ? com.rndmodgames.localization.LanguageModLoader.getValue("nat66c_window_open_now")
                : com.rndmodgames.localization.LanguageModLoader.format("nat66c_no_fixture_window",
                        com.rndmodgames.localization.GameFormat.mediumDate(window));
    }

    /** @return the desk of the player's side on {@code day}, or null when he holds no national post */
    public static NationalDesk of(SaveGame game, LocalDate day) {
        return of(game, day, day == null ? List.of() : CallUps.withAi(game, day, CallUps.current()));
    }

    /** As above, with the fixtures given (tests). */
    public static NationalDesk of(SaveGame game, LocalDate day, List<CallUps.Fixture> allFixtures) {
        String country = NationalJob.country(game);
        if (country == null || day == null) {
            return null;
        }
        NationalPost held = game.getNationalPost();
        NationalManagers.Post post = NationalManagers.post(game, country);
        List<CallUps.Fixture> fixtures = new ArrayList<>();
        for (CallUps.Fixture f : allFixtures) {
            if ((country.equals(f.home()) || country.equals(f.away())) && !f.date().isBefore(day)
                    && (f.id() == null || !NationalRecord.has(game, f.id()))) {
                fixtures.add(f);
            }
        }
        fixtures.sort(Comparator.comparing(CallUps.Fixture::date));
        List<CallUps.Fixture> shown = new ArrayList<>(fixtures.subList(0, Math.min(FIXTURES, fixtures.size())));
        CallUps.Fixture next = shown.isEmpty() ? null : shown.get(0);
        List<Man> squad = new ArrayList<>();
        if (next != null && next.id() != null) {
            for (Club club : NationalCapped.uniqueClubs(game, day)) {
                if (club == null || club.getPlayers() == null) {
                    continue;
                }
                for (Player p : club.getPlayers()) {
                    if (p != null && p.isCalledFor(next.id())
                            && country.equals(NationalSelection.nationality(p))) {
                        squad.add(new Man(p, club));
                    }
                }
            }
            squad.sort(Comparator.comparing((Man m) -> m.player().getId() == null ? Long.MAX_VALUE : m.player().getId()));
        }
        boolean provisional = false;
        if (next != null && squad.isEmpty()) {
            List<Club> pool = CallUps.withMen(game, NationalCapped.uniqueClubs(game, day));
            for (CallUps.Pick pick : NationalPool.picks(game, pool, next, country, CallUps.national(), null)) {
                squad.add(new Man(pick.player(), pick.club()));
            }
            provisional = !squad.isEmpty();
        }
        List<NationalRecord.Entry> results = new ArrayList<>();
        List<NationalRecord.Entry> all = NationalRecord.all(game);
        for (int i = all.size() - 1; i >= 0 && results.size() < RESULTS; i--) {
            NationalRecord.Entry e = all.get(i);
            if (country.equals(e.home()) || country.equals(e.away())) {
                results.add(e);
            }
        }
        return new NationalDesk(country, held.since(), post == null ? NationalManagers.START_CONFIDENCE : post.confidence(),
                post == null ? 0 : post.played(), shown, next, squad, results, provisional);
    }

    /** @return the side's goals in {@code e}, then the other side's */
    public int[] score(NationalRecord.Entry e) {
        return country.equals(e.home()) ? new int[] { e.homeGoals(), e.awayGoals() }
                : new int[] { e.awayGoals(), e.homeGoals() };
    }

    /** @return the other side of a fixture or result */
    public String opponent(String home, String away) {
        return country.equals(home) ? away : home;
    }

    /** @return the confidence band 1..5 (the words and stars of the desk, D46) */
    public int confidenceBand() {
        return confidence < 20 ? 1 : confidence < 40 ? 2 : confidence < 60 ? 3 : confidence < 80 ? 4 : 5;
    }
}
