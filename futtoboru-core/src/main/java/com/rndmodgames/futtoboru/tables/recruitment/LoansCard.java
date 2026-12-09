package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Loan;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Loans;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-07: the Loans tab of the Transfers (Candidates) screen, shown once the club's league allows loans (1966-67 on).
 * The season's count against the cap, the loans running (in and out, back on which day), the young men of other
 * clubs the club may take in and its own men it may lend out; each man with the club's word and stars and a why line
 * (who would lend or take him, or why not). The buttons make the loan ({@link Loans#lend}); everything else reads.
 */
public final class LoansCard {

    /** names the headless tests find */
    public static final String ROOT = "trf07-loans";
    public static final String COUNT = "trf07-count";
    public static final String TAKE_BUTTON = "trf07-take";
    public static final String LEND_BUTTON = "trf07-lend";
    public static final String WHY = "trf07-why";
    /** the most men listed in each block */
    static final int MAX_ROWS = 8;

    private LoansCard() {
    }

    /**
     * @param root the career's random root (the club's view of other clubs' men is drawn from it, as on the
     *        Candidates list)
     */
    public static VisTable card(SaveGame save, Club club, RandomSource root, Runnable refresh) {
        VisTable card = new VisTable(true);
        card.setName(ROOT);
        LocalDateTime now = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        LocalDate day = now.toLocalDate();
        int cap = Loans.cap(save, club, day);
        int season = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(club, day);

        wrapped(card, LanguageModLoader.format("trf07_intro", cap,
                GameFormat.mediumDate(Loans.returnDay(club, day))), "text.muted", null);
        wrapped(card, LanguageModLoader.format("trf07_count", Loans.takenIn(save, club, season), cap,
                Loans.lentOut(save, club, season)), "text.heading", COUNT);

        VisTable content = new VisTable(true);
        running(content, save, club, root);
        takeIn(content, save, club, day, now, root, refresh);
        lendOut(content, save, club, day, now, refresh);
        UiFit.fit(content);
        VisScrollPane scroll = UiScroll.vertical(content);
        UiFit.open(scroll);
        card.add(scroll).grow().left().top().row();
        card.align(Align.topLeft);
        return card;
    }

    private static void running(VisTable content, SaveGame save, Club club, RandomSource root) {
        heading(content, "trf07_heading_running");
        List<Loan> loans = Loans.running(save, club);
        if (loans.isEmpty()) {
            wrapped(content, text("trf07_none_running"), "text.secondary", null);
            return;
        }
        for (Loan l : loans) {
            boolean in = club.getId().equals(l.getBorrower());
            Club other = Loans.clubOf(save, in ? l.getLender() : l.getBorrower());
            Club at = Loans.clubOf(save, l.getBorrower());
            Player p = at != null ? find(at, l.getPlayer()) : null;
            if (p == null) {
                continue;
            }
            VisTable row = row(p, view(save, p, root));
            content.add(row).left().row();
            wrapped(content, LanguageModLoader.format(in ? "trf07_running_in" : "trf07_running_out",
                    other != null ? other.getName() : "-", l.getReturnOn() != null
                            ? GameFormat.mediumDate(l.getReturnOn().toLocalDate()) : "-"), "text.secondary", WHY);
        }
    }

    private static void takeIn(VisTable content, SaveGame save, Club club, LocalDate day, LocalDateTime now,
            RandomSource root, Runnable refresh) {
        heading(content, "trf07_heading_in");
        List<Loans.Offer> offers = Loans.borrowable(save, club, day, MAX_ROWS);
        if (offers.isEmpty()) {
            wrapped(content, blockReason(save, club, day, true), "text.secondary", WHY);
            return;
        }
        for (Loans.Offer o : offers) {
            Player p = o.man();
            VisTable row = row(p, view(save, p, root));
            VisTextButton take = new VisTextButton(text("trf07_take"));
            take.setName(TAKE_BUTTON);
            take.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (Loans.lend(save, o.lender(), club, p, now) != null && refresh != null) {
                        refresh.run();
                    }
                }
            });
            row.add(take).left();
            content.add(row).left().row();
            PlayerContract c = o.lender().getContractForPlayer(p.getId());
            wrapped(content, LanguageModLoader.format("trf07_why_take", o.lender().getName(),
                    o.lender().getPlayers().size(), ContractTerms.age(p, day),
                    com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(c, Loans.borrowerShare(c != null ? c.getWeeklyWage() : null))), "text.secondary", WHY);
        }
    }

    private static void lendOut(VisTable content, SaveGame save, Club club, LocalDate day, LocalDateTime now,
            Runnable refresh) {
        heading(content, "trf07_heading_out");
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && !Loans.onLoan(club, p) && p.getPerson() != null
                    && p.getPerson().getBirthDate() != null) {
                men.add(p);
            }
        }
        men.sort((a, b) -> Integer.compare(ContractTerms.age(a, day), ContractTerms.age(b, day)));
        if (men.size() > MAX_ROWS) {
            men = new ArrayList<>(men.subList(0, MAX_ROWS));
        }
        if (men.isEmpty() || Loans.cap(save, club, day) <= 0) {
            wrapped(content, blockReason(save, club, day, false), "text.secondary", WHY);
            return;
        }
        for (Player p : men) {
            VisTable row = row(p, ownView(p));
            Club taker = Loans.borrowerFor(save, club, p, day);
            content.add(row).left().row();
            if (taker != null) {
                VisTextButton lend = new VisTextButton(text("trf07_lend"));
                lend.setName(LEND_BUTTON);
                lend.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (Loans.lend(save, club, taker, p, now) != null && refresh != null) {
                            refresh.run();
                        }
                    }
                });
                row.add(lend).left();
                wrapped(content, LanguageModLoader.format("trf07_why_lend", taker.getName(),
                        TeamSheets.available(taker).size()), "text.secondary", WHY);
            } else {
                wrapped(content, whyNobody(save, club, p, day), "text.secondary", WHY);
            }
        }
    }

    /** Why the club's man finds no taker: the first reason a League club gives, else "no club is short of men". */
    private static String whyNobody(SaveGame save, Club club, Player p, LocalDate day) {
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(save)) {
            String key = c == club ? null : Loans.whyNot(save, club, c, p, day);
            if (key != null && !"trf07_why_abroad".equals(key) && !"trf07_why_no_loans".equals(key)) {
                return Loans.whyText(save, club, c, p, day);
            }
        }
        return text("trf07_why_no_taker");
    }

    /** Why a whole block is empty: the season, the deadline, the cap, else nobody to offer. */
    static String blockReason(SaveGame save, Club club, LocalDate day, boolean in) {
        int cap = Loans.cap(save, club, day);
        int season = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(club, day);
        if (cap <= 0) {
            return text("trf07_why_no_loans");
        }
        if (com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCloseSeason(club, day)
                || !day.isBefore(Loans.returnDay(club, day))) {
            return text("trf07_why_season");
        }
        LocalDate deadline = com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.deadlineFor(save, club, day);
        if (in && deadline != null && day.isAfter(deadline)) {
            return LanguageModLoader.format("trf07_why_deadline", cap, GameFormat.mediumDate(deadline));
        }
        if (in && Loans.takenIn(save, club, season) >= cap) {
            return LanguageModLoader.format("trf07_why_cap_in", cap, "");
        }
        if (!in && Loans.lentOut(save, club, season) >= cap) {
            return LanguageModLoader.format("trf07_why_cap_out", cap, "");
        }
        return text(in ? "trf07_none_in" : "trf07_why_no_taker");
    }

    /** One man: name, position, the club's word and stars. */
    private static VisTable row(Player p, Perception.Range view) {
        VisTable row = new VisTable(true);
        VisLabel name = new WrapLabel(TeamSheets.nameOf(p));
        name.setEllipsis(true);
        row.add(name).left().width(UiTheme.size("col.label"));
        VisLabel pos = new WrapLabel(p.getPosition() != null ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p) : "-");
        pos.setColor(UiTheme.color("text.secondary"));
        row.add(pos).left();
        row.add(new WrapLabel(text(Perception.bandKey(view)))).left();
        row.add(PerceptionCard.stars(view)).left();
        return row;
    }

    /** The club's view of another club's man (its observers, as on the Candidates list): his whole game averaged. */
    static Perception.Range view(SaveGame save, Player p, RandomSource root) {
        if (Perception.isOwn(save, p) || root == null) {
            return ownView(p);
        }
        return overall(Perception.report(save, p, root).consensus(), Perception.isKeeper(p));
    }

    /** One of the club's own men: known (R-04), his whole game averaged. */
    static Perception.Range ownView(Player p) {
        Map<Perception.Attr, Perception.Range> exact = new java.util.LinkedHashMap<>();
        for (Perception.Attr a : Perception.ATTRIBUTES) {
            Float t = a.of(p);
            exact.put(a, t == null ? Perception.UNSEEN : Perception.exact(t));
        }
        return overall(exact, Perception.isKeeper(p));
    }

    /** The mean range of the attributes of his line (a keeper's keeping, an outfield man's the rest). */
    static Perception.Range overall(Map<Perception.Attr, Perception.Range> ranges, boolean keeper) {
        double lo = 0;
        double hi = 0;
        double centre = 0;
        int n = 0;
        for (Map.Entry<Perception.Attr, Perception.Range> e : ranges.entrySet()) {
            Perception.Range r = e.getValue();
            boolean keeping = e.getKey().group() == Perception.Group.KEEPER;
            if (r != null && r.seen() && keeping == keeper) {
                lo += r.lo();
                hi += r.hi();
                centre += r.centre();
                n++;
            }
        }
        return n == 0 ? Perception.UNSEEN
                : Perception.seen((float) (lo / n), (float) (hi / n), (float) (centre / n));
    }

    private static Player find(Club club, Long id) {
        for (Player p : club.getPlayers()) {
            if (p != null && id != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static void heading(VisTable t, String key) {
        VisLabel h = new WrapLabel(text(key));
        h.setColor(UiTheme.color("text.heading"));
        t.add(h).left().padTop(UiTheme.space("lg")).row();
    }

    private static void wrapped(VisTable t, String s, String color, String name) {
        VisLabel l = new WrapLabel(s);
        l.setWrap(true);
        l.setColor(UiTheme.color(color));
        if (name != null) {
            l.setName(name);
        }
        t.add(l).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
