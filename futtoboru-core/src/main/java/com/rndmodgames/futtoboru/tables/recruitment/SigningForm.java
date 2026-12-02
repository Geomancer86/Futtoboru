package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-07: the terms form of the Shortlist (amateur expenses, or a professional's wage, summer pay, job found and
 * signing-on; the committee's band; Send / Cancel), and the close-season approaches to the club's men (Counter-offer /
 * Let him go, also under the news letter) with the registrations still pending.
 */
public final class SigningForm {

    /** form steps: a shilling, five, ten; sixpence of expenses */
    static final int STEP = 1;
    static final int BIG_STEP = 5;
    static final int SIGNING_ON_STEP = 10;
    static final int EXPENSES_STEP = 6;
    /** a counter-offer: the rival's wage and this many shillings more */
    static final int COUNTER_OVER = 2;

    /** BUG-05: the last answer to each counter-offer (shown on the row; not saved) */
    private static final java.util.Map<Long, String> ANSWERS = new java.util.HashMap<>();
    /** BUG-05: shows a toast (set by the game screen) */
    private static Consumer<String> toaster;

    public static void setToaster(Consumer<String> toast) {
        toaster = toast;
    }

    private SigningForm() {
    }

    public static VisTable form(SaveGame save, Club club, Player man, Offer draft, String result, LocalDateTime today,
            RandomSource root, Consumer<String> sent, Runnable cancel, Runnable refresh) {
        VisTable t = new VisTable(true);
        VisLabel heading = new VisLabel(LanguageModLoader.format("signing_form_title",
                CandidateSourcesText.name(man.getPerson())));
        heading.setColor(UiTheme.color("text.heading"));
        t.add(heading).left().colspan(4).row();
        VisLabel band = new VisLabel(LanguageModLoader.format("signing_form_band",
                Money.format(Committee.bandWeekly(club))));
        band.setColor(UiTheme.color("text.muted"));
        t.add(band).left().colspan(4).row();

        t.add(new VisLabel(text("signing_form_kind"))).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_amateur"), () -> Signings.setKind(draft, false), refresh), "signing_kind_amateur")).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_professional"), () -> Signings.setKind(draft, true), refresh), "signing_kind_professional")).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_semi"), () -> Signings.setSemiProfessional(draft), refresh), "signing_kind_semi")).left();
        String kindKey = draft.isSemiProfessional() ? "signing_kind_semi"
                : draft.isProfessional() ? "signing_kind_professional" : "signing_kind_amateur";
        VisLabel kind = new VisLabel(text(kindKey));
        kind.setColor(UiTheme.color("accent"));
        t.add(kind).left().row();

        if (draft.isPaid()) {
            t.add(new VisLabel(LanguageModLoader.format("signing_form_wage", money(draft.getWeeklyPence())))).left();
            t.add(button(text("signing_less"), () -> Signings.stepWage(draft, -STEP), refresh)).left();
            t.add(button(text("signing_more"), () -> Signings.stepWage(draft, STEP), refresh)).left();
            t.add(button(text("signing_much_more"), () -> Signings.stepWage(draft, BIG_STEP), refresh)).left().row();
            // R-07f: the vote risk and his likely answer before the terms go
            VisLabel forecast = new VisLabel(forecastText(save, club, man, draft, today));
            forecast.setWrap(true);
            forecast.setColor(UiTheme.color("text.secondary"));
            t.add(forecast).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).row();
            t.add(new VisLabel(draft.getSummerPence() > 0
                    ? LanguageModLoader.format("signing_form_summer", money(draft.getSummerPence()))
                    : text("signing_form_no_summer"))).left();
            t.add(button(text("signing_toggle"), () -> Signings.toggleSummer(draft), refresh)).left().colspan(3).row();
            t.add(new VisLabel(draft.getJob() != null
                    ? LanguageModLoader.format("signing_form_job", text(Signings.jobKey(draft.getJob())),
                            money(draft.getJobPence()))
                    : text("signing_form_no_job"))).left();
            t.add(button(text("signing_change"), () -> Signings.nextJob(draft), refresh)).left().colspan(3).row();
            VisLabel signingOn = new VisLabel(LanguageModLoader.format("signing_form_signing_on", money(draft.getSigningOnPence())));
            com.rndmodgames.futtoboru.ui.UiTooltips.term(signingOn, "signing_form_signing_on"); // QOL-06
            t.add(signingOn).left();
            t.add(button(text("signing_less"), () -> Signings.stepSigningOn(draft, -SIGNING_ON_STEP), refresh)).left();
            t.add(button(text("signing_more"), () -> Signings.stepSigningOn(draft, SIGNING_ON_STEP), refresh)).left()
                    .colspan(2).row();
        } else {
            t.add(new VisLabel(LanguageModLoader.format("signing_form_expenses", money(draft.getExpensesPence()))))
                    .left();
            t.add(button(text("signing_less"), () -> Signings.stepExpenses(draft, -EXPENSES_STEP), refresh)).left();
            t.add(button(text("signing_more"), () -> Signings.stepExpenses(draft, EXPENSES_STEP), refresh)).left()
                    .colspan(2).row();
        }
        VisLabel terms = new VisLabel(Signings.terms(draft));
        terms.setWrap(true);
        terms.setColor(UiTheme.color("text.secondary"));
        t.add(terms).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).row();
        if (result != null) {
            VisLabel r = new VisLabel(text(Signings.resultKey(result)));
            r.setColor(UiTheme.color("state.injured"));
            t.add(r).left().colspan(4).row();
        }
        VisTable buttons = new VisTable(true);
        VisTextButton send = new VisTextButton(text("signing_send"));
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sent.accept(Signings.send(save, club, copy(draft), today, root));
            }
        });
        buttons.add(send).left();
        buttons.add(button(text("signing_cancel"), () -> { }, cancel)).left();
        t.add(buttons).left().colspan(4).row();
        return t;
    }

    /** the approaches to the club's men and the registrations pending (an empty table when there are none) */
    public static VisTable approaches(SaveGame save, Club club, LocalDateTime today, Runnable refresh) {
        VisTable t = new VisTable(true);
        List<Approach> open = Poaching.open(save, club);
        if (!open.isEmpty()) {
            VisLabel h = new VisLabel(text("poach_heading"));
            h.setColor(UiTheme.color("text.heading"));
            t.add(h).left().row();
            for (Approach a : open) {
                t.add(approachActions(save, a, today, refresh)).left().row();
            }
        }
        List<Registration> pending = Registrations.pending(save, club);
        if (!pending.isEmpty()) {
            VisLabel h = new VisLabel(text("signing_pending_heading"));
            h.setColor(UiTheme.color("text.heading"));
            t.add(h).left().row();
            for (Registration r : pending) {
                Player p = null;
                for (Player x : club.getPlayers()) {
                    if (x != null && x.getId() != null && x.getId().equals(r.getPlayer())) {
                        p = x;
                    }
                }
                if (p == null || p.getPerson() == null) {
                    continue;
                }
                VisLabel l = new VisLabel(LanguageModLoader.format("signing_pending_line",
                        CandidateSourcesText.name(p.getPerson()), GameFormat.mediumDate(r.getApproval().toLocalDate())));
                l.setColor(UiTheme.color("text.secondary"));
                t.add(l).left().row();
            }
        }
        return t;
    }

    /** one approach: who, what the rival offers and when he decides; Counter-offer / Let him go, or what was done */
    public static VisTable approachActions(SaveGame save, Approach a, LocalDateTime today, Runnable refresh) {
        VisTable t = new VisTable(true);
        Club rival = save.getClubById(a.getClub());
        Player p = null;
        Club own = save.getClubById(a.getOwnClub());
        if (own != null) {
            for (Player x : own.getPlayers()) {
                if (x != null && x.getId() != null && x.getId().equals(a.getPlayer())) {
                    p = x;
                }
            }
        }
        String name = p != null && p.getPerson() != null ? CandidateSourcesText.name(p.getPerson()) : "?";
        t.add(new VisLabel(LanguageModLoader.format("poach_line", name, rival != null ? rival.getName() : "?",
                money(a.getOfferedPence()), GameFormat.mediumDate(a.getDue().toLocalDate())))).left();
        if (!a.isOpen()) {
            String doneKey = Approach.STAYED.equals(a.getStatus()) ? "poach_done_stayed" : "poach_done_left";
            VisLabel done = new VisLabel(text(doneKey));
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        String answer = ANSWERS.get(a.getId());
        if (answer != null) {
            VisLabel r = new VisLabel(answer);
            r.setColor(UiTheme.color("accent"));
            t.add(r).left();
        }
        if (a.getCounterPence() != null) {
            VisLabel c = new VisLabel(LanguageModLoader.format("poach_countered", money(a.getCounterPence())));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left();
        } else if (a.isReleased()) {
            VisLabel c = new VisLabel(text("poach_released"));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left();
        }
        int counter = a.getOfferedPence() + COUNTER_OVER * 12;
        t.add(button(LanguageModLoader.format("poach_counter", money(counter)),
                () -> {
                    String result = Poaching.counter(save, a, counter, today);
                    int shown = Signings.SENT_BAND.equals(result) && a.getCounterPence() != null
                            ? a.getCounterPence() : counter;
                    String text = Poaching.counterAnswer(result, shown);
                    ANSWERS.put(a.getId(), text);
                    if (toaster != null) {
                        toaster.accept(text);
                    }
                }, refresh)).left();
        t.add(button(text("poach_let_go"), () -> Poaching.letGo(a), refresh)).left();
        return t;
    }

    /** R-07f: "He asks about 35s a week. Above the band: a vote, likely refused. He would likely ask for more." */
    static String forecastText(SaveGame save, Club club, Player man, Offer draft, LocalDateTime today) {
        SigningForecast.Forecast f = SigningForecast.of(save, club, man, draft.getWeeklyPence(), today.toLocalDate(),
                draft.isSemiProfessional());
        StringBuilder line = new StringBuilder(LanguageModLoader.format("signing_likely_asks",
                money(f.aboutShillings() * 12)));
        line.append(' ').append(text(f.voteKey()));
        if (GameOptions.showFigures() && (f.yes() + f.no()) > 0) {
            line.append(' ').append(LanguageModLoader.format("signing_band_votes", GameFormat.integer(f.yes()),
                    GameFormat.integer(f.no())));
        }
        line.append(' ').append(text(f.likelyKey()));
        return line.toString();
    }

    private static Offer copy(Offer d) {
        Offer o = new Offer(d.getClub(), d.getPlayer(), d.getKind());
        o.setWeeklyPence(d.getWeeklyPence());
        o.setSummerPence(d.getSummerPence());
        o.setExpensesPence(d.getExpensesPence());
        o.setJob(d.getJob());
        o.setJobPence(d.getJobPence());
        o.setSigningOnPence(d.getSigningOnPence());
        return o;
    }

    private static VisTextButton button(String label, Runnable action, Runnable refresh) {
        VisTextButton b = new VisTextButton(label);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                refresh.run();
            }
        });
        return b;
    }

    private static String money(int pence) {
        return Money.format(Shortlists.pounds(pence));
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
