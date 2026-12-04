package com.rndmodgames.futtoboru.tables.schedule;

import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FC-01b: the Counter button of a fixture offer's letter. The inbox adds one line; the rest is here. The manager
 * may counter once, asking for better terms or (as visitors) for the home ground; the sender answers next day.
 */
public final class FixtureLetterActions {

    private FixtureLetterActions() {
    }

    /** The proposed match of an open offer, or null. */
    public static Match matchOf(SaveGame game, Long matchId) {
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getProposedMatches() == null) {
                continue;
            }
            for (Match m : club.getProposedMatches()) {
                if (m != null && matchId != null && matchId.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }

    /**
     * Sends the manager's counter on {@code matchId}: better terms by one step, or the sender's ground.
     *
     * @return true when it was sent (an offer is countered once)
     */
    public static boolean send(SaveGame game, Long matchId, boolean askGround) {
        Match match = matchOf(game, matchId);
        Club manager = game.getCurrentClub();
        if (match == null || manager == null || !FixtureOffers.canCounter(game, matchId)) {
            return false;
        }
        if (askGround && !FixtureOffers.isVisitor(match, manager)) {
            return false; // the manager already has the ground
        }
        FriendlyTerms terms = askGround ? match.getFriendlyTerms() : FixtureOffers.askTerms(match, manager);
        return FixtureOffers.counter(game, matchId, terms, askGround);
    }

    /** Adds the Counter button (or the line saying a counter is out) to the letter's action row. */
    public static void addTo(VisTable actions, SaveGame game, Long matchId, Runnable refresh) {
        if (FixtureOffers.counterPending(game, matchId)) {
            actions.add(new WrapLabel(LanguageModLoader.getValue("fixture_counter_sent"))).left();
            return;
        }
        if (!FixtureOffers.canCounter(game, matchId)) {
            return;
        }
        Match match = matchOf(game, matchId);
        boolean visitor = match != null && FixtureOffers.isVisitor(match, game.getCurrentClub());
        VisTextButton counter = new VisTextButton(LanguageModLoader.getValue("fixture_counter_button"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(counter, "tip_ux_fixture_counter");
        counter.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                actions.clearChildren();
                actions.add(choice("fixture_counter_ask_more", game, matchId, false, refresh))
                        .padRight(UiTheme.space("xs"));
                if (visitor) {
                    actions.add(choice("fixture_counter_ask_ground", game, matchId, true, refresh));
                }
            }
        });
        actions.add(counter).padRight(UiTheme.space("xs"));
    }

    private static VisTextButton choice(String key, SaveGame game, Long matchId, boolean askGround,
            Runnable refresh) {
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue(key));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                send(game, matchId, askGround);
                refresh.run();
            }
        });
        return button;
    }
}
