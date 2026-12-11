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
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron;
import com.rndmodgames.futtoboru.engine.recruitment.HiddenCoach;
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
 * ARG-PLAY-3 (D71 Q4): the "amateurismo marron" block of the Candidates screen, shown to a club whose body is
 * strictly amateur (the AAFL to 1931). A "why" line (no pay allowed; money or a clerkship may still bring a man over;
 * the body may hear of it), the best men of the body's other clubs as the club hears of them (word + stars), two
 * choices per man ("Money" and "A clerkship", the cost on each), and the club's cases under way or settled. The side of
 * a club whose man is lured is a letter ({@link #letterActions}).
 */
public final class MarronCard {

    static final int SHOWN_CASES = 3;
    /** the columns of the grid: name, word, stars (the buttons sit under in their own row) */
    private static final int COLS = 3;
    /** the last answer of a button (shown on the card; not saved) */
    private static String lastResult;

    private MarronCard() {
    }

    /** @return the block, or null when the club's body is not strictly amateur and it has no cases */
    public static VisTable card(SaveGame save, Club club, LocalDateTime today, RandomSource root, Runnable refresh) {
        if (save == null || club == null || today == null) {
            return null;
        }
        LocalDate day = today.toLocalDate();
        boolean open = AmateurismoMarron.openTo(save, club, day);
        List<UnderTheTable> mine = AmateurismoMarron.of(save, club);
        if (!open && mine.isEmpty()) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName("marron-card");
        VisLabel title = new WrapLabel(titleOf(club));
        title.setColor(UiTheme.color("text.heading"));
        title.setWrap(true);
        t.add(title).left().colspan(COLS).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        String body = Amateurism.bodyName(save, club);
        if (open) {
            VisLabel why = muted(LanguageModLoader.format("marron_card_why", body != null ? body : "",
                    money(AmateurismoMarron.MONEY_PENCE), money(AmateurismoMarron.JOB_PENCE)));
            why.setName("marron-why");
            t.add(why).left().colspan(COLS).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            List<AmateurismoMarron.Target> targets = AmateurismoMarron.targets(save, club, day);
            if (targets.isEmpty()) {
                t.add(muted(text("marron_card_none"))).left().colspan(COLS).row();
            }
            for (int i = 0; i < Math.min(AmateurismoMarron.LISTED, targets.size()); i++) {
                row(t, save, club, targets.get(i), today, root, refresh);
            }
            coachRow(t, save, club, today, root, refresh);
        }
        if (lastResult != null) {
            VisLabel r = new WrapLabel(lastResult);
            r.setColor(UiTheme.color("accent"));
            r.setName("marron-result");
            t.add(r).left().colspan(COLS).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        for (int i = 0; i < Math.min(SHOWN_CASES, mine.size()); i++) {
            String line = caseLine(save, club, mine.get(i));
            if (line != null) {
                t.add(muted(line)).left().colspan(COLS).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            }
        }
        return t;
    }

    private static void row(VisTable t, SaveGame save, Club club, AmateurismoMarron.Target target,
            LocalDateTime today, RandomSource root, Runnable refresh) {
        Player p = target.player();
        VisLabel name = new WrapLabel(LanguageModLoader.format("marron_row_club",
                CandidateSourcesText.name(p.getPerson()), target.club().getName()));
        name.setEllipsis(true);
        name.setName("marron-row");
        t.add(name).left().width(UiTheme.size("col.club"));
        Perception.Range r = ScotchProfessors.hearsay(club, p, root);
        String word = LanguageModLoader.getValue(Perception.bandKey(r));
        t.add(new WrapLabel(word)).left().width(UiTheme.size("col.number"));
        t.add(PerceptionCard.starsWithWord(word, PerceptionStars.of(r))).left();
        t.row();
        VisTable choices = new VisTable(true);
        choices.add(button(save, club, target, UnderTheTable.MONEY, today, root, refresh)).left();
        choices.add(button(save, club, target, UnderTheTable.JOB, today, root, refresh)).left();
        t.add(choices).left().colspan(COLS).padBottom(UiTheme.space("xs")).row();
    }

    private static VisTextButton button(SaveGame save, Club club, AmateurismoMarron.Target target, String kind,
            LocalDateTime today, RandomSource root, Runnable refresh) {
        Player p = target.player();
        VisTextButton b = new VisTextButton(LanguageModLoader.format(
                UnderTheTable.JOB.equals(kind) ? "marron_lure_job" : "marron_lure_money",
                money(AmateurismoMarron.cost(kind))));
        b.setName(UnderTheTable.JOB.equals(kind) ? "marron-job" : "marron-money");
        String why = AmateurismoMarron.whyNot(save, club, p, target.club(), kind, today.toLocalDate());
        b.setDisabled(why != null);
        UiTooltips.tipText(b, why != null ? text(AmateurismoMarron.whyNotKey(why))
                : text(UnderTheTable.JOB.equals(kind) ? "marron_lure_job_tip" : "marron_lure_money_tip"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (b.isDisabled()) {
                    return;
                }
                String result = AmateurismoMarron.lure(save, club, p, target.club(), kind, today, root);
                lastResult = AmateurismoMarron.SENT.equals(result)
                        ? LanguageModLoader.format("marron_result_sent", CandidateSourcesText.name(p.getPerson()))
                        : text(AmateurismoMarron.whyNotKey(result));
                refresh.run();
            }
        });
        return b;
    }

    /**
     * MGR-12: the hidden coach: a line (who he is, or the body's risk as a word and stars) and the lever's button
     * ("Engage an entrenador quietly", the cost on it), disabled with its why when the club cannot.
     */
    private static void coachRow(VisTable t, SaveGame save, Club club, LocalDateTime today, RandomSource root,
            Runnable refresh) {
        com.rndmodgames.futtoboru.data.Person coach = HiddenCoach.coachOf(save, club);
        String riskWord = text(HiddenCoach.riskKey());
        VisLabel line = new WrapLabel(coach != null
                ? LanguageModLoader.format("mgr12_coach_kept", CandidateSourcesText.name(coach),
                        GameFormat.mediumDate(HiddenCoach.caseOf(save, club).getDue().toLocalDate()))
                : LanguageModLoader.format("mgr12_coach_line", money(HiddenCoach.COST_PENCE)));
        line.setWrap(true);
        line.setName("marron-coach");
        line.setColor(UiTheme.color("text.muted"));
        t.add(line).left().width(UiTheme.size("col.club"));
        t.add(new WrapLabel(riskWord)).left().width(UiTheme.size("col.number"));
        t.add(PerceptionCard.starsWithWord(riskWord, HiddenCoach.riskStars())).left();
        VisTextButton b = new VisTextButton(LanguageModLoader.format("mgr12_coach_engage", money(HiddenCoach.COST_PENCE)));
        b.setName("marron-coach-engage");
        String why = HiddenCoach.whyNot(save, club, today.toLocalDate());
        b.setDisabled(why != null);
        UiTooltips.tipText(b, why != null ? text(HiddenCoach.whyNotKey(why)) : text("mgr12_coach_engage_tip"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (b.isDisabled()) {
                    return;
                }
                String result = HiddenCoach.engage(save, club, today, root);
                lastResult = HiddenCoach.ENGAGED.equals(result) ? text("mgr12_coach_engaged")
                        : text(HiddenCoach.whyNotKey(result));
                refresh.run();
            }
        });
        t.row();
        t.add(b).left().colspan(COLS).row();
    }

    /** @return the line of one case of the club: a lure under way or settled, a keep paid, an inquiry's verdict */
    static String caseLine(SaveGame save, Club club, UnderTheTable c) {
        if (c.isCoach()) {
            String line = text(UnderTheTable.GIVEN.equals(c.getStatus()) ? "mgr12_case_coach" : "mgr12_case_coach_gone");
            return c.getVerdict() != null ? line + " " + text(verdictKey(c.getVerdict())) : line;
        }
        Player p = AmateurismoMarron.man(save, c);
        String name = p != null ? CandidateSourcesText.name(p.getPerson()) : "?";
        Club other = save.getClubById(c.getOtherClub());
        String from = other != null ? other.getName() : "?";
        String line;
        if (!c.isLure()) {
            line = LanguageModLoader.format("marron_case_keep_paid", name, from);
        } else if (c.isOpen()) {
            line = LanguageModLoader.format("marron_case_pending", name, from,
                    GameFormat.mediumDate(c.getDue().toLocalDate()));
        } else {
            line = LanguageModLoader.format(settledKey(c.getStatus()), name, from);
        }
        if (c.getVerdict() != null && club.getId() != null && club.getId().equals(c.getClub())) {
            line += " " + text(verdictKey(c.getVerdict()));
        }
        return line;
    }

    private static String settledKey(String status) {
        switch (status) {
            case UnderTheTable.JOINED:
                return "marron_case_joined";
            case UnderTheTable.KEPT:
                return "marron_case_kept";
            case UnderTheTable.REFUSED:
                return "marron_case_refused";
            default:
                return "marron_case_lapsed";
        }
    }

    private static String verdictKey(String verdict) {
        switch (verdict) {
            case UnderTheTable.POINTS:
                return "marron_case_verdict_points";
            case UnderTheTable.BAN:
                return "marron_case_verdict_ban";
            default:
                return "marron_case_verdict_fine";
        }
    }

    /**
     * The buttons under the letter of a club whose man is lured: slip him money, find him a clerkship (the cost on
     * each), or let it ride; or what was done.
     */
    public static VisTable letterActions(SaveGame save, UnderTheTable lure, LocalDateTime today, RandomSource root,
            Runnable refresh) {
        VisTable t = new VisTable(true);
        UnderTheTable kept = AmateurismoMarron.answered(save, lure);
        if (!lure.isOpen() || kept != null || lure.isRidden()) {
            String done = kept != null ? text(kept.isJob() ? "marron_keep_done_job" : "marron_keep_done_money")
                    : lure.isRidden() ? text("marron_let_ride_done")
                            : caseLine(save, save.getClubById(lure.getOtherClub()), lure);
            t.add(muted(done)).left();
            return t;
        }
        Club his = save.getClubById(lure.getOtherClub());
        for (String kind : new String[] { UnderTheTable.MONEY, UnderTheTable.JOB }) {
            int cost = AmateurismoMarron.cost(kind);
            VisTextButton b = new VisTextButton(LanguageModLoader.format(
                    UnderTheTable.JOB.equals(kind) ? "marron_keep_job" : "marron_keep_money", money(cost)));
            b.setName(UnderTheTable.JOB.equals(kind) ? "marron-keep-job" : "marron-keep-money");
            String why = his != null ? SpendConfirm.whyNot(his, cost) : null;
            b.setDisabled(why != null);
            UiTooltips.tipText(b, why != null ? why : text("marron_keep_tip"));
            b.addListener(changed(() -> {
                if (!b.isDisabled()) {
                    AmateurismoMarron.keep(save, lure, kind, today, root);
                }
            }, refresh));
            t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(b, text("marron_keep_tip"), UiTheme.size("text.wrap") / 3f)).left().top();
        }
        VisTextButton ride = new VisTextButton(text("marron_let_ride"));
        ride.setName("marron-ride");
        UiTooltips.tip(ride, "marron_ride_tip"); // HELP-CTX-03
        ride.addListener(changed(() -> AmateurismoMarron.letRide(lure), refresh));
        t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(ride, text("marron_ride_tip"), UiTheme.size("text.wrap") / 3f)).left().top();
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

    /**
     * SCOT-PLAY-1: the card's title in the club's country words when the bundles have them
     * ({@code marron_card_title.scotland}: Scottish "shamateurism"), else the Argentine one
     */
    static String titleOf(Club club) {
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        if (country != null) {
            String key = "marron_card_title." + country;
            String own = LanguageModLoader.getValue(key);
            if (own != null && !own.isEmpty() && !own.equals(key)) {
                return own;
            }
        }
        return text("marron_card_title");
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
