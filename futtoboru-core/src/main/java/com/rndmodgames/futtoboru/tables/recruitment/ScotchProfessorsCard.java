package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PRO: the "Scotch professors" block of the Candidates screen, shown with a Scottish region to an English club
 * while the SFA bars professionals (to May 1893). A "why" line, the best Scots of the Scottish clubs as England hears
 * of them (word + stars, wide: hearsay), one choice per man ("Send a man north", the expenses on the button), and the
 * club's journeys under way or settled. The human Scottish club's side is a letter ({@link #letterActions}).
 */
public final class ScotchProfessorsCard {

    /** the club's journeys shown under the list */
    static final int SHOWN_JOURNEYS = 3;
    /** the last answer of the button (shown on the card; not saved) */
    private static String lastResult;

    private ScotchProfessorsCard() {
    }

    /** @return the block, or null when the club is not English or there is nothing to show */
    public static VisTable card(SaveGame save, Club club, LocalDateTime today, RandomSource root, Runnable refresh) {
        if (save == null || club == null || today == null || !ScotchProfessors.isEnglishClub(club)) {
            return null;
        }
        LocalDate day = today.toLocalDate();
        boolean open = ScotchProfessors.season(day);
        List<ScotchApproach> mine = ScotchProfessors.of(save, club);
        if (!open && mine.isEmpty()) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName("scotpro-card");
        VisLabel title = new WrapLabel(text("scotpro_card_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().colspan(4).row();
        if (!open) {
            t.add(muted(text("scotpro_card_closed"))).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        } else {
            int offer = ScotchProfessors.offerPence(save, club, day);
            VisLabel why = muted(LanguageModLoader.format("scotpro_card_why", money(offer)));
            why.setName("scotpro-why");
            t.add(why).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            List<ScotchProfessors.Target> targets = ScotchProfessors.targets(save, club, root);
            if (targets.isEmpty()) {
                t.add(muted(text("scotpro_card_none"))).left().colspan(4).row();
            }
            for (int i = 0; i < Math.min(ScotchProfessors.LISTED, targets.size()); i++) {
                row(t, save, club, targets.get(i), today, root, refresh);
            }
        }
        if (lastResult != null) {
            VisLabel r = new WrapLabel(lastResult);
            r.setColor(UiTheme.color("accent"));
            r.setName("scotpro-result");
            t.add(r).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        for (int i = 0; i < Math.min(SHOWN_JOURNEYS, mine.size()); i++) {
            String line = journey(save, mine.get(i));
            if (line != null) {
                t.add(muted(line)).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            }
        }
        return t;
    }

    /**
     * SCOT-PRO2: the pointer shown with a non-Scottish region: one muted line and a "Look north" button that switches
     * the screen to a Scottish region.
     *
     * @return the hint, or null when the lever is not open to the club today
     */
    public static VisTable hint(Club club, LocalDateTime today, Runnable lookNorth) {
        if (today == null || !ScotchProfessors.openTo(club, today.toLocalDate())) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName("scotpro-hint");
        VisLabel line = muted(text("scotpro2_hint"));
        t.add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        VisTextButton go = new VisTextButton(text("scotpro2_hint_button"));
        go.setName("scotpro-look-north");
        go.addListener(changed(() -> { }, lookNorth));
        t.add(go).left();
        return t;
    }

    private static void row(VisTable t, SaveGame save, Club club, ScotchProfessors.Target target,
            LocalDateTime today, RandomSource root, Runnable refresh) {
        Player p = target.player();
        VisLabel name = new WrapLabel(LanguageModLoader.format("scotpro_row_club",
                CandidateSourcesText.name(p.getPerson()), target.club().getName()));
        name.setEllipsis(true);
        name.setName("scotpro-row");
        t.add(name).left().width(UiTheme.size("col.club"));
        Perception.Range r = target.hearsay();
        String word = LanguageModLoader.getValue(Perception.bandKey(r));
        t.add(new WrapLabel(word)).left().width(UiTheme.size("col.number"));
        t.add(PerceptionCard.starsWithWord(word, PerceptionStars.of(r))).left();
        VisTextButton send = new VisTextButton(LanguageModLoader.format("scotpro_send",
                money(ScotchProfessors.EXPENSES_PENCE)));
        send.setName("scotpro-send");
        String why = ScotchProfessors.whyNot(save, club, p, target.club(), today.toLocalDate());
        send.setDisabled(why != null);
        UiTooltips.tipText(send, why != null ? text(ScotchProfessors.whyNotKey(why)) : text("scotpro_send_tip"));
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (send.isDisabled()) {
                    return;
                }
                String result = ScotchProfessors.approach(save, club, p, target.club(), today, root);
                lastResult = ScotchProfessors.SENT.equals(result)
                        ? LanguageModLoader.format("scotpro_result_sent", CandidateSourcesText.name(p.getPerson()))
                        : text(ScotchProfessors.whyNotKey(result));
                refresh.run();
            }
        });
        t.add(send).left().row();
    }

    /** @return the line of one journey: under way (answer by), or how it ended */
    static String journey(SaveGame save, ScotchApproach a) {
        Player p = ScotchProfessors.man(save, a);
        Club scot = save.getClubById(a.getScotClub());
        String name = p != null ? CandidateSourcesText.name(p.getPerson()) : "?";
        String from = scot != null ? scot.getName() : "?";
        if (a.isOpen()) {
            return LanguageModLoader.format("scotpro_pending", name, from,
                    GameFormat.mediumDate(a.getDue().toLocalDate()));
        }
        return LanguageModLoader.format(settledKey(a.getStatus()), name, from);
    }

    private static String settledKey(String status) {
        switch (status) {
            case ScotchApproach.SIGNED:
                return "scotpro_settled_signed";
            case ScotchApproach.KEPT:
                return "scotpro_settled_kept";
            case ScotchApproach.REFUSED:
                return "scotpro_settled_refused";
            default:
                return "scotpro_settled_lapsed";
        }
    }

    /**
     * The buttons under a human Scottish club's letter: find him a job (the cost on the button) or let it ride, or
     * what was done.
     */
    public static VisTable letterActions(SaveGame save, ScotchApproach a, LocalDateTime today, Runnable refresh) {
        VisTable t = new VisTable(true);
        if (!a.isOpen() || a.getCounter() != null) {
            String done = a.getCounter() == null ? journey(save, a)
                    : text(a.getCounter() ? "scotpro_job_found" : a.isPlea() ? "scotplay_pleaded" : "scotpro_let_it_ride");
            t.add(muted(done)).left();
            return t;
        }
        Club scot = save.getClubById(a.getScotClub());
        VisTextButton job = new VisTextButton(LanguageModLoader.format("scotpro_find_job",
                money(ScotchProfessors.JOB_PENCE)));
        job.setName("scotpro-job");
        String why = scot != null ? SpendConfirm.whyNot(scot, ScotchProfessors.JOB_PENCE) : null;
        job.setDisabled(why != null);
        UiTooltips.tipText(job, why != null ? why : text("scotpro_job_tip"));
        job.addListener(changed(() -> {
            if (!job.isDisabled()) {
                ScotchProfessors.counter(save, a, true, today);
            }
        }, refresh));
        // SCOT-PLAY-1: plead his loyalty (free), find him work in town (the job), or let him go
        VisTextButton plea = new VisTextButton(text("scotplay_plead"));
        plea.setName("scotpro-plead");
        UiTooltips.tipText(plea, text("scotplay_plead_tip"));
        plea.addListener(changed(() -> ScotchProfessors.plead(save, a), refresh));
        VisTextButton ride = new VisTextButton(text("scotpro_let_ride"));
        ride.setName("scotpro-ride");
        UiTooltips.tip(ride, "scotpro_ride_tip"); // HELP-CTX-03
        ride.addListener(changed(() -> ScotchProfessors.counter(save, a, false, today), refresh));
        float third = UiTheme.size("text.wrap") / 3f; // UXP-15b: the tip's words, under each button
        t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(plea, text("scotplay_plead_tip"), third)).left().top();
        t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(job, text("scotpro_job_tip"), third)).left().top();
        t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(ride, text("scotpro_ride_tip"), third)).left().top();
        return t;
    }

    /** test hook: forget the last answer */
    static void reset() {
        lastResult = null;
    }

    private static ChangeListener changed(Runnable action, Runnable refresh) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                refresh.run();
            }
        };
    }

    private static VisLabel muted(String s) {
        VisLabel l = new WrapLabel(s);
        l.setWrap(true);
        l.setColor(UiTheme.color("text.muted"));
        return l;
    }

    private static String money(int pence) {
        return Money.format(Shortlists.pounds(pence));
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
