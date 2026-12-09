package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.SquadMove;

/**
 * GD-PACK2: the sourced moves of the start season's squads ({@code moves}) take a man from one club's registration to
 * the other's on the move's date, for every club (the AI's too). At the start the loader already places him by the
 * start date; this carries the later dates. Only the start season's moves: a later season's are reference (D17). Inert
 * while core data has no moves.
 */
public final class SquadMoves {

    private SquadMoves() {
    }

    /** The day's moves, before the day's matches: every move done by today whose man is still at the old club. */
    public static void daily(SaveGame game, LocalDateTime now) {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return;
        }
        apply(game, data.squadMoves(data.startSeason()), now);
    }

    static void apply(SaveGame game, List<SquadMove> moves, LocalDateTime now) {
        for (SquadMove m : moves) {
            if (!m.doneBy(now.toLocalDate())) {
                continue;
            }
            Club from = club(game, m.from());
            Club to = club(game, m.to());
            Player p = from == null ? null : man(from, m.person());
            if (p == null || to == null || man(to, m.person()) != null) {
                continue;
            }
            Registration r = new Registration(p.getId(), to.getId(), ContractCalendar.seasonOf(now.toLocalDate()), now);
            r.setStatus(Registration.APPROVED);
            r.setApproval(now);
            r.setFromClub(from.getId());
            game.getRegistrations().add(r);
            Poaching.move(game, from, to, p, r, now);
        }
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static Player man(Club c, String personDataId) {
        for (Player p : c.getPlayers()) {
            if (p.getPerson() != null && personDataId.equals(p.getPerson().getDataId())) {
                return p;
            }
        }
        return null;
    }
}
