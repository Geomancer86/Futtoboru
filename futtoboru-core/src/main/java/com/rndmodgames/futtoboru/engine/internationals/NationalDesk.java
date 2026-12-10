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
 * no national post.
 */
public record NationalDesk(String country, LocalDate since, int confidence, int played, List<CallUps.Fixture> fixtures,
        CallUps.Fixture next, List<Man> squad, List<NationalRecord.Entry> results) {

    /** Fixtures shown ahead. */
    public static final int FIXTURES = 5;
    /** Results shown, newest first. */
    public static final int RESULTS = 10;

    /** One man called up: his player and club. */
    public record Man(Player player, Club club) {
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
                    if (p != null && next.id().equals(p.getCallUpMatch())
                            && country.equals(NationalSelection.nationality(p))) {
                        squad.add(new Man(p, club));
                    }
                }
            }
            squad.sort(Comparator.comparing((Man m) -> m.player().getId() == null ? Long.MAX_VALUE : m.player().getId()));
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
                post == null ? 0 : post.played(), shown, next, squad, results);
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
