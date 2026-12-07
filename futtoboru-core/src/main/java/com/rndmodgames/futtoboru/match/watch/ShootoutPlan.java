package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.ShootoutScene;

/**
 * ER66-09b: the shoot-out recorded on a match ({@link Match#getShootoutKicks()}, played by
 * {@link PenaltyShootout} on its own stream) as the kicks the watch screen shows: each taker found in his slot among
 * the men on the pitch at the final whistle ({@link PenaltyShootout#onPitch}), against the other side's man in goal.
 * The outcomes are the record's, in its order: nothing is drawn here.
 */
public final class ShootoutPlan {

    private ShootoutPlan() {
    }

    /** True when the match carries a shoot-out to show. */
    public static boolean has(Match match) {
        return match != null && match.getShootoutHome() != null && match.getShootoutAway() != null
                && !PenaltyShootout.decode(match.getShootoutKicks()).isEmpty();
    }

    /** The kicks to show (empty when the match had no shoot-out). */
    public static List<ShootoutScene.Kick> of(Match match, Club home, Club away) {
        List<ShootoutScene.Kick> out = new ArrayList<>();
        if (!has(match)) {
            return out;
        }
        Side[] sides = { new Side(match, home, match.getHomeSheet()), new Side(match, away, match.getAwaySheet()) };
        int[] taken = new int[2];
        for (PenaltyShootout.Kick k : PenaltyShootout.decode(match.getShootoutKicks())) {
            int t = k.home() ? 0 : 1;
            Side side = sides[t];
            int slot = side.slotOf(k.takerId());
            if (slot < 0) {
                slot = side.fallback(taken[t]); // a man the record names but the sheet does not (a stand-in)
            }
            taken[t]++;
            out.add(new ShootoutScene.Kick(k.home() ? Team.HOME : Team.AWAY, slot, sides[1 - t].keeperSlot(),
                    outcome(k.result())));
        }
        return out;
    }

    /** The surname of each kick's taker, in order (null where the man is unknown). */
    public static List<String> takerNames(Match match, Club home, Club away) {
        List<String> out = new ArrayList<>();
        if (!has(match)) {
            return out;
        }
        for (PenaltyShootout.Kick k : PenaltyShootout.decode(match.getShootoutKicks())) {
            out.add(surname(k.home() ? home : away, k.takerId()));
        }
        return out;
    }

    private static String surname(Club club, Long takerId) {
        if (club == null || club.getPlayers() == null || takerId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p == null || p.getPerson() == null || !takerId.equals(p.getPerson().getId())) {
                continue;
            }
            String last = p.getPerson().getLastname();
            if (last != null && !last.isBlank()) {
                return last.trim();
            }
            String first = p.getPerson().getName();
            return first != null && !first.isBlank() ? first.trim() : null;
        }
        return null;
    }

    static ShootoutScene.Outcome outcome(PenaltyKicks.Result r) {
        return switch (r) {
            case SCORED -> ShootoutScene.Outcome.SCORED;
            case SAVED -> ShootoutScene.Outcome.SAVED;
            case MISSED -> ShootoutScene.Outcome.MISSED;
        };
    }

    /** One side's men at the whistle: player ids by slot and the squad to read person ids from. */
    private static final class Side {
        final PenaltyShootout.OnPitch on;
        final Map<Long, Player> squad;
        final TeamSheet sheet;

        Side(Match match, Club club, TeamSheet sheet) {
            TeamSheet s = sheet != null ? sheet : club != null ? club.getTeamSheet() : null;
            this.sheet = s;
            this.squad = TeamSheets.squadById(club);
            // FIX-ET-WATCH: men sent off are gone; for a keeper sent off a man on the pitch is shown in goal
            this.on = PenaltyShootout.withKeeper(
                    PenaltyShootout.onPitch(match, s, club != null ? club.getId() : null), squad);
        }

        /** The slot of the man the record names (a person id, else a player id), -1 when not on the pitch. */
        int slotOf(Long takerId) {
            if (takerId == null) {
                return -1;
            }
            for (int s = 0; s < on.ids().size(); s++) {
                Long id = on.ids().get(s);
                Player p = id != null ? squad.get(id) : null;
                if (takerId.equals(id) && p == null
                        || p != null && (p.getPerson() != null ? takerId.equals(p.getPerson().getId())
                                : takerId.equals(p.getId()))) {
                    return s;
                }
            }
            return -1;
        }

        int keeperSlot() {
            int s = on.slotOf(on.keeper());
            if (s >= 0) {
                return s;
            }
            for (int i = 0; sheet != null && i < TeamShape.SLOTS; i++) {
                if (sheet.position(i) == com.rndmodgames.futtoboru.data.Position.GOALKEEPER) {
                    return i;
                }
            }
            return 0;
        }

        /** The n-th kick of a side with nobody known: the outfield slots from the front, in turn. */
        int fallback(int n) {
            return TeamShape.SLOTS - 1 - n % (TeamShape.SLOTS - 1);
        }
    }
}
