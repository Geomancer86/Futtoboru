package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT66C-01 (D88): a sourced qualifying group with its own table (a round-robin of the data) that sends its winner to a
 * sourced finals. The group's record names the finals ({@code qualifiesFor}) and the side that holds the place in the
 * finals' data ({@code qualifiesAs}); when the career's group is won by another side, that side takes the place in the
 * career's finals ({@link TournamentState#getPlaces()}). A career with no group of its own (begun after it ended) keeps
 * the finals as the data has them. The group's matches dated before the career first met it are history: they stand at
 * the fixture's sourced {@code score} (D17: never read for a match still to play). NAT66C-01b: when the group's record
 * gives a {@code playOffDate}, leaders level on points meet once more on that day at {@code playOffVenue}, on neutral
 * ground, with extra time and lots; the match exists only in a career whose table ended so. No tournament, country or year is
 * named here (D80).
 */
public final class QualifyingGroups {

    /** Engine id of a match that was played before the career met the edition: its sourced score. */
    static final String HISTORY = "history";

    private QualifyingGroups() {
    }

    /** Puts the sourced scores of {@code competition}'s matches dated before {@code day} in a state just opened. */
    static void history(GameData data, String competition, TournamentState state, LocalDate day) {
        for (DataRecord r : data.records("tournament_fixture", null)) {
            String score = r.str("score");
            if (score == null || !competition.equals(r.str("competition")) || state.match(r.str("id")) != null
                    || !LocalDate.parse(r.str("date")).isBefore(day)) {
                continue;
            }
            String[] goals = score.split("-");
            int h = Integer.parseInt(goals[0].trim());
            int a = Integer.parseInt(goals[1].trim());
            state.getPlayed().add(new TournamentState.Match(r.str("id"), r.str("home"), r.str("away"), h, a, h, a, false,
                    false, false, h > a ? r.str("home") : a > h ? r.str("away") : null, HISTORY));
        }
    }

    /** Gives the winner of every finished group its place in the finals it leads to, until the finals open. */
    static void settle(SaveGame game, GameData data, LocalDate day, long seed) {
        for (DataRecord r : data.records("international_competition", null)) {
            String finals = r.str("qualifiesFor");
            String seat = r.str("qualifiesAs");
            TournamentState group = finals == null || seat == null ? null : TournamentState.find(game, r.str("id"));
            if (group == null || group.isSeededModel()) {
                continue;
            }
            Tournament.Result table = Tournament.fromState(data, r.str("id"), group, seed);
            TournamentState place = TournamentState.find(game, finals);
            Tournament.Result cup = Tournament.fromState(data, finals, place, seed);
            if (table == null || cup == null || !table.complete() || !day.isBefore(cup.opens())
                    || place != null && (place.isSeededModel() || place.getPlaces().contains(seat))) {
                continue;
            }
            String winner = winner(table, seed);
            if (winner == null || cup.sides().contains(winner)) {
                continue; // the data's own side won the group
            }
            TournamentState s = TournamentState.ensure(game, finals, false);
            s.getPlaces().add(seat);
            s.getPlaces().add(winner);
        }
    }

    /** The winner of a finished group; sides still level under its rules are parted by lots (placeholder, D30). */
    private static String winner(Tournament.Result group, long seed) {
        List<String> top = RoundRobinTable.of(group, group.closes().plusDays(1)).champions();
        return top.isEmpty() ? null
                : top.get((int) Math.floorMod(Tournament.mix(seed, "group:" + group.competition()), (long) top.size()));
    }

    /** {@code fixtures} with every place the career's qualifying gave to another side taken by that side. */
    static List<Tournament.Fixture> placed(List<Tournament.Fixture> fixtures, TournamentState state) {
        if (state == null || state.getPlaces().isEmpty()) {
            return fixtures;
        }
        List<Tournament.Fixture> out = new ArrayList<>();
        for (Tournament.Fixture f : fixtures) {
            out.add(f.home() == null || f.away() == null ? f
                    : new Tournament.Fixture(f.id(), f.competition(), f.stage(), f.group(), f.date(),
                            side(f.home(), state), side(f.away(), state), f.homeSlot(), f.awaySlot(), f.venue()));
        }
        return out;
    }

    /** {@code fixtures} plus the leaders' play-off when every match of the group is played and they are level on points. */
    static List<Tournament.Fixture> withPlayOff(GameData data, String competition, List<Tournament.Fixture> fixtures,
            TournamentState state) {
        DataRecord r = state == null || competition == null || fixtures.isEmpty() ? null : rule(data, competition);
        if (r == null) {
            return fixtures;
        }
        List<Tournament.Played> played = new ArrayList<>();
        for (Tournament.Fixture f : fixtures) {
            TournamentState.Match m = state.match(f.id());
            if (m == null) {
                return fixtures;
            }
            played.add(m.toPlayed(f));
        }
        Tournament.Result group = new Tournament.Result(Map.of(), played, null, null, null, competition,
                Tournament.meta(data, competition), fixtures);
        List<RoundRobinTable.Line> table = RoundRobinTable.of(group, group.closes().plusDays(1)).lines();
        if (table.size() < 2 || table.get(0).row().points() != table.get(1).row().points()) {
            return fixtures;
        }
        List<Tournament.Fixture> out = new ArrayList<>(fixtures);
        out.add(new Tournament.Fixture(competition + "-playoff", competition, Tournament.GROUP_PLAY_OFF, null,
                LocalDate.parse(r.str("playOffDate")), table.get(0).row().country(), table.get(1).row().country(), null,
                null, r.str("playOffVenue", "")));
        return out;
    }

    /** True when the rules of {@code competition} send leaders level on points to a play-off. */
    public static boolean decidesByPlayOff(GameData data, String competition) {
        return data != null && rule(data, competition) != null;
    }

    private static DataRecord rule(GameData data, String competition) {
        for (DataRecord r : data.records("international_competition", null)) {
            if (competition.equals(r.str("id"))) {
                return r.str("playOffDate") == null ? null : r;
            }
        }
        return null;
    }

    /** The play-offs of this career on or after {@code day}, as internationals: men are called up for them as for any. */
    static List<CallUps.Fixture> playOffs(SaveGame game, LocalDate day) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db == null ? null : db.getGameData();
        List<CallUps.Fixture> out = new ArrayList<>();
        if (game == null || day == null || data == null) {
            return out;
        }
        for (DataRecord r : data.records("international_competition", null)) {
            if (r.str("playOffDate") == null || LocalDate.parse(r.str("playOffDate")).isBefore(day)) {
                continue;
            }
            TournamentState state = TournamentState.find(game, r.str("id"));
            if (state == null || state.isSeededModel()) {
                continue;
            }
            for (Tournament.Fixture f : Tournament.fixtures(data, r.str("id"), state, 0L)) {
                if (Tournament.GROUP_PLAY_OFF.equals(f.stage())) {
                    out.add(TournamentPlay.call(f, f.home(), f.away()));
                }
            }
        }
        return out;
    }

    private static String side(String named, TournamentState state) {
        List<String> p = state.getPlaces();
        for (int i = 0; i + 1 < p.size(); i += 2) {
            if (p.get(i).equals(named)) {
                return p.get(i + 1);
            }
        }
        return named;
    }
}
