package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-24: the action card at the top of the Shortlist: one primary button with a line on why. With nobody listed it
 * sends the secretary to the Candidates; else it picks the man furthest along the recruitment steps
 * ({@link RecruitmentSteps}): a man tried or watched enough gets an offer, a man not yet watched gets his report opened
 * (where he can be sent for), else the first man's report.
 */
public final class ShortlistActions {

    public static final String PRIMARY = "sl-primary";
    public static final String WHY = "sl-primary-why";
    public static final String CARD = "sl-actions";

    /** what the button does */
    public enum Kind {
        FIND("uxp24_sl_find", "uxp24_sl_why_find", "tip_uxp24_sl_find"),
        OFFER("uxp24_sl_offer", "uxp24_sl_why_offer", "tip_uxp24_sl_offer"),
        WATCH("uxp24_sl_watch", "uxp24_sl_why_watch", "tip_uxp24_sl_watch"),
        TRIAL("uxp24_sl_trial", "uxp24_sl_why_trial", "tip_uxp24_sl_trial"),
        REPORT("uxp24_sl_report", "uxp24_sl_why_report", "tip_uxp24_sl_report");

        private final String label;
        private final String why;
        private final String tip;

        Kind(String label, String why, String tip) {
            this.label = label;
            this.why = why;
            this.tip = tip;
        }
    }

    /** the chosen action; {@code man} and {@code next} are null for FIND */
    public record Pick(Kind kind, Player man, RecruitmentSteps.Next next) {
    }

    private ShortlistActions() {
    }

    /** what the secretary should do first with this list */
    public static Pick pick(SaveGame save, Club club, List<ShortlistEntry> list, LocalDateTime today) {
        Pick offer = null;
        Pick watch = null;
        Pick trial = null;
        Pick first = null;
        for (ShortlistEntry e : list) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            if (p == null || p.getPerson() == null) {
                continue;
            }
            RecruitmentSteps.Next next = RecruitmentSteps.next(RecruitmentSteps.state(save, club, p, true, today));
            if (first == null) {
                first = new Pick(Kind.REPORT, p, next);
            }
            if (offer == null && "rec_read_next_offer".equals(next.key())) {
                offer = new Pick(Kind.OFFER, p, next);
            } else if (trial == null && "rec_read_next_trial".equals(next.key())) {
                trial = new Pick(Kind.TRIAL, p, next);
            } else if (watch == null && "rec_read_next_watch".equals(next.key())) {
                watch = new Pick(Kind.WATCH, p, next);
            }
        }
        if (offer != null) {
            return offer;
        }
        if (watch != null) {
            return watch;
        }
        if (trial != null) {
            return trial;
        }
        return first != null ? first : new Pick(Kind.FIND, null, null);
    }

    /**
     * the card; {@code find} opens the Candidates, {@code report} opens a man's report, {@code offer} his signing view
     */
    public static VisTable card(Pick pick, Runnable find, java.util.function.Consumer<Player> report,
            java.util.function.Consumer<Player> offer) {
        String name = pick.man() == null ? "" : CandidateSourcesText.name(pick.man().getPerson());
        VisTextButton primary = new VisTextButton(LanguageModLoader.format(pick.kind().label, name),
                UiTheme.style("button.primary"));
        primary.setName(PRIMARY);
        UiTooltips.tip(primary, pick.kind().tip);
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                switch (pick.kind()) {
                    case FIND:
                        find.run();
                        break;
                    case OFFER:
                        offer.accept(pick.man());
                        break;
                    default:
                        report.accept(pick.man());
                        break;
                }
            }
        });
        VisTable card = Cards.card();
        card.setName(CARD);
        card.add(primary).left().row();
        String step = pick.next() == null ? "" : RecruitmentSteps.line(pick.next());
        WrapLabel why = new WrapLabel(LanguageModLoader.format(pick.kind().why, name, step));
        why.setName(WHY);
        why.setColor(UiTheme.color("text.secondary"));
        why.setWrap(true);
        card.add(why).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
