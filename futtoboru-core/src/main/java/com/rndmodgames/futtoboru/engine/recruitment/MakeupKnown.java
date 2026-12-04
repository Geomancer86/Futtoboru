package com.rndmodgames.futtoboru.engine.recruitment;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Knowledge;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * VH-3a: whether the player's club's judges have seen enough of a man to put a word on his constitution and temper
 * ("a hardy man", "quick-tempered"; never a number). A man of the club is known after he has played
 * {@link #ENOUGH_MINUTES} of its matches (the trainer and the secretary go to every one); another club's man when the
 * trainer or the secretary has watched him that long (the exposure of {@link Perception}). Placeholder (D30).
 */
public final class MakeupKnown {

    /** placeholder (D30): two matches */
    public static final float ENOUGH_MINUTES = 180f;

    private MakeupKnown() {
    }

    /** @return true when the club's judges hold a word on this man */
    public static boolean known(SaveGame game, Player p) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || p == null || p.getId() == null) {
            return false;
        }
        if (Perception.isOwn(game, p)) {
            return Perception.MATCH_MINUTES * matchesPlayed(mine, p) >= ENOUGH_MINUTES;
        }
        float most = 0;
        for (Person judge : new Person[] { StaffRoles.trainerOf(game, mine), StaffRoles.secretaryOf(game, mine) }) {
            if (judge != null && judge.getId() != null) {
                Knowledge k = game.knowledgeOf(Observers.personKey(judge), p.getId(), false);
                most = Math.max(most, k != null ? k.getMinutes() : 0f);
            }
        }
        return most >= ENOUGH_MINUTES;
    }

    /** @return how many of the club's played matches the man was on the sheet of */
    static int matchesPlayed(Club club, Player p) {
        int n = 0;
        if (club.getPlayedMatches() == null || club.getId() == null) {
            return 0;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m == null) {
                continue;
            }
            TeamSheet sheet = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet() : m.getAwaySheet();
            if (sheet != null && sheet.slotOf(p.getId()) >= 0) {
                n++;
            }
        }
        return n;
    }
}
