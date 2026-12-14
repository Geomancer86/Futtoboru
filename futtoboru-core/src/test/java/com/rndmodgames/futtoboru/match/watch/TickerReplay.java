package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.system.SaveGame;

/** REV-1888-B (test support): a played ECS match's ticker as the watch screen prints it, at each level, as text. */
public final class TickerReplay {

    private TickerReplay() {
    }

    /**
     * ENG65C-08: the match's kind as the review reads it: FRIENDLY, LEAGUE or CUP, and CONTINENTAL (or another
     * non-domestic kind) after it; the competition kind alone read DOMESTIC for every league, cup and friendly
     */
    public static String label(Match match) {
        Integer t = match.getMatchType();
        String type = t == null ? "?" : t == Match.FRIENDLY_MATCH ? "FRIENDLY" : t == Match.LEAGUE_MATCH ? "LEAGUE"
                : t == Match.CUP_MATCH ? "CUP" : "TYPE" + t;
        return match.getCompetitionKind() == com.rndmodgames.futtoboru.data.CompetitionKind.DOMESTIC ? type
                : type + " " + match.getCompetitionKind();
    }

    public static String dump(SaveGame game, Match match) {
        Club home = game.getClubById(match.getHomeClubId());
        Club away = game.getClubById(match.getAwayClubId());
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(match.getMatchDateTime()).append(' ').append(home.getName()).append(' ')
                .append(match.getHomeGoals()).append('-').append(match.getAwayGoals()).append(' ')
                .append(away.getName()).append(" | comp ").append(label(match)).append(" att ")
                .append(match.getAttendance()).append('\n');
        MatchEventLog log = MatchEvents.of(match);
        if (log == null) {
            return sb.append("(no event log)\n").toString();
        }
        MatchOfficials.Crew crew = MatchOfficials.of(game, match, home, away);
        sb.append("officials ").append(crew.referee().surname()).append('/').append(crew.homeUmpire().surname())
                .append('/').append(crew.awayUmpire().surname()).append(" linesmen=").append(crew.linesmen())
                .append(" neutral=").append(crew.neutral()).append(" events=").append(log.size()).append('\n');
        for (MatchEventLevel level : MatchEventLevel.values()) {
            MatchTickerText text = new MatchTickerText(home.getName(), away.getName(),
                    ref -> MatchEvents.surname(game, match, ref));
            text.setLevel(level);
            text.ground(log.surface(), log.wetness());
            text.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
            text.linesmen(crew.linesmen());
            text.neutral(crew.neutral());
            java.util.Deque<MatchWatchView.Printed> printed = new java.util.ArrayDeque<>();
            for (MatchEvent e : log.events()) {
                if (text.speaks(e)) {
                    printed.addFirst(new MatchWatchView.Printed(e, null));
                }
            }
            sb.append("-- ").append(level).append('\n');
            java.util.List<MatchWatchView.TickerRow> rows = MatchWatchView.rows(printed, text);
            for (int i = rows.size() - 1; i >= 0; i--) {
                sb.append(rows.get(i).minute()).append(' ').append(rows.get(i).text()).append('\n');
            }
        }
        return sb.toString();
    }
}
