package com.rndmodgames.futtoboru.tables.contracts;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.AdviceWords;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdvice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedListState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-04: the club's retained list (from the Squad screen or the April letter). Each man whose engagement ends this
 * season: retained, with the weekly wage and summer pay offered for next season, or not retained. "Send the terms"
 * sends them; each man answers by letter the next day, and a man who declined can be offered more until 30 April.
 * Undecided men are decided by the committee at the 1 May rollover ({@link ContractManager}). Outside 16-30 April
 * (RET-02a, {@link RetainedListState}) the screen is "The men on our books": a banner and a read-only register.
 * RET-02c: under each man, what the trainer and the committee advise and why ({@link RetainedAdvice}, in words by
 * {@link AdviceWords}), marked where they disagree; the trainer's word on his quality in words and stars (D46); and
 * the two bulk presses "Follow the trainer" / "Follow the committee" ({@link FollowAdvice}). The closed register shows
 * the trainer's word only.
 */
public class RetainedListScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;
    private final VisTable rows = new VisTable(true);
    private final VisLabel statusLabel = new VisLabel();
    /** RET-02c: the advice on each man of the list, by contract, for the build under way */
    private final Map<PlayerContract, RetainedAdvice.Advice> advice = new IdentityHashMap<>();
    private ClubJudges judges;
    /** the advice reasons a voice shows (the design: one or two) */
    static final int REASONS_SHOWN = 2;

    public RetainedListScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.currentClub = club;
    }

    private ContractManager contracts() {
        return game.getGameEngine() != null ? game.getGameEngine().getContractManager() : null;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        ContractManager manager = contracts();
        if (currentClub == null || save == null || manager == null) {
            this.add(new VisLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        int season = manager.runningSeason(save);
        RetainedListState listState = manager.retainedListState();
        readAdvice(save, season);
        if (!listState.offersActions()) {
            buildRegister(manager, save, season, listState); // RET-02a: no control that cannot press
            return;
        }
        boolean open = true;

        VisLabel title = new VisLabel(LanguageModLoader.format("contracts_retained_list_title",
                ContractCalendar.seasonName(season + 1)));
        title.setFontScale(UiTheme.fontScale("heading"));
        com.rndmodgames.futtoboru.ui.UiTooltips.term(title, "contracts_retained_list_title"); // QOL-06
        this.add(title).left().row();
        this.addSeparator(); // U-20: a hairline under the title, as the other screens
        this.row();

        String state = LanguageModLoader.format("contracts_list_open",
                ContractManager.formatDate(ContractCalendar.seasonEnd(season).toLocalDate()));
        VisLabel stateLabel = new VisLabel(state);
        stateLabel.setColor(UiTheme.color("state.positive"));
        this.add(stateLabel).left().row();

        VisLabel hint = new VisLabel(text("contracts_list_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        this.add(hint).left().width(UiTheme.size("text.wrap")).row();

        this.add(new VisLabel(LanguageModLoader.format("contracts_wage_bill",
                Money.format(ContractTerms.wageBill(currentClub, false)),
                Money.format(ContractTerms.wageBill(currentClub, true))))).left().row();

        this.add(bulkBar(manager)).left().row();

        buildRows(manager, open);
        VisScrollPane scroll = UiScroll.vertical(rows);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();

        VisTextButton send = new VisTextButton(text("contracts_send_terms"), UiTheme.style("button.primary"));
        send.setDisabled(!open);
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int sent = manager.sendTerms(currentClub);
                updateDynamicComponents();
                statusLabel.setColor(UiTheme.color(sent > 0 ? "state.positive" : "text.secondary"));
                statusLabel.setText(sent > 0 ? LanguageModLoader.format("contracts_terms_sent", sent)
                        : text("contracts_nothing_to_send"));
            }
        });
        VisTable bottom = new VisTable(true);
        bottom.add(send).left();
        statusLabel.setWrap(true);
        bottom.add(statusLabel).left().width(UiTheme.size("text.wrap"));
        this.add(bottom).left().row();
        this.align(Align.top);
    }

    /**
     * RET-02a: the closed (1 May to 15 April) and settled states, "The men on our books": a banner saying when the
     * list opens and what happens then, and a read-only register. No Retain, Release, stepper or Send.
     */
    private void buildRegister(ContractManager manager, SaveGame save, int season, RetainedListState listState) {
        LocalDate today = save.getGameDate().toLocalDate();
        VisLabel title = new VisLabel(LanguageModLoader.format("retained_books_title",
                ContractCalendar.seasonName(season)));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        this.addSeparator();
        this.row();

        String end = ContractManager.formatDate(ContractCalendar.seasonEnd(season).toLocalDate());
        String banner;
        if (listState == RetainedListState.SETTLED) {
            banner = LanguageModLoader.format("retained_books_settled", end, ContractCalendar.seasonName(season + 1));
        } else {
            banner = LanguageModLoader.format("retained_books_banner", end,
                    ContractManager.formatDate(ContractCalendar.retainedListOpens(season)),
                    RetainedListState.daysUntilOpen(season, today), ContractCalendar.seasonName(season + 1));
        }
        VisTable card = Cards.card(); // a banner card, not a grey line (RETAINED_LIST.md 3.1)
        VisLabel bannerLabel = new VisLabel(banner);
        bannerLabel.setWrap(true);
        card.add(bannerLabel).left().width(UiTheme.size("text.wrap"));
        this.add(card).left().row();

        this.add(new VisLabel(LanguageModLoader.format("contracts_wage_bill",
                Money.format(ContractTerms.wageBill(currentClub, false)),
                Money.format(ContractTerms.wageBill(currentClub, true))))).left().row();

        rows.clear();
        String[] headers = { "contracts_col_name", "contracts_col_position", "contracts_col_age", "contracts_col_type",
                "contracts_col_now", "retained_col_year_cost", "retained_col_until", "retained_col_trainer" };
        for (String h : headers) {
            rows.add(new VisLabel(text(h))).left();
        }
        rows.row();
        List<PlayerContract> ending = manager.endingContracts(currentClub);
        if (ending.isEmpty()) {
            rows.add(new VisLabel(text("retained_books_empty"))).colspan(headers.length).left();
        }
        for (PlayerContract c : ending) {
            Player p = ContractManager.playerOf(currentClub, c);
            if (p == null) {
                continue;
            }
            rows.add(nameLink(p)).left().width(UiTheme.size("col.label"));
            rows.add(new VisLabel(p.getPosition() != null ? text(p.getPosition().labelKey())
                    : text("position_unknown"))).left();
            rows.add(new VisLabel(String.valueOf(ContractTerms.age(p, today)))).left();
            rows.add(new VisLabel(text(ContractType.labelKey(c.getContractType())))).left();
            rows.add(new VisLabel(ContractManager.terms(c))).left();
            rows.add(new VisLabel(Money.format(RetainedListState.yearCost(c)))).left();
            rows.add(new VisLabel(c.getEndDate() != null ? ContractManager.formatDate(c.getEndDate().toLocalDate())
                    : end)).left();
            rows.add(trainerWord(p, advice.get(c))).left(); // RET-02c: the trainer's word only
            rows.row();
        }
        VisScrollPane scroll = UiScroll.vertical(rows);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    /** An in-game link (INTERFACE_GUIDE): the man's player screen */
    private LinkLabel nameLink(Player p) {
        LinkLabel name = new LinkLabel(p.getPerson().getName() + " " + p.getPerson().getLastname());
        name.setListener(new LinkLabel.LinkLabelListener() {
            @Override
            public void clicked(String url) {
                if (menuManager != null) {
                    menuManager.setSelectedPlayer(p);
                    menuManager.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                }
            }
        });
        return name;
    }

    private void buildRows(ContractManager manager, boolean open) {
        rows.clear();
        String[] headers = { "contracts_col_name", "contracts_col_position", "contracts_col_age", "contracts_col_type",
                "contracts_col_now", "retained_asks", "contracts_col_decision", "contracts_col_offer", "contracts_col_summer",
                "contracts_col_reply" };
        for (String h : headers) {
            // U-20: the in-game dress styles the header row (small, dim) and right-aligns the age over its numbers
            rows.add(new VisLabel(text(h))).left();
        }
        rows.row();
        List<PlayerContract> ending = manager.endingContracts(currentClub);
        if (ending.isEmpty()) {
            rows.add(new VisLabel(text("contracts_list_empty"))).colspan(headers.length).left();
            return;
        }
        for (PlayerContract c : ending) {
            Player p = ContractManager.playerOf(currentClub, c);
            if (p == null) {
                continue;
            }
            BigDecimal asks = asking(manager, p);
            addRow(manager, p, c, open, asks);
            RetainedAdvice.Advice a = advice.get(c);
            if (a != null) {
                rows.add(adviceCell(p, a, asks)).colspan(headers.length).left().padBottom(UiTheme.space("sm")).row();
            }
        }
    }

    /** RET-01: the weekly wage he asks for next season (his asking wage in next season's band) */
    private BigDecimal asking(ContractManager manager, Player p) {
        SaveGame save = game.getSession().getGame();
        ContractBand band = manager.bandOf(currentClub, manager.runningSeason(save) + 1);
        return ContractTerms.askingWage(p, band, save.getGameDate().toLocalDate());
    }

    /** RET-01: "Declined: wants 5s more a week", "Declined: has terms elsewhere", or the plain reply state */
    static String replyText(PlayerContract c, BigDecimal asking, String plain) {
        if (c.getAnswer() != PlayerContract.Answer.DECLINED || c.getRefusalReason() == null) {
            return plain;
        }
        int more = ContractTerms.wantsMore(c, c.getOfferedWage(), c.getOfferedSummerWage(), asking);
        String why = ContractTerms.REFUSED_WAGE.equals(c.getRefusalReason()) && more > 0
                ? LanguageModLoader.format("retained_refused_wage", Money.format(ContractBand.ofShillings(more)))
                : LanguageModLoader.getValue("retained_refused_elsewhere");
        return LanguageModLoader.format("retained_refused", why);
    }

    private void addRow(ContractManager manager, Player p, PlayerContract c, boolean open, BigDecimal asking) {
        boolean accepted = c.getAnswer() == PlayerContract.Answer.ACCEPTED;
        boolean waiting = ContractManager.isSentAndWaiting(c);
        boolean retained = c.getRetain() == PlayerContract.Retain.RETAINED;
        boolean editable = open && !accepted && !waiting;

        rows.add(nameLink(p)).left().width(UiTheme.size("col.label"));
        rows.add(new VisLabel(p.getPosition() != null ? text(p.getPosition().labelKey()) : text("position_unknown")))
                .left();
        rows.add(new VisLabel(String.valueOf(ContractTerms.age(p, game.getSession().getGame().getGameDate().toLocalDate()))))
                .left();
        rows.add(new VisLabel(text(ContractType.labelKey(c.getContractType())))).left();
        rows.add(new VisLabel(ContractManager.terms(c))).left();
        rows.add(new VisLabel(c.isAmateur() || asking.signum() <= 0 ? text("contracts_terms_amateur_short")
                : Money.format(asking))).left();

        // decision
        VisTable decision = new VisTable(true);
        String decidedKey = retained ? "contracts_retained"
                : c.getRetain() == PlayerContract.Retain.NOT_RETAINED ? "contracts_not_retained" : "contracts_undecided";
        VisLabel decided = new VisLabel(LanguageModLoader.getValue(decidedKey));
        decided.setColor(UiTheme.color(retained ? "state.positive"
                : c.getRetain() == PlayerContract.Retain.NOT_RETAINED ? "state.negative" : "text.secondary"));
        decision.add(decided).left().width(UiTheme.size("col.long"));
        VisTextButton retain = new VisTextButton(text("contracts_retain"));
        retain.setDisabled(!editable || retained);
        retain.addListener(change(() -> manager.retain(c)));
        VisTextButton release = new VisTextButton(text("contracts_release"));
        release.setDisabled(!editable || c.getRetain() == PlayerContract.Retain.NOT_RETAINED);
        release.addListener(new ChangeListener() { // BUG-06: asks first
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (release.isDisabled()) {
                    return;
                }
                SpendConfirm.release(release.getStage(),
                        p.getPerson().getName() + " " + p.getPerson().getLastname(), () -> {
                            manager.release(c);
                            updateDynamicComponents();
                        });
            }
        });
        decision.add(retain);
        decision.add(release);
        rows.add(decision).left();

        // offer
        VisTable offer = new VisTable(true);
        boolean canOffer = editable && retained && !c.isAmateur();
        VisTextButton less = new VisTextButton(text("contracts_less"));
        less.setDisabled(!canOffer);
        less.addListener(change(() -> manager.changeOfferedWage(currentClub, c, -1)));
        VisTextButton more = new VisTextButton(text("contracts_more"));
        more.setDisabled(!canOffer);
        more.addListener(change(() -> manager.changeOfferedWage(currentClub, c, 1)));
        String offered = !retained ? "-" : c.isAmateur() ? text("contracts_terms_amateur_short")
                : Money.format(c.getOfferedWage());
        offer.add(less);
        offer.add(new VisLabel(offered)).width(UiTheme.size("col.value"));
        offer.add(more);
        rows.add(offer).left();

        VisCheckBox summer = new VisCheckBox(text("contracts_summer_short"));
        com.rndmodgames.futtoboru.ui.UiTooltips.term(summer, "contracts_summer_short"); // QOL-06
        summer.setChecked(retained && c.getOfferedSummerWage() != null && c.getOfferedSummerWage().signum() > 0);
        summer.setDisabled(!canOffer);
        summer.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (summer.isDisabled()) {
                    return;
                }
                manager.setOfferedSummerPay(currentClub, c, summer.isChecked());
                updateDynamicComponents();
            }
        });
        rows.add(summer).left();

        String reply = accepted ? "contracts_reply_state_accepted"
                : c.getAnswer() == PlayerContract.Answer.DECLINED ? "contracts_reply_state_declined"
                        : waiting ? "contracts_reply_state_waiting" : "contracts_reply_state_none";
        VisLabel replyLabel = new VisLabel(replyText(c, asking, text(reply)));
        replyLabel.setColor(UiTheme.color(accepted ? "state.positive"
                : c.getAnswer() == PlayerContract.Answer.DECLINED ? "state.negative" : "text.secondary"));
        rows.add(replyLabel).left();
        rows.row();
    }

    // ------------------------------------------------------------------------------------------ RET-02c advice

    /** Reads the advice on the club's ending men once per build (no draw: the same forks the 1 May rule uses) */
    private void readAdvice(SaveGame save, int season) {
        advice.clear();
        judges = null;
        if (save.getGameDate() == null) {
            return;
        }
        RandomSource root = Futtoboru.randomOf(game);
        if (root == null) {
            return;
        }
        for (RetainedAdvice.Advice a : RetainedAdvice.forClub(save, root, currentClub, season,
                save.getGameDate().toLocalDate())) {
            advice.put(a.contract(), a);
        }
        judges = ClubJudges.of(save, currentClub, root);
    }

    /** The two bulk presses: each fills every undecided man from one voice, drafts only, and says what changed */
    private VisTable bulkBar(ContractManager manager) {
        VisTable bar = new VisTable(true);
        bar.add(followButton(manager, true, "retained_follow_trainer")).left();
        bar.add(followButton(manager, false, "retained_follow_committee")).left();
        VisLabel note = new VisLabel(text("retained_follow_hint"));
        note.setColor(UiTheme.color("text.muted"));
        bar.add(note).left();
        return bar;
    }

    private VisTextButton followButton(ContractManager manager, boolean trainer, String key) {
        VisTextButton button = new VisTextButton(text(key));
        button.setName(trainer ? "follow-trainer" : "follow-committee");
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                FollowAdvice.Result result = manager.followAdvice(currentClub, trainer);
                updateDynamicComponents();
                statusLabel.setColor(UiTheme.color(result.changed() > 0 ? "state.positive" : "text.secondary"));
                statusLabel.setText(followText(trainer, result));
            }
        });
        return button;
    }

    /** The status line after a bulk press */
    String statusText() {
        return statusLabel.getText().toString();
    }

    /** "As the trainer advises: kept Holmes, Ross; let go Brown." or "Nobody is undecided: nothing changed." */
    public static String followText(boolean trainer, FollowAdvice.Result result) {
        if (result.changed() == 0) {
            return text("retained_follow_none");
        }
        return LanguageModLoader.format("retained_follow_done",
                text(trainer ? "retained_follow_as_trainer" : "retained_follow_as_committee"), names(result.kept()),
                names(result.letGo()));
    }

    private static String names(List<Player> men) {
        if (men.isEmpty()) {
            return text("retained_follow_nobody");
        }
        StringBuilder sb = new StringBuilder();
        for (Player p : men) {
            if (sb.length() > 0) {
                sb.append(text("retained_follow_comma"));
            }
            sb.append(p.getPerson() != null ? p.getPerson().getLastname() : "");
        }
        return sb.toString();
    }

    /**
     * The advice part of a man's row: "Trainer:" his quality word and stars (D46: as precise as the trainer's eye),
     * then his verdict and reasons; "Committee:" its verdict and reasons; a mark when they disagree.
     */
    private VisTable adviceCell(Player p, RetainedAdvice.Advice a, BigDecimal asks) {
        LocalDate today = game.getSession().getGame().getGameDate().toLocalDate();
        RetainedAdvice.TrainerFacts facts = RetainedAdvice.trainerFacts(currentClub, p, today);
        VisTable cell = new VisTable();
        cell.setName("advice");
        float gap = UiTheme.space("xs");
        cell.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(text("retained_voice_trainer"))).left()
                .width(UiTheme.size("col.long")).padRight(gap);
        Perception.Range quality = judges != null ? judges.quality(p) : Perception.UNSEEN;
        cell.add(qualityWord(quality)).left().padRight(gap);
        cell.add(PerceptionCard.stars(quality)).left().padRight(gap);
        cell.add(wrapped(AdviceWords.advice(a.trainer(), REASONS_SHOWN, facts, asks), verdictColour(a.trainer())))
                .left().width(UiTheme.size("text.wrap"));
        cell.row();
        cell.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(text("retained_voice_committee"))).left()
                .width(UiTheme.size("col.long")).padRight(gap);
        cell.add().colspan(2);
        cell.add(wrapped(AdviceWords.advice(a.committee(), REASONS_SHOWN, facts, asks), verdictColour(a.committee())))
                .left().width(UiTheme.size("text.wrap"));
        cell.row();
        if (a.disagree()) {
            VisLabel mark = new VisLabel(text("retained_advice_disagree"));
            mark.setName("advice-disagree");
            mark.setColor(UiTheme.color("state.warning"));
            cell.add(mark).colspan(4).left();
            cell.row();
        }
        return cell;
    }

    /** The register's column: the trainer's quality word, his stars and his verdict in a word ("good, keep") */
    private VisTable trainerWord(Player p, RetainedAdvice.Advice a) {
        VisTable t = new VisTable();
        t.setName("trainer-word");
        float gap = UiTheme.space("xs");
        Perception.Range quality = judges != null ? judges.quality(p) : Perception.UNSEEN;
        t.add(qualityWord(quality)).left().padRight(gap);
        t.add(PerceptionCard.stars(quality)).left().padRight(gap);
        if (a != null) {
            VisLabel verdict = new VisLabel(AdviceWords.verdict(a.trainer().verdict(), a.trainer().wage()));
            verdict.setColor(UiTheme.color(verdictColour(a.trainer())));
            t.add(verdict).left();
        }
        return t;
    }

    /** D46: the quality word in strong type ("good"), or "no opinion" muted */
    private static VisLabel qualityWord(Perception.Range r) {
        if (r == null || !r.seen()) {
            VisLabel none = new VisLabel(text("perceive_no_opinion"));
            none.setColor(UiTheme.color("text.muted"));
            return none;
        }
        return PerceptionCard.strong(text(Perception.bandKey(r)));
    }

    private static String verdictColour(RetainedAdvice.Voice v) {
        return v.verdict() == RetainedAdvice.Verdict.LET_GO ? "state.negative"
                : v.verdict() == RetainedAdvice.Verdict.KEEP ? "state.positive" : "text.secondary";
    }

    private static VisLabel wrapped(String line, String colour) {
        VisLabel label = new VisLabel(line);
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }

    /** A button listener that runs the change and redraws the list */
    private ChangeListener change(Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (actor instanceof VisTextButton && ((VisTextButton) actor).isDisabled()) {
                    return;
                }
                action.run();
                updateDynamicComponents();
            }
        };
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
