package com.rndmodgames.futtoboru.tables.draw;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-29: "your tie" on the draw pages: the opponent as a link with its standing as a word with stars (D46, hearsay
 * through {@link JobBoardScreenTable#standing}), the day and the ground. Reads only; the draw itself is the engine's.
 */
public final class DrawTie {

    /** actor names (tests) */
    public static final String TIE_NAME = "draw-tie";
    public static final String WHY_NAME = "draw-why";
    public static final String PRIMARY_NAME = "draw-primary";
    public static final String COMPETITION_NAME = "draw-competition";

    private DrawTie() {
    }

    /** @return the card for {@code own}'s tie, or null when the club has none in {@code tie} */
    static VisTable card(SaveGame game, MainMenuManager menu, Club own, Match tie) {
        if (own == null || tie == null || own.getId() == null) {
            return null;
        }
        boolean home = own.getId().equals(tie.getHomeClubId());
        if (!home && !own.getId().equals(tie.getAwayClubId())) {
            return null;
        }
        Club other = game.getClubById(home ? tie.getAwayClubId() : tie.getHomeClubId());
        if (other == null) {
            return null;
        }
        VisTable card = Cards.card();
        card.setName(TIE_NAME);
        card.add(Cards.heading(LanguageModLoader.getValue("uxp29_tie_title"), "heading")).colspan(2).left().row();
        Cards.fact(card, LanguageModLoader.getValue("uxp29_tie_opponent"), EntityLink.toClub(menu, other, other.getName()));
        Cards.fact(card, LanguageModLoader.getValue("uxp29_tie_standing"),
                JobBoardScreenTable.standing(game, own, other));
        Cards.fact(card, LanguageModLoader.getValue("uxp29_tie_day"), tie.getMatchDateTime() != null
                ? GameFormat.mediumDate(tie.getMatchDateTime()) : LanguageModLoader.getValue("draw_tba"));
        Club host = home ? own : other;
        String ground = host.getStadium() != null && host.getStadium().getName() != null
                ? host.getStadium().getName() : host.getName();
        Cards.fact(card, LanguageModLoader.getValue("uxp29_tie_venue"), LanguageModLoader.format(
                home ? "uxp29_tie_home" : "uxp29_tie_away", ground));
        return card;
    }

    /** the first of {@code ties} that {@code own} plays in, else null */
    static Match ownTie(Club own, List<Match> ties) {
        if (own == null || own.getId() == null || ties == null) {
            return null;
        }
        for (Match m : ties) {
            if (m != null && (own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId()))) {
                return m;
            }
        }
        return null;
    }

    /** a dim line saying what the primary does and what comes next */
    static VisLabel why(String key) {
        VisLabel l = Cards.prose(LanguageModLoader.getValue(key), "text.secondary");
        l.setName(WHY_NAME);
        return l;
    }
}
