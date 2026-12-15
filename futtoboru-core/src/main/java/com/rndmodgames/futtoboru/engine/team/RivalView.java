package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AI-DOUBT-B (D31): what an AI club can know of a RIVAL's side, the same knowledge the player has. The press and the
 * fixture list make public a man out hurt in a match, a long injury, a suspension or a call-up; a short knock from the
 * training ground, a man gone home or in a retreat, or a registration still pending are the rival's own business. A man
 * sent to watch the rival ({@link OppositionWatch}, the same trip the player books) has seen the eleven and its way of
 * play: then the club reads the rival exact. A club's OWN side is always read exact. Placeholder numbers (D30).
 */
public final class RivalView {

    /** a training-ground injury this many days long or longer is known (a long layoff gets about) (placeholder) */
    public static final int LONG_TERM_DAYS = 21;
    /** a watcher's sight of a side counts for matches this many days either side of the one he was sent for (placeholder) */
    public static final int WATCH_DAYS = 7;

    private RivalView() {
    }

    /** @return true when {@code observer} has a man who watched {@code rival} for a match near {@code when} */
    public static boolean scouted(SaveGame game, Club observer, Club rival, LocalDateTime when) {
        if (game == null || observer == null || rival == null || observer.getId() == null || rival.getId() == null
                || game.getOppositionWatches() == null) {
            return false;
        }
        LocalDateTime day = when != null ? when : game.getGameDate();
        for (OppositionWatchTrip t : game.getOppositionWatches()) {
            if (!observer.getId().equals(t.getClub()) || !rival.getId().equals(t.getOpponent()) || !t.isSeen()) {
                continue;
            }
            Match ours = OppositionWatch.matchOf(observer, t.getForMatch());
            if (day == null || ours == null || ours.getMatchDateTime() == null
                    || Math.abs(java.time.Duration.between(ours.getMatchDateTime(), day).toDays()) <= WATCH_DAYS) {
                return true;
            }
        }
        return false;
    }

    /** @return true when the world knows why {@code p} is not playing (the press, the FA or the fixture list) */
    public static boolean publicAbsence(Player p, Availability.Reason reason) {
        switch (reason) {
            case AVAILABLE:
                return false;
            case INJURED:
                return p.getInjury() != null && (p.getInjury().getMatchId() != null
                        || p.getInjury().getDaysOut() != null && p.getInjury().getDaysOut() >= LONG_TERM_DAYS);
            case AWAY:
            case IN_RETREAT:
            case UNREGISTERED:
                return false;
            default:
                return true;
        }
    }

    /**
     * The rival's men as {@code observer} reads them to be fit: its true fit men plus those whose absence is not
     * public (it does not know they are out). Exact for {@code observer}'s own club, or once a man watched the rival.
     */
    public static List<Player> available(SaveGame game, Club observer, Club rival, LocalDateTime when) {
        if (rival == null || rival.getPlayers() == null || observer == null || sameClub(observer, rival)
                || scouted(game, observer, rival, when)) {
            return TeamSheets.available(rival);
        }
        List<Player> out = new ArrayList<>();
        for (Player p : rival.getPlayers()) {
            if (p == null || p.getId() == null || p.getPerson() == null) {
                continue;
            }
            Availability.Reason r = TeamSheets.reasonOut(p);
            if (!TeamSheets.isAvailable(p) ? !publicAbsence(p, r) : true) {
                out.add(p);
            }
        }
        return out;
    }

    private static boolean sameClub(Club a, Club b) {
        return a == b || a.getId() != null && a.getId().equals(b.getId());
    }
}
