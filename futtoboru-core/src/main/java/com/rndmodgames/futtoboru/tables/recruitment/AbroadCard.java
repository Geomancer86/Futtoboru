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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.SellWilling;
import com.rndmodgames.futtoboru.engine.recruitment.StateFootball;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-11: the list the Candidates screen shows with its Abroad filter on: men of clubs in other countries whose three
 * gates pass today ({@link Poaching#abroad}), each with his club, its country, the line saying how he would weigh our
 * offer (wage, language, distance) and an Approach button (the same approach AI clubs make, D31).
 */
public final class AbroadCard {

    /** the most men listed */
    static final int LISTED = 12;
    public static final String NAME = "trf11-abroad";
    public static final String ROW = "trf11-row";
    public static final String WHY = "trf11-why";
    /** ER66-05: the why line of our own country being shut to new foreign men */
    public static final String CLOSED_HOME = "er66-05-closed-home";
    public static final String APPROACH = "trf11-approach";
    public static final String NONE = "trf11-none";
    public static final String RESULT = "trf11-result";
    /** POL-08: the word saying whether his club would sell, and the line saying why it will not */
    public static final String SALE = "pol08-sale";
    public static final String SALE_WHY = "pol08-sale-why";
    /** TRF-15: the why line of a body that lets no man go abroad (state football) */
    public static final String CLOSED = "trf15-closed";
    /** LD-12: the why line of a league abroad with no men in this world (Scores, Names or Off) */
    public static final String NO_MEN = "ld12-no-men";

    /** the last answer of a button (shown on the card; not saved) */
    private static String lastResult;

    private AbroadCard() {
    }

    /** @return the card: a title, a line of intro, the men (or a line saying none may come) */
    public static VisTable card(SaveGame save, Club club, LocalDateTime today, RandomSource root, Runnable refresh) {
        return card(save, club, today, root, false, refresh);
    }

    /** POL-08: the card; {@code willingOnly} leaves out the men whose club would not sell */
    public static VisTable card(SaveGame save, Club club, LocalDateTime today, RandomSource root, boolean willingOnly,
            Runnable refresh) {
        return card(save, club, today, root, willingOnly, refresh, null);
    }

    /** SIGN-FOLLOW: the card with each man, his club and its country as links through {@code menu} (null: plain) */
    public static VisTable card(SaveGame save, Club club, LocalDateTime today, RandomSource root, boolean willingOnly,
            Runnable refresh, com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel title = new WrapLabel(text("trf11_abroad_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().colspan(4).row();
        t.add(muted(text("trf11_abroad_intro"))).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        LocalDate day = today != null ? today.toLocalDate() : null;
        List<Poaching.AbroadMan> men = Poaching.abroad(save, club, day, root, LISTED, willingOnly);
        if (lastResult != null) {
            VisLabel r = new WrapLabel(lastResult);
            r.setWrap(true);
            r.setName(RESULT);
            r.setColor(UiTheme.color("accent"));
            t.add(r).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        // TRF-15: the bodies that let no man go (their men are never listed): one why line each
        for (String line : StateFootball.closedExits(save, club, day)) {
            VisLabel closed = muted(line);
            closed.setName(CLOSED);
            t.add(closed).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        // ER66-05: our own country shut to new foreign men (Italy 1966-80, Spain 1962-73): why nobody is listed
        String shut = day == null ? null : com.rndmodgames.futtoboru.engine.recruitment.TransferGates.closedEntryLine(club, day);
        if (shut != null) {
            VisLabel shutLabel = muted(shut);
            shutLabel.setName(CLOSED_HOME);
            t.add(shutLabel).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        // LD-12: the leagues abroad whose detail holds no men (scores only): one why line each
        for (String line : Poaching.abroadNoMen(save, club)) {
            VisLabel noMen = muted(line);
            noMen.setName(NO_MEN);
            t.add(noMen).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        if (men.isEmpty()) {
            VisLabel none = muted(text(willingOnly && Poaching.abroad(save, club, day, root, 1, false).size() > 0
                    ? "pol08_none_willing" : "trf11_abroad_none"));
            none.setName(NONE);
            t.add(none).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return t;
        }
        t.add(head("trf11_abroad_col_name")).left().width(UiTheme.size("col.club"));
        t.add(head("trf11_abroad_col_club")).left().width(UiTheme.size("col.club"));
        t.add(head("trf11_abroad_col_country")).left();
        t.add().row();
        for (Poaching.AbroadMan m : men) {
            row(t, save, club, m, today, root, refresh, menu);
        }
        return t;
    }

    private static void row(VisTable t, SaveGame save, Club club, Poaching.AbroadMan m, LocalDateTime today,
            RandomSource root, Runnable refresh, com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        Player p = m.man();
        String name = CandidateSourcesText.name(p.getPerson());
        VisLabel who = EntityLink.toPlayer(menu, p, name); // SIGN-FOLLOW: the man, his club and its country are links
        who.setEllipsis(true);
        who.setName(ROW);
        t.add(who).left().width(UiTheme.size("col.club"));
        String clubName = m.club().getName();
        VisLabel at = EntityLink.toClub(menu, m.club(), clubName);
        at.setEllipsis(true);
        t.add(at).left().width(UiTheme.size("col.club"));
        String country = m.club().getCountry() != null && m.club().getCountry().getCommonName() != null
                ? m.club().getCountry().getCommonName() : m.country();
        t.add(EntityLink.toCountry(menu, m.club().getCountry(), country)).left();
        VisTextButton go = new VisTextButton(text("trf11_abroad_approach"));
        go.setName(APPROACH);
        go.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String result = Poaching.approachAbroad(save, club, m.club(), p, today, root);
                lastResult = Poaching.abroadAnswer(result, name, today.toLocalDate().plusDays(Poaching.ANSWER_DAYS));
                refresh.run();
            }
        });
        t.add(go).left().row();
        // POL-08 (D46): up front, a word (will sell / will not sell) and, when not, the line saying why
        SellWilling.Result sale = m.sale();
        VisLabel word = new WrapLabel(sale.word());
        word.setName(SALE);
        word.setColor(UiTheme.color(sale.willing() ? "state.positive" : "state.negative"));
        t.add(sale.why() != null ? com.rndmodgames.futtoboru.ui.UiTooltips.tipText(word, sale.why()) : word).left()
                .colspan(sale.why() != null ? 1 : 4);
        if (sale.why() != null) {
            VisLabel saleWhy = muted(sale.why());
            saleWhy.setName(SALE_WHY);
            t.add(saleWhy).left().colspan(3).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        }
        t.row();
        VisLabel why = muted(m.answer().why());
        why.setName(WHY);
        t.add(why).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        // TRF-18 (D46): eligibility, willingness in words and stars (as sure as our knowledge of him), fee in our money
        LocalDate day = today.toLocalDate();
        MarketVerdict.Verdict v = m.verdict(club, day);
        double spread = MarketVerdict.spread(MarketVerdict.seenMinutes(save, club, p, root));
        Integer fee = Poaching.abroadFee(save, club, m.club(), p, day, root);
        t.add(MarketWords.line(v, spread, feeText(club, m.club(), fee, day), fee != null && fee >= 0
                ? TransferMoney.buyerTip(club, m.club(), fee, day) : null, feeTheirs(club, m.club(), fee, day)))
                .left().colspan(4)
                .padBottom(UiTheme.space("xs")).row();
    }

    /** TRF-18: the fee our approach would carry, in our money (none, or beyond our means) */
    static String feeText(Club mine, Club seller, Integer fee, LocalDate day) {
        if (fee == null) {
            return text("trf18_fee_none");
        }
        if (fee < 0) {
            return text("trf18_fee_beyond");
        }
        return LanguageModLoader.format("trf18_fee", TransferMoney.buyerText(mine, seller, fee, day));
    }

    /** POL-07: the same fee in the other club's money (small, after ours), or null in one money or without a fee */
    static String feeTheirs(Club mine, Club seller, Integer fee, LocalDate day) {
        com.rndmodgames.futtoboru.engine.finances.ForeignMoney pair = fee == null || fee < 0 ? null
                : TransferMoney.buyerPair(mine, seller, fee, day);
        return pair == null ? null : pair.theirs();
    }

    private static VisLabel head(String key) {
        VisLabel l = new WrapLabel(text(key));
        l.setColor(UiTheme.color("text.secondary"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(l,
                com.rndmodgames.futtoboru.ui.UiTooltips.conventionTip(key)); // HELP-CTX-02
        return l;
    }

    private static VisLabel muted(String s) {
        VisLabel l = new WrapLabel(s);
        l.setWrap(true);
        l.setColor(UiTheme.color("text.muted"));
        return l;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** tests: forget the last answer */
    static void reset() {
        lastResult = null;
    }
}
