package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BriefDesk;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-13 (docs/design/QOL_SIGNINGS_1210.md section 3): the desk's shortlist letter answered inside the letter. One
 * "Approve" button per man, each with its consequence in a line (a bid at his club's fair price, or fair terms to a
 * free man, inside the brief's caps), and "None of these" which passes them all over. Pressing one acts through
 * {@link BriefDesk#approve}, the same call as the Briefs panel, and the letter is answered.
 */
public final class BriefLetterActions {

    public static final String TABLE_NAME = "brief-letter-actions";
    /** {@code brief-letter-approve-<man>} */
    public static final String APPROVE_PREFIX = "brief-letter-approve-";
    public static final String NONE = "brief-letter-none";
    /** the reason a man could not be approved (he is gone, his club will not sell...) */
    public static final String PROBLEM = "brief-letter-problem";

    private BriefLetterActions() {
    }

    /** @return the buttons of a shortlist letter still to answer, or null for any other letter or an answered one */
    public static VisTable of(SaveGame game, Message letter, RandomSource root, float noteWidth, Runnable refresh) {
        SigningBrief b = BriefDesk.briefOf(game, letter);
        Club club = b == null || b.getClubId() == null ? null : game.getClubById(b.getClubId());
        if (club == null || BriefDesk.answered(game, letter)) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        t.left();
        for (Long id : b.shortlistIds()) {
            Player man = BriefDesk.manById(game, id);
            if (man == null || man.getPerson() == null) {
                continue;
            }
            String name = CandidateSources.name(man.getPerson());
            VisTextButton approve = new VisTextButton(LanguageModLoader.format("brief_letter_approve", name),
                    UiTheme.style("button.primary"));
            approve.setName(APPROVE_PREFIX + id);
            approve.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    String problem = BriefDesk.approve(game, b, id, game.getGameDate(), root);
                    letter.setIsRead(true);
                    if (problem == null || BriefDesk.answered(game, letter)) {
                        refresh.run();
                        return;
                    }
                    t.removeActor(approve.getParent());
                    VisLabel why = new WrapLabel(LanguageModLoader.format(
                            "brief_desk_problem_gone".equals(problem) ? "brief_letter_gone" : "brief_letter_other", name));
                    why.setName(PROBLEM);
                    why.setWrap(true);
                    why.setColor(UiTheme.color("state.warning"));
                    t.add(why).left().width(noteWidth).minWidth(WrapLabel.narrowest()).row();
                    t.invalidateHierarchy();
                }
            });
            String note = consequence(game, club, b, man);
            t.add(LetterNotes.choice(approve, note, noteWidth)).left().row();
        }
        VisTextButton none = new VisTextButton(LanguageModLoader.getValue("brief_letter_none"));
        none.setName(NONE);
        none.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                for (Long id : b.shortlistIds()) {
                    b.pass(id);
                }
                letter.setIsRead(true);
                refresh.run();
            }
        });
        t.add(LetterNotes.choice(none, LanguageModLoader.format("brief_letter_none_note", BriefDesk.SEARCH_DAYS),
                noteWidth)).left().row();
        return t;
    }

    /** one line: what approving this man does, his club's price or his terms, inside the brief's caps */
    static String consequence(SaveGame game, Club club, SigningBrief b, Player man) {
        boolean fee = man.getPerson().getCurrentClubId() != null && game.getClubById(man.getPerson().getCurrentClubId()) != null
                && game.getClubById(man.getPerson().getCurrentClubId()).getPlayers().contains(man);
        return fee ? LanguageModLoader.format("brief_letter_note_fee", SigningBriefs.money(club, b.getFeeCap()))
                : LanguageModLoader.format("brief_letter_note_free", SigningBriefs.money(club, b.getWageCap()));
    }
}
