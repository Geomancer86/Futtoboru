package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SigningStepState;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TransferGates;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.MarkedText;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-UX-01 (producer 10 Dec, decisions 5-6): one "Signing" view for every route, a stepper: Target, Talks with his
 * club, Talks with him, Done. The old forms are the step bodies ({@link BidForm} for his club and for his terms after
 * an agreed fee, {@link SigningForm} for a free man). Each step says where things stand in words and why; the era's
 * gates ({@link TransferGates}, the registration and window rules, amateur-only eras) are listed at the Target step,
 * greyed with a why, not discovered by failing. A free man has no club to settle with: step 2 is skipped. Nothing is
 * final until Done: Back and Cancel return to the Target, and the bid and terms stay as the forms keep them.
 */
public final class SigningView {

    public static final String NAME = "signing-view";
    public static final String STEPS = "signing-steps";
    public static final String WHERE = "signing-where";
    public static final String GATES = "signing-gates";
    public static final String BEGIN = "signing-begin";
    public static final String BACK = "signing-back";
    public static final String WHY = "signing-why";
    public static final String DONE = "signing-done";

    /** the four steps */
    public enum Step {
        TARGET, CLUB, HIM, DONE
    }

    private SigningView() {
    }

    /** SIGN-FOLLOW: the view's state on this man, from the save ({@code game.signingSteps}); a fresh one when none */
    private static SigningStepState state(SaveGame save, Club buyer, Player man) {
        for (SigningStepState s : save.getSigningSteps()) {
            if (buyer.getId().equals(s.getBuyer()) && man.getId().equals(s.getMan())) {
                return s;
            }
        }
        return new SigningStepState(buyer.getId(), man.getId());
    }

    /** keeps {@code st} in the save while it holds something, drops it once it is empty again */
    private static void keep(SaveGame save, SigningStepState st) {
        List<SigningStepState> all = save.getSigningSteps();
        if (st.isEmpty()) {
            all.remove(st);
        } else if (!all.contains(st)) {
            all.add(st);
        }
    }

    private static Club sellerOf(SaveGame save, Club buyer, Player man) {
        Long id = man != null && man.getPerson() != null ? man.getPerson().getCurrentClubId() : null;
        Club seller = id != null && save != null ? save.getClubById(id) : null;
        return seller != null && buyer != null && buyer.getId() != null && !buyer.getId().equals(seller.getId())
                ? seller : null;
    }

    /** @return the step the signing of {@code man} is at (the club route, or the free-man route which has no step 2) */
    public static Step step(SaveGame save, Club buyer, Player man) {
        SigningStepState st = state(save, buyer, man);
        if (sellerOf(save, buyer, man) != null) {
            BidTalk t = BidTalks.find(save, buyer, man);
            if (t != null && t.isDone()) {
                return Step.DONE;
            }
            if (t != null && t.awaitsTerms()) {
                return Step.HIM;
            }
            return st.isBegun() || t != null && (t.getAnswer() != null || t.getCounter() != null) ? Step.CLUB : Step.TARGET;
        }
        if (Signings.SENT.equals(st.getResult()) || Signings.openOffer(save, buyer.getId(), man.getId()) != null) {
            return Step.DONE;
        }
        return st.getDraft() != null ? Step.HIM : Step.TARGET;
    }

    /**
     * @return the Signing view for the player's club on {@code man}, or null when the club is not the player's
     */
    public static VisTable view(SaveGame save, Club buyer, Player man, LocalDateTime today, RandomSource root,
            Runnable refresh) {
        return view(save, buyer, man, today, root, refresh, (Consumer<LetterTokens.Target>) null);
    }

    /**
     * SIGN-FOLLOW: the same, with the names in the where line (his club, its league and country) as links that open
     * their pages through {@code menu} (a null menu leaves them plain)
     */
    public static VisTable view(SaveGame save, Club buyer, Player man, LocalDateTime today, RandomSource root,
            Runnable refresh, MainMenuManager menu) {
        return view(save, buyer, man, today, root, refresh, MarkedText.via(menu));
    }

    /** the view with {@code open} as what a click on a name in the where line does (null: plain text) */
    static VisTable view(SaveGame save, Club buyer, Player man, LocalDateTime today, RandomSource root,
            Runnable refresh, Consumer<LetterTokens.Target> open) {
        if (save == null || buyer == null || buyer.getId() == null || man == null || man.getId() == null
                || man.getPerson() == null || today == null || !Shortlists.isHuman(save, buyer)) {
            return null;
        }
        LocalDate day = today.toLocalDate();
        SigningStepState st = state(save, buyer, man);
        Club seller = sellerOf(save, buyer, man);
        Step step = step(save, buyer, man);
        String name = CandidateSourcesText.name(man.getPerson());
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel head = WrapLabel.wrapped(LanguageModLoader.format("signux01_title", name));
        head.setColor(UiTheme.color("text.heading"));
        t.add(head).left().growX().row();
        VisLabel steps = WrapLabel.wrapped(stepsLine(step, seller == null));
        steps.setName(STEPS);
        steps.setColor(UiTheme.color("accent"));
        t.add(steps).left().growX().row();
        t.add(MarkedText.line(save, where(save, buyer, seller, man, step, name), "text.secondary", WHERE, open)).left()
                .growX().row();
        if (step != Step.HIM || seller != null) { // UXP-31: the era's form of the deal (the free man's is in his form)
            VisLabel era = line(SigningNote.eraForm(save, buyer, seller, day), "text.muted");
            era.setName(SigningForm.ERA_FORM);
            t.add(era).left().growX().row();
        }
        switch (step) {
            case TARGET:
                target(t, save, buyer, seller, man, today, st, refresh);
                break;
            case CLUB:
                VisTable bid = BidForm.form(save, buyer, man, today, root, refresh);
                if (bid != null) {
                    t.add(bid).left().growX().row();
                }
                t.add(back(() -> {
                    st.setBegun(false);
                    keep(save, st);
                }, refresh)).left().row();
                break;
            case HIM:
                if (seller != null) {
                    VisTable terms = BidForm.form(save, buyer, man, today, root, refresh);
                    if (terms != null) {
                        t.add(terms).left().growX().row();
                    }
                } else {
                    t.add(SigningForm.form(save, buyer, man, st.getDraft(), st.getResult(), today, root, r -> {
                        st.setResult(r);
                        if (Signings.SENT.equals(r)) {
                            st.setDraft(null);
                        }
                        keep(save, st);
                        refresh.run();
                    }, () -> {
                        st.setDraft(null);
                        st.setResult(null);
                        keep(save, st);
                        refresh.run();
                    }, refresh)).left().growX().row();
                }
                break;
            default:
                if (seller != null) {
                    VisTable done = BidForm.form(save, buyer, man, today, root, refresh);
                    if (done != null) {
                        t.add(done).left().growX().row();
                    }
                } else {
                    VisLabel done = WrapLabel.wrapped(LanguageModLoader.getValue("signux01_done_free"));
                    done.setName(DONE);
                    done.setColor(UiTheme.color("state.positive"));
                    t.add(done).left().growX().row();
                }
                break;
        }
        return t;
    }

    /** "1 Target > [2 Talks with his club] > ...": the current step in brackets, step 2 marked when a free man skips it */
    static String stepsLine(Step step, boolean free) {
        String[] keys = { "signux01_step_target", "signux01_step_club", "signux01_step_him", "signux01_step_done" };
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < keys.length; i++) {
            String label = (i + 1) + " " + LanguageModLoader.getValue(keys[i]);
            if (free && i == 1) {
                label += " " + LanguageModLoader.getValue("signux01_step_skipped");
            }
            out.append(i == step.ordinal() ? LanguageModLoader.format("signux01_step_current", label) : label);
            if (i < keys.length - 1) {
                out.append("  >  ");
            }
        }
        return out.toString();
    }

    /** where things stand, in words, and why */
    private static String where(SaveGame save, Club buyer, Club seller, Player man, Step step, String plain) {
        String name = LetterTokens.player(man, plain); // UXP-31: the man is a link too
        String stars = FairOffer.starsText(man);
        if (seller == null) {
            switch (step) {
                case HIM:
                    return LanguageModLoader.format("signux01_where_him_free", name);
                case DONE:
                    return LanguageModLoader.format("signux01_where_done_free", name);
                default:
                    return LanguageModLoader.format("signux01_where_target_free", name);
            }
        }
        BidTalk t = BidTalks.find(save, buyer, man);
        String club = LetterTokens.club(seller); // SIGN-FOLLOW: his club, its league and country are links
        switch (step) {
            case CLUB:
                if (t != null && t.isWalked()) {
                    return LanguageModLoader.format("signux01_where_club_walked", name);
                }
                if (t != null && t.getCounter() != null) {
                    return LanguageModLoader.format("signux01_where_club_more", club, stars) + place(save, seller);
                }
                return LanguageModLoader.format("signux01_where_club", club, name, stars) + place(save, seller);
            case HIM:
                return LanguageModLoader.format("signux01_where_him_club", club, name);
            case DONE:
                return LanguageModLoader.format("signux01_where_done_club", name, club);
            default:
                return LanguageModLoader.format("signux01_where_target_club", name, club, stars) + place(save, seller);
        }
    }

    /** " Everton play in the First Division, England.": where his club stands (marked names); empty when unknown */
    static String place(SaveGame save, Club seller) {
        League league = Leagues.of(save, seller);
        Country country = seller.getCountry();
        String club = LetterTokens.club(seller);
        if (league != null && country != null) {
            return " " + LanguageModLoader.format("signfollow_where_place", club,
                    LetterTokens.league(league, league.getName()), LetterTokens.country(country, country.getCommonName()));
        }
        if (country != null) {
            return " " + LanguageModLoader.format("signfollow_where_country", club,
                    LetterTokens.country(country, country.getCommonName()));
        }
        return "";
    }

    /** step 1: who he is, the era's gates with their whys, and the one Begin button (greyed with a why when it cannot) */
    private static void target(VisTable t, SaveGame save, Club buyer, Club seller, Player man, LocalDateTime today,
            SigningStepState st, Runnable refresh) {
        LocalDate day = today.toLocalDate();
        String blocked = null;
        VisTable gates = new VisTable(true);
        gates.setName(GATES);
        String era = Signings.whyNoProfessional(buyer, day);
        if (era != null) {
            gates.add(line(LanguageModLoader.getValue(era), "text.muted")).left().growX().row();
        }
        if (seller != null) {
            AskingPrice.Ask ask = AskingPrice.of(save, seller, man, day);
            if (ask.why() != null) {
                gates.add(line(LanguageModLoader.format("gp01a_label_line", ask.why()),
                        ask.willNotSell() ? "state.negative" : "text.secondary")).left().growX().row();
            }
            if (ask.pence() == null) {
                blocked = ask.why() != null ? ask.why() : LanguageModLoader.getValue("signux01_no_price");
            }
            for (TransferGates.Gate g : TransferGates.check(man, seller, buyer, day).gates()) {
                gates.add(line(LanguageModLoader.format(g.passed() ? "signux01_gate_open" : "signux01_gate_shut", g.why()),
                        g.passed() ? "text.muted" : "state.negative")).left().growX().row();
                if (!g.passed() && blocked == null) {
                    blocked = g.why();
                }
            }
        }
        String why = Signings.whyNot(save, buyer, man, day);
        if (why != null && !Signings.bidRoute(why)) {
            String text = LanguageModLoader.getValue(why);
            gates.add(line(text, "state.negative")).left().growX().row();
            blocked = text;
        }
        t.add(gates).left().growX().row();
        VisTextButton begin = new VisTextButton(LanguageModLoader.getValue("signux01_begin"));
        begin.setName(BEGIN);
        begin.setDisabled(blocked != null);
        begin.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!begin.isDisabled()) {
                    begin(save, buyer, man, today, st);
                    refresh.run();
                }
            }
        });
        UiTooltips.whyOff(begin, "signux01_begin_off_tip", "signux01_begin_tip");
        t.add(begin).left().row();
        if (blocked != null) {
            VisLabel w = line(LanguageModLoader.format("signux01_begin_off", blocked), "state.negative");
            w.setName(WHY);
            t.add(w).left().growX().row();
        }
        t.add(line(LanguageModLoader.getValue("signux01_undo"), "text.muted")).left().growX().row();
    }

    private static void begin(SaveGame save, Club buyer, Player man, LocalDateTime today, SigningStepState st) {
        if (sellerOf(save, buyer, man) != null) {
            st.setBegun(true);
            keep(save, st);
            return;
        }
        Offer last = Signings.lastOffer(save, buyer.getId(), man.getId());
        st.setDraft(Signings.redraft(save, buyer, man, last, today));
        NegotiationView.applyDefault(save, buyer, man, st.getDraft(), last, today);
        st.setResult(null);
        keep(save, st);
    }

    private static VisTextButton back(Runnable action, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("signux01_back"));
        b.setName(BACK);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                refresh.run();
            }
        });
        return b;
    }

    private static VisLabel line(String text, String color) {
        VisLabel l = WrapLabel.wrapped(text);
        l.setColor(UiTheme.color(color));
        return l;
    }
}
