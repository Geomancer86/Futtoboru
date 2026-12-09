package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LG-1892g: the annual meetings a save has held, read for History and the weekly paper (headless): per league and
 * season, ballot one (places, who was elected, who was not, with the votes) and, when the meeting also formed a Second
 * Division, ballot two. The save's own {@link ReElection} records only (D17); nothing is decided here.
 */
public final class MeetingReport {

    /** One ballot: the chairs, the clubs elected (most votes first) and the candidates left out, each with its votes. */
    public record Ballot(int places, List<String> elected, List<String> left) {
    }

    /** One held meeting; {@code two} is null when it filled no Second Division. */
    public record Meeting(League league, String season, int startYear, LocalDate held, Ballot one, Ballot two,
            String excused) {
    }

    private MeetingReport() {
    }

    /** @return every held meeting of the game's leagues, newest season first, then the league's order */
    public static List<Meeting> held(SaveGame game) {
        List<Meeting> out = new ArrayList<>();
        for (League league : Leagues.all(game)) {
            if (league.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getReElection() != null && e.getReElection().isHeld() && e.getStartDate() != null) {
                    out.add(of(game, league, e));
                }
            }
        }
        out.sort((a, b) -> Integer.compare(b.startYear(), a.startYear()));
        return out;
    }

    /** @return the meeting of one edition's vote */
    public static Meeting of(SaveGame game, League league, CompetitionEdition edition) {
        ReElection v = edition.getReElection();
        List<Long> candidates = v.candidates();
        Ballot one = ballot(game, v.getPlaces() != null ? v.getPlaces() : 0, candidates, v.getVotes(),
                v.getElectedIds());
        Ballot two = v.hasSecondBallot() && !v.getSecondCandidateIds().isEmpty()
                ? ballot(game, v.getSecondPlaces() != null ? v.getSecondPlaces() : 0, v.getSecondCandidateIds(),
                        v.getSecondVotes(), v.getSecondElectedIds())
                : null;
        int year = edition.getStartDate().getYear();
        Club excused = v.getCupHolderExcusedId() != null ? game.getClubById(v.getCupHolderExcusedId()) : null;
        return new Meeting(league, Season.label(year), year,
                v.getMeeting() != null ? v.getMeeting().toLocalDate() : null, one, two,
                excused != null ? excused.getName() : null);
    }

    private static Ballot ballot(SaveGame game, int places, List<Long> candidates, List<Integer> votes,
            List<Long> elected) {
        List<String> in = new ArrayList<>();
        for (Long id : elected) {
            in.add(withVotes(game, id, candidates, votes));
        }
        List<String> left = new ArrayList<>();
        for (Long id : candidates) {
            if (!elected.contains(id)) {
                left.add(withVotes(game, id, candidates, votes));
            }
        }
        return new Ballot(places, in, left);
    }

    private static String withVotes(SaveGame game, Long id, List<Long> candidates, List<Integer> votes) {
        Club c = game.getClubById(id);
        String name = c != null && c.getName() != null ? c.getName() : String.valueOf(id);
        int i = candidates.indexOf(id);
        return i >= 0 && i < votes.size() ? name + " (" + votes.get(i) + ")" : name;
    }
}
