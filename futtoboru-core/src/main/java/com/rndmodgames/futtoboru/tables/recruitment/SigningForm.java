package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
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
import com.rndmodgames.futtoboru.engine.recruitment.AiOffers;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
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
    /** TRF-08: actor name of the signing-on limit line */
    public static final String SIGNING_ON_CAP = "signing-on-cap";
    /** TRF-09: the line under a fee from a club of another money: the original fee and the day's rate */
    public static final String FEE_ORIGINAL = "fee-original";
    /** GP-01c: the name of an AI club's bid's why line */
    public static final String OFFER_WHY = "offer-why";

    /** BUG-05: the last answer to each counter-offer (shown on the row; not saved) */
    static final String APPROACH_LINE = "approach-line";
    static final String APPROACH_ANSWER = "approach-answer";
    static final java.util.Map<Long, String> ANSWERS = new java.util.HashMap<>();
    /** BUG-05: shows a toast (set by the game screen) */
    private static Consumer<String> toaster;

    public static void setToaster(Consumer<String> toast) {
        toaster = toast;
    }

    /** UXP-17: opens the page of a marked name (the game screen sets it); null leaves the line plain */
    private static Consumer<com.rndmodgames.futtoboru.engine.messages.LetterTokens.Target> opener;

    public static void setOpener(Consumer<com.rndmodgames.futtoboru.engine.messages.LetterTokens.Target> open) {
        opener = open;
    }

    private SigningForm() {
    }

    public static VisTable form(SaveGame save, Club club, Player man, Offer draft, String result, LocalDateTime today,
            RandomSource root, Consumer<String> sent, Runnable cancel, Runnable refresh) {
        VisTable t = card("signing-terms-card"); // UXP-31: four cards in a CardFlow: the deal, the terms, the views, the offer
        VisTable deal = card("signing-deal-card");
        VisTable views = card("signing-views-card");
        VisTable offer = card("signing-offer-card");
        VisLabel heading = new WrapLabel(LanguageModLoader.format("signing_form_title",
                CandidateSourcesText.name(man.getPerson())));
        heading.setColor(UiTheme.color("text.heading"));
        deal.add(heading).left().colspan(4).row();
        dealLines(deal, save, club, man, today.toLocalDate());
        VisLabel band = new WrapLabel(LanguageModLoader.format("signing_form_band",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(Committee.bandWeekly(club))));
        band.setColor(UiTheme.color("text.muted"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(band, "negotiation_help_band");
        deal.add(band).left().colspan(4).row();
        // RULE-WAGE: the League's maximum wage, when one binds the club
        java.math.BigDecimal cap = Signings.wageCap(save, club, today.toLocalDate());
        if (cap != null) {
            VisLabel capLine = new WrapLabel(com.rndmodgames.futtoboru.engine.contracts.WageCap.line(cap));
            capLine.setName("wage-cap");
            capLine.setColor(UiTheme.color("text.secondary"));
            deal.add(capLine).left().colspan(4).row();
        }

        t.add(new WrapLabel(text("signing_form_kind"))).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_amateur"), () -> Signings.setKind(draft, false), refresh), "signing_kind_amateur")).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_professional"), () -> Signings.setKind(draft, true), refresh), "signing_kind_professional")).left();
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(button(text("signing_kind_semi"), () -> Signings.setSemiProfessional(draft), refresh), "signing_kind_semi")).left();
        String kindKey = draft.isSemiProfessional() ? "signing_kind_semi"
                : draft.isProfessional() ? "signing_kind_professional" : "signing_kind_amateur";
        VisLabel kind = new WrapLabel(text(kindKey));
        kind.setColor(UiTheme.color("accent"));
        t.add(kind).left().row();
        help(t, "rec_read_help_kind");


        if (draft.isPaid()) {
            VisLabel wageLabel = new WrapLabel(LanguageModLoader.format("signing_form_wage", termsMoney(draft.getWeeklyPence())));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(wageLabel, "negotiation_help_wage");
            t.add(wageLabel).left();
            t.add(button(LanguageModLoader.format("negotiation_step_less", termsMoney(STEP * 12)),
                    () -> Signings.stepWage(draft, -STEP), refresh)).left();
            t.add(button(LanguageModLoader.format("negotiation_step_more", termsMoney(STEP * 12)),
                    () -> Signings.stepWage(draft, STEP), refresh)).left();
            t.add(button(LanguageModLoader.format("negotiation_step_more", termsMoney(BIG_STEP * 12)),
                    () -> Signings.stepWage(draft, BIG_STEP), refresh)).left().row();
            help(t, "rec_read_help_wage");
            int typical = SigningForecast.estimatedAsk(save, club, man, today.toLocalDate());
            if (draft.isSemiProfessional()) {
                typical = (int) Math.ceil(typical * com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.SEMI_SHARE);
            }
            int ask = SigningForecast.about(typical);
            t.add(expects(typical)).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            t.add(voteRisk(save, club, draft)).left().colspan(4).row();
            int suggested = NegotiationView.suggestedPence(ask, club);
            VisTextButton his = button(LanguageModLoader.format("negotiation_his_ask", termsMoney(suggested)),
                    () -> Signings.stepWage(draft, suggested / 12 - draft.getWeeklyPence() / 12), refresh);
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(his, "negotiation_help_his_ask");
            t.add(his).left().colspan(4).row();
            t.add(askVersusOffer(save, club, draft, ask)).left().colspan(4).row();
            // R-07f: the vote risk and his likely answer before the terms go
            VisLabel forecast = new WrapLabel(forecastText(save, club, man, draft, today));
            forecast.setWrap(true);
            forecast.setColor(UiTheme.color("text.secondary"));
            t.add(forecast).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            t.add(new WrapLabel(draft.getSummerPence() > 0
                    ? LanguageModLoader.format("signing_form_summer", termsMoney(draft.getSummerPence()))
                    : text("signing_form_no_summer"))).left();
            t.add(button(text("signing_toggle"), () -> Signings.toggleSummer(draft), refresh)).left().colspan(3).row();
            help(t, "rec_read_help_summer");
            t.add(new WrapLabel(draft.getJob() != null
                    ? LanguageModLoader.format("signing_form_job", text(Signings.jobKey(draft.getJob())),
                            termsMoney(draft.getJobPence()))
                    : text("signing_form_no_job"))).left();
            t.add(button(text("signing_change"), () -> Signings.nextJob(draft), refresh)).left().colspan(3).row();
            help(t, "rec_read_help_job");
            VisLabel signingOn = new WrapLabel(LanguageModLoader.format("signing_form_signing_on", termsMoney(draft.getSigningOnPence())));
            com.rndmodgames.futtoboru.ui.UiTooltips.term(signingOn, "signing_form_signing_on"); // QOL-06
            t.add(signingOn).left();
            java.time.LocalDate day = today.toLocalDate();
            t.add(button(text("signing_less"), () -> Signings.stepSigningOn(draft, -SIGNING_ON_STEP, club, day), refresh)).left();
            t.add(button(text("signing_more"), () -> Signings.stepSigningOn(draft, SIGNING_ON_STEP, club, day), refresh)).left()
                    .colspan(2).row();
            // TRF-08: the signing-on limit of the club's market (or that there is none), when the term exists
            String signOnCap = com.rndmodgames.futtoboru.engine.recruitment.TransferTerms.capLine(club, day);
            if (signOnCap != null) {
                VisLabel capOn = new WrapLabel(signOnCap);
                capOn.setName(SIGNING_ON_CAP);
                capOn.setWrap(true);
                capOn.setColor(UiTheme.color("text.secondary"));
                t.add(capOn).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            }
            help(t, "rec_read_help_signing_on");
        } else {
            t.add(new WrapLabel(LanguageModLoader.format("signing_form_expenses", termsMoney(draft.getExpensesPence()))))
                    .left();
            t.add(button(text("signing_less"), () -> Signings.stepExpenses(draft, -EXPENSES_STEP), refresh)).left();
            t.add(button(text("signing_more"), () -> Signings.stepExpenses(draft, EXPENSES_STEP), refresh)).left()
                    .colspan(2).row();
            help(t, "rec_read_help_expenses");
        }
        fairOffer(t, save, club, man, draft, today, root, refresh);
        com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Read read = com.rndmodgames.futtoboru.engine.recruitment.FairOffer
                .termsRead(save, club, man, draft, today.toLocalDate(), root);
        SigningNote.ClubRead clubRead = SigningNote.clubRead(save, club, draft);
        views(views, read, clubRead);
        talks(t, save, club, man, draft, refresh);
        VisLabel terms = new WrapLabel(Signings.terms(draft));
        terms.setWrap(true);
        terms.setColor(UiTheme.color("text.secondary"));
        t.add(terms).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        if (result != null) {
            VisLabel r = new WrapLabel(text(Signings.resultKey(result)));
            r.setColor(UiTheme.color("state.injured"));
            offer.add(r).left().colspan(4).row();
            String whyKey = NegotiationView.resultWhyKey(result, save, club, draft.getWeeklyPence());
            if (whyKey != null) {
                VisLabel why = new WrapLabel(LanguageModLoader.format(whyKey, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(Committee.bandWeekly(club))));
                why.setWrap(true);
                why.setName("negotiation-why");
                why.setColor(UiTheme.color("text.secondary"));
                offer.add(why).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            }
        }
        VisLabel note = new WrapLabel(SigningNote.note(CandidateSourcesText.name(man.getPerson()), read, clubRead));
        note.setWrap(true);
        note.setName(NOTE);
        note.setColor(UiTheme.color("text.secondary"));
        VisTable buttons = new VisTable(true);
        VisTextButton send = new VisTextButton(text("signing_send"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(send, "tip_ux_signing_send");
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sent.accept(Signings.send(save, club, copy(draft), today, root));
            }
        });
        send.setName(SEND);
        buttons.add(send).left();
        VisTextButton walk = button(text("uxp31_walk"), () -> { }, cancel);
        walk.setName(WALK);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(walk, "uxp31_walk_tip");
        buttons.add(walk).left();
        offer.add(buttons).left().colspan(4).row();
        offer.add(note).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        VisLabel walkWhy = new WrapLabel(text("uxp31_walk_why"));
        walkWhy.setWrap(true);
        walkWhy.setColor(UiTheme.color("text.muted"));
        offer.add(walkWhy).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        VisTable page = new VisTable(true);
        page.setName(PAGE);
        page.add(new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md")).with(deal).with(t).with(views).with(offer))
                .left().growX().row();
        return page;
    }

    public static final String PAGE = "signing-page";
    public static final String VIEWS_MAN = FairOfferView.ODDS;
    public static final String VIEWS_CLUB = "signing-club-view";
    public static final String NOTE = "signing-note";
    public static final String SEND = "signing-send";
    public static final String WALK = "signing-walk";
    public static final String DEAL_LINE = "signing-deal-line";
    public static final String ERA_FORM = "signing-era-form";

    private static VisTable card(String name) {
        VisTable c = new VisTable(true);
        c.setName(name);
        c.defaults().left();
        return c;
    }

    /** UXP-31: the man and the clubs as links, and the era's form of the deal, in the deal card */
    private static void dealLines(VisTable deal, SaveGame save, Club club, Player man, LocalDate day) {
        Long id = man.getPerson() != null ? man.getPerson().getCurrentClubId() : null;
        Club seller = id != null && save != null ? save.getClubById(id) : null;
        if (seller != null && seller.getId() != null && seller.getId().equals(club.getId())) {
            seller = null;
        }
        String name = CandidateSourcesText.name(man.getPerson());
        String marked = seller == null
                ? LanguageModLoader.format("uxp31_deal_free", com.rndmodgames.futtoboru.engine.messages.LetterTokens.player(man, name),
                        com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(club))
                : LanguageModLoader.format("uxp31_deal_held", com.rndmodgames.futtoboru.engine.messages.LetterTokens.player(man, name),
                        com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(seller),
                        com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(club));
        deal.add(com.rndmodgames.futtoboru.tables.widgets.MarkedText.line(save, marked, "text.secondary", DEAL_LINE, opener))
                .left().colspan(4).growX().row();
        VisLabel form = new WrapLabel(SigningNote.eraForm(save, club, seller, day));
        form.setName(ERA_FORM);
        form.setWrap(true);
        form.setColor(UiTheme.color("text.secondary"));
        deal.add(form).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
    }

    /** UXP-31: his view and the club's view of the terms in the form, each a word, stars and a why line */
    private static void views(VisTable views, com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Read read,
            SigningNote.ClubRead club) {
        views.add(viewBlock(VIEWS_MAN, "uxp31_man_head", SigningNote.manView(read), SigningNote.manStars(read), read.why(), FairOfferView.WHY))
                .left().colspan(4).row();
        views.add(viewBlock(VIEWS_CLUB, "uxp31_club_head", SigningNote.clubView(club), club.stars(), club.why(), "signing-club-why"))
                .left().colspan(4).row();
    }

    private static VisTable viewBlock(String name, String headKey, String word, int stars, String why, String whyName) {
        VisTable v = new VisTable(true);
        v.setName(name);
        VisLabel head = new WrapLabel(text(headKey));
        head.setColor(UiTheme.color("text.heading"));
        v.add(head).left().colspan(2).row();
        VisLabel w = new WrapLabel(word);
        w.setColor(UiTheme.color(stars >= 4 ? "state.positive" : "state.warning"));
        v.add(w).left();
        v.add(PerceptionCard.stars(PerceptionStars.whole(stars))).left().row();
        VisLabel y = new WrapLabel(why);
        y.setWrap(true);
        y.setName(whyName);
        y.setColor(UiTheme.color("text.secondary"));
        v.add(y).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        return v;
    }

    /** the approaches to the club's men and the registrations pending (an empty table when there are none) */
    public static VisTable approaches(SaveGame save, Club club, LocalDateTime today, Runnable refresh) {
        VisTable t = new VisTable(true);
        List<Approach> open = Poaching.open(save, club);
        if (!open.isEmpty()) {
            VisLabel h = new WrapLabel(text("poach_heading"));
            h.setColor(UiTheme.color("text.heading"));
            t.add(h).left().row();
            for (Approach a : open) {
                t.add(approachActions(save, a, today, refresh)).left().row();
            }
        }
        List<Registration> pending = Registrations.pending(save, club);
        if (!pending.isEmpty()) {
            VisLabel h = new WrapLabel(text("signing_pending_heading"));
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
                VisLabel l = new WrapLabel(LanguageModLoader.format("signing_pending_line",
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
        // UXP-17: the man and the rival club are links (marked names, opened through the game's menu)
        String manMark = p != null ? com.rndmodgames.futtoboru.engine.messages.LetterTokens.player(p, name) : name;
        String rivalMark = rival != null ? com.rndmodgames.futtoboru.engine.messages.LetterTokens.club(rival) : "?";
        com.badlogic.gdx.scenes.scene2d.Actor line = com.rndmodgames.futtoboru.tables.widgets.MarkedText.line(save,
                LanguageModLoader.format("poach_line", manMark, rivalMark,
                        termsMoney(TransferMoney.pence(rival, own, a.getOfferedPence())),
                        GameFormat.mediumDate(a.getDue().toLocalDate())), "text.primary", APPROACH_LINE, opener);
        // SHEET1888-a: a wrapped line with a width, so a long letter line can never widen the screen
        t.add(line).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
        if (!a.isOpen()) {
            String doneKey = Approach.STAYED.equals(a.getStatus()) ? "poach_done_stayed" : "poach_done_left";
            VisLabel done = new WrapLabel(text(doneKey));
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        t.row(); // NEG-UX: the buttons and the context under the line, so a long letter line cannot squash them
        // TRF-18 (D46): can he go, and how keen he is (our own man: sure stars); the fee has its own line below
        com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict.Verdict verdict = save != null
                ? com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict.approach(save, a, today.toLocalDate())
                : null;
        if (verdict != null) {
            t.add(MarketWords.line(verdict, 0, null, null)).left().colspan(4).row();
        }
        if (a.getFeePence() != null) {
            feeActions(save, t, a, today, refresh);
            return t;
        }
        String note = counterNote(save, own, p, a);
        if (note != null) {
            VisLabel n = new WrapLabel(note);
            n.setWrap(true);
            n.setName("negotiation-counter-note");
            n.setColor(UiTheme.color("text.secondary"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(n, "negotiation_help_counter");
            t.add(n).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        String answer = ANSWERS.get(a.getId());
        if (answer != null) {
            VisLabel r = new WrapLabel(answer);
            r.setWrap(true);
            r.setName(APPROACH_ANSWER);
            r.setColor(UiTheme.color("accent"));
            t.add(r).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        if (a.getCounterPence() != null) {
            VisLabel c = new WrapLabel(LanguageModLoader.format("poach_countered", termsMoney(a.getCounterPence())));
            c.setWrap(true);
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        } else if (a.isReleased()) {
            VisLabel c = new WrapLabel(text("poach_released"));
            c.setWrap(true);
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        int counter = TransferMoney.pence(rival, own, a.getOfferedPence()) + COUNTER_OVER * 12; // TRF-09: our money
        t.add(noted("approach-counter", "uxp15b_poach_counter", LanguageModLoader.format("poach_counter",
                termsMoney(counter)), // UXP-15b: what each answer does, under its button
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
        t.add(noted("approach-let-go", "uxp15b_poach_let_go", text("poach_let_go"), () -> Poaching.letGo(a),
                refresh)).left().top();
        return t;
    }

    /**
     * RULE-FEE (retain and transfer, from 1893): the fee the rival offers, the rule (he cannot go without our consent)
     * and the League's limit when one is in force; Accept the fee / Ask more / Refuse, and what was done.
     */
    static void feeActions(SaveGame save, VisTable t, Approach a, LocalDateTime today, Runnable refresh) {
        // TRF-09: a fee from a club of another money reads in ours, the original and the day's rate under it
        Club buyer = save != null ? save.getClubById(a.getClub()) : null;
        Club seller = save != null ? save.getClubById(a.getOwnClub()) : null;
        LocalDate day = today.toLocalDate();
        java.util.function.IntFunction<String> fee = pence -> TransferMoney.sellerText(buyer, seller, pence, day);
        if (a.isOffer() && a.getWhy() != null) {
            // GP-01c: an AI club's bid says why it wants him
            VisLabel why = new WrapLabel(a.getWhy());
            why.setName(OFFER_WHY);
            why.setWrap(true);
            t.add(why).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        VisLabel offer = new WrapLabel(LanguageModLoader.format("fee_line", fee.apply(a.getFeePence())));
        offer.setName("fee-line");
        offer.setWrap(true);
        String original = TransferMoney.whyLine(buyer, seller, a.getFeePence(), day);
        // TRF-18: the fee in our money, the original in theirs on hover
        com.rndmodgames.futtoboru.ui.UiTooltips.tipText(offer, original != null
                ? text("fee_line_tip") + "\n" + original : text("fee_line_tip"));
        // POL-07: and theirs inline, small, so the hover is not the only way to read it
        com.rndmodgames.futtoboru.engine.finances.ForeignMoney pair = TransferMoney.sellerPair(buyer, seller,
                a.getFeePence(), day);
        t.add(com.rndmodgames.futtoboru.tables.ForeignMoneyCell.sentence(offer, pair != null ? pair.theirs() : null,
                UiTheme.size("text.wrap.narrow"))).left().colspan(4).row();
        if (original != null) {
            VisLabel o = new WrapLabel(original);
            o.setName(FEE_ORIGINAL);
            o.setWrap(true);
            o.setColor(UiTheme.color("text.secondary"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(o, "trf09_fee_original_tip");
            t.add(o).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        String cap = com.rndmodgames.futtoboru.engine.recruitment.TransferFees.capLine(today.toLocalDate());
        if (cap != null) {
            VisLabel c = new WrapLabel(cap);
            c.setName("fee-cap");
            c.setWrap(true);
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        String answer = ANSWERS.get(a.getId());
        if (answer != null) {
            VisLabel r = new WrapLabel(answer);
            r.setWrap(true);
            r.setColor(UiTheme.color("accent"));
            t.add(r).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        if (a.getAskedFeePence() != null) {
            VisLabel c = new WrapLabel(LanguageModLoader.format("fee_asked", fee.apply(a.getAskedFeePence())));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(4).row();
        } else if (a.isReleased()) {
            VisLabel c = new WrapLabel(text("fee_accepted"));
            c.setColor(UiTheme.color("text.secondary"));
            t.add(c).left().colspan(4).row();
        }
        int base = a.getAskedFeePence() != null ? a.getAskedFeePence() : a.getFeePence();
        int ask = com.rndmodgames.futtoboru.engine.recruitment.TransferFees.askStep(base);
        VisTable buttons = new VisTable(true);
        if (a.isOffer()) {
            // GP-01c: accept moves him now, ask more is answered at once, "will not sell" holds
            java.util.function.Consumer<String> say = said -> {
                ANSWERS.put(a.getId(), said);
                if (toaster != null) {
                    toaster.accept(said);
                }
            };
            buttons.add(noted("fee-accept", "uxp15b_fee_accept_offer", text("fee_accept"),
                    () -> say.accept(AiOffers.accept(save, a, today)), refresh)).left().top();
            buttons.add(noted("fee-ask", "uxp15b_fee_ask", LanguageModLoader.format("fee_ask", fee.apply(ask)),
                    () -> say.accept(AiOffers.counter(save, a, ask, today)), refresh)).left().top();
            buttons.add(noted("fee-will-not-sell", "uxp15b_fee_will_not_sell", text("gp01c_will_not_sell_button"),
                    () -> say.accept(AiOffers.willNotSell(save, a, today)), refresh)).left().top();
            t.add(buttons).left().colspan(4).row();
            return;
        }
        buttons.add(noted("fee-accept", "uxp15b_fee_accept", text("fee_accept"), () -> Poaching.letGo(a), refresh))
                .left().top();
        buttons.add(noted("fee-ask", "uxp15b_fee_ask", LanguageModLoader.format("fee_ask", fee.apply(ask)), () -> {
            String result = Poaching.askFee(save, a, ask, day);
            String said = Poaching.askAnswer(result, fee.apply(ask), day);
            ANSWERS.put(a.getId(), said);
            if (toaster != null) {
                toaster.accept(said);
            }
        }, refresh)).left().top();
        buttons.add(noted("fee-refuse", "uxp15b_fee_refuse", text("fee_refuse"), () -> Poaching.refuseFee(a), refresh))
                .left().top();
        t.add(buttons).left().colspan(4).row();
    }

    /**
     * NEG-UX: what the counter-offer button will do: his wage with us against the rival's, and whether the counter
     * stays inside the band you may agree alone or goes to the committee. Null when the man is not found.
     */
    static String counterNote(SaveGame save, Club own, Player p, Approach a) {
        if (own == null || p == null || p.getId() == null || own.getContractForPlayer(p.getId()) == null) {
            return null;
        }
        int now = com.rndmodgames.futtoboru.data.ContractBand.shillings(
                own.getContractForPlayer(p.getId()).getWeeklyWage()) * 12;
        int offered = TransferMoney.pence(save.getClubById(a.getClub()), own, a.getOfferedPence()); // TRF-09
        int counter = offered + COUNTER_OVER * 12;
        String key = Committee.previewWage(save, own, Shortlists.pounds(counter), true).voted()
                ? "negotiation_counter_vote" : "negotiation_counter_alone";
        return LanguageModLoader.format(key, money(now), money(offered), money(counter),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(Committee.bandWeekly(own)));
    }

    /**
     * NEG-UX: "He asks about 35s a week; you offer 30s: short of it" with its stars, then the club's means against its
     * wage bill with this wage (words; the figures when the player asked for figures).
     */
    static VisTable askVersusOffer(SaveGame save, Club club, Offer draft, int askShillings) {
        VisTable v = new VisTable(true);
        v.setName("negotiation-versus");
        NegotiationView.Standing st = NegotiationView.standing(draft.getWeeklyPence(), askShillings);
        if (st != null) {
            VisLabel l = new WrapLabel(LanguageModLoader.format("negotiation_versus", money(askShillings * 12),
                    money(draft.getWeeklyPence()), text(st.wordKey())));
            l.setColor(UiTheme.color(st.halves() >= 6 ? "state.positive" : "state.warning"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(l, "negotiation_help_versus");
            v.add(l).left();
            v.add(PerceptionCard.stars(st.rating())).left().row();
        }
        NegotiationView.Means m = NegotiationView.means(save, club, draft.getWeeklyPence());
        if (m != null) {
            String line = text(m.key());
            if (GameOptions.showFigures()) {
                line = LanguageModLoader.format("negotiation_means_figures", line, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(m.means()),
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(m.room()));
            }
            VisLabel l = new WrapLabel(line);
            l.setWrap(true);
            l.setColor(UiTheme.color("negotiation_means_beyond".equals(m.key()) ? "state.warning" : "text.secondary"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(l, "negotiation_help_means");
            v.add(l).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        return v;
    }

    /** R-07f: "He asks about 35s a week. Above the band: a vote, likely refused. He would likely ask for more." */
    static String forecastText(SaveGame save, Club club, Player man, Offer draft, LocalDateTime today) {
        SigningForecast.Forecast f = SigningForecast.of(save, club, man, draft.getWeeklyPence(), today.toLocalDate(),
                draft.isSemiProfessional());
        StringBuilder line = new StringBuilder(LanguageModLoader.format("signing_likely_asks",
                money(f.aboutShillings() * 12)));
        line.append(' ').append(text(f.voteKey()));
        if (f.shortOfMenLine() != null) {
            line.append(' ').append(f.shortOfMenLine()); // MEANS-01
        }
        if (GameOptions.showFigures() && (f.yes() + f.no()) > 0) {
            line.append(' ').append(LanguageModLoader.format("signing_band_votes", GameFormat.integer(f.yes()),
                    GameFormat.integer(f.no())));
        }
        return line.toString(); // SIGN-UX-02: his likely answer is the fair-offer band under the terms (FairOffer)
    }

    /**
     * SIGN-UX-02: "Make a fair offer" (his usual wage held to the committee's band, or the usual expenses), the length
     * of the engagement the game gives him, and the likely answer to the terms on the form in words and stars.
     */
    static void fairOffer(VisTable t, SaveGame save, Club club, Player man, Offer draft, LocalDateTime today,
            RandomSource root, Runnable refresh) {
        LocalDate day = today.toLocalDate();
        t.add(FairOfferView.button(() -> com.rndmodgames.futtoboru.engine.recruitment.FairOffer.fairTerms(save, club,
                man, draft, day), refresh)).left().colspan(4).row();
        if (draft.isPaid()) {
            int seasons = com.rndmodgames.futtoboru.engine.recruitment.FairOffer.fairSeasons(club, man, day);
            VisLabel length = new WrapLabel(LanguageModLoader.format("signux02_length_line", LanguageModLoader.format(
                    seasons == 1 ? "signux02_season_one" : "signux02_season_many", seasons)));
            length.setName("fair-length");
            length.setWrap(true);
            length.setColor(UiTheme.color("text.secondary"));
            t.add(length).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
    }

    /** REC-READ: a short muted help line under a term's row, the width of the form */
    public static void help(VisTable t, String key) {
        VisLabel l = new WrapLabel(text(key));
        l.setWrap(true);
        l.setName("terms-help");
        l.setColor(UiTheme.color("text.muted"));
        t.add(l).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
    }

    /** REC-READ: "He expects 9s to 13s a week": his public ask with the spread of a man's hidden wants */
    static VisLabel expects(int typicalAsk) {
        TermsReadout.Band b = TermsReadout.band(typicalAsk);
        VisLabel l = new WrapLabel(LanguageModLoader.format("rec_read_expects", money(b.lo() * 12), money(b.hi() * 12)));
        l.setName("terms-expects");
        l.setWrap(true);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(l, "rec_read_expects_tip");
        return l;
    }

    /** REC-READ: "Committee vote: a close thing, likely refused" with its stars (the chance the wage goes through) */
    static VisTable voteRisk(SaveGame save, Club club, Offer draft) {
        VisTable v = new VisTable(true);
        v.setName("terms-vote-risk");
        TermsReadout.VoteRisk risk = TermsReadout.risk(
                Committee.previewSigning(save, club, Shortlists.pounds(draft.getWeeklyPence())));
        VisLabel l = new WrapLabel(LanguageModLoader.format("rec_read_vote", text(risk.key())));
        l.setColor(UiTheme.color(risk.halves() >= 6 ? "text.secondary" : "state.warning"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(l, "rec_read_vote_tip");
        v.add(l).left();
        v.add(PerceptionCard.stars(risk.rating())).left();
        return v;
    }

    /** CAREER-11: no common tongue with the man: say so, and offer an interpreter (a fee) or his club's secretary */
    private static void talks(VisTable t, SaveGame save, Club club, Player man, Offer draft, Runnable refresh) {
        if (!com.rndmodgames.futtoboru.engine.career.CareerLanguages.barrier(save, club, man.getPerson())) {
            draft.setGoBetween(null);
            return;
        }
        String chosen = draft.getGoBetween();
        VisLabel line = new WrapLabel(LanguageModLoader.format("lang_talks_barrier", CandidateSourcesText.name(man.getPerson())));
        line.setName("language-barrier");
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        t.add(line).left().colspan(4).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        t.add(button(LanguageModLoader.format("lang_talks_alone", checked(chosen == null)), () -> draft.setGoBetween(null),
                refresh)).left().colspan(2);
        t.add(button(LanguageModLoader.format("lang_talks_interpreter", checked(com.rndmodgames.futtoboru.engine.career.CareerLanguages.INTERPRETER.equals(chosen)),
                money(com.rndmodgames.futtoboru.engine.career.CareerLanguages.interpreterFee(save, club, man.getPerson()))), () -> draft.setGoBetween(com.rndmodgames.futtoboru.engine.career.CareerLanguages.INTERPRETER), refresh))
                .left().colspan(2).row();
        if (com.rndmodgames.futtoboru.engine.career.CareerLanguages.goBetweenAvailable(save, club, man.getPerson())) {
            t.add(button(LanguageModLoader.format("lang_talks_secretary", checked(com.rndmodgames.futtoboru.engine.career.CareerLanguages.SECRETARY.equals(chosen))),
                    () -> draft.setGoBetween(com.rndmodgames.futtoboru.engine.career.CareerLanguages.SECRETARY), refresh)).left().colspan(4).row();
        }
    }

    private static String checked(boolean on) {
        return on ? "[x]" : "[ ]";
    }

    private static Offer copy(Offer d) {
        Offer o = new Offer(d.getClub(), d.getPlayer(), d.getKind());
        o.setWeeklyPence(d.getWeeklyPence());
        o.setSummerPence(d.getSummerPence());
        o.setExpensesPence(d.getExpensesPence());
        o.setJob(d.getJob());
        o.setJobPence(d.getJobPence());
        o.setSigningOnPence(d.getSigningOnPence());
        o.setGoBetween(d.getGoBetween()); // CAREER-11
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

    /** UXP-15b: a named button with its one-line consequence under it (three across the letter's reading width) */
    private static VisTable noted(String name, String noteKey, String label, Runnable action, Runnable refresh) {
        VisTextButton b = button(label, action, refresh);
        b.setName(name);
        return com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(b, LanguageModLoader.getValue(noteKey), UiTheme.size("text.wrap") / 3f);
    }

    private static String money(int pence) {
        return Money.format(Shortlists.pounds(pence));
    }

    /** ECO-11: terms pence (the career club's money's 1/240) in that money */
    private static String termsMoney(int pence) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(Shortlists.pounds(pence));
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
