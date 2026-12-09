package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tour;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.travel.Tours;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TOUR-01: the close-season tour on the Schedule screen. In May of a year from the era tours began, the club's
 * invitation (the host country, weeks away and days at sea, what the party costs, what the hosts guarantee and the
 * gate share to expect) with an Accept button; once booked, the friendlies and their results, and the money. Widgets
 * only; the numbers come from {@link Tours}.
 */
public class TourCard extends VisTable {

    public static final String NAME = "tourCard";
    public static final String ACCEPT_NAME = "tourAccept";
    public static final String OFFER_NAME = "tourOffer";
    public static final String NOTE_NAME = "tourNote";
    public static final String GAMES_NAME = "tourGames";

    private final SaveGame game;
    private final Club club;
    private final TravelRules rules;
    private final Runnable changed;
    private String note;

    public TourCard(SaveGame game, Club club, TravelRules rules, Runnable changed) {
        super(true);
        this.game = game;
        this.club = club;
        this.rules = rules;
        this.changed = changed;
        setName(NAME);
        build();
    }

    private static VisLabel line(String text, String color) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        if (color != null) {
            l.setColor(UiTheme.color(color));
        }
        return l;
    }

    private static String money(int pence) {
        return Money.format(Shortlists.pounds(pence));
    }

    private void build() {
        clearChildren();
        setBackground("button");
        pad(UiTheme.space("sm"));
        top().left();
        LocalDate today = game.getGameDate().toLocalDate();
        Tour open = Tours.open(club);
        Tours.Offer offer = Tours.offerFor(rules, club, today.getYear(), today);
        if (open == null && (offer == null || !Tours.offerOpen(rules, today))
                && club.getTours().stream().noneMatch(t -> t != null && t.getNews() != null)) {
            setVisible(false); // no invitation to show: the card stays out of the way
            return;
        }
        setVisible(true);
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("tour_heading"));
        heading.setFontScale(UiTheme.fontScale("subheading"));
        heading.setColor(UiTheme.color("text.heading"));
        add(heading).left().growX().row();
        addSeparator();
        if (open != null) {
            showTour(open);
        } else if (offer != null && Tours.offerOpen(rules, today)) {
            showOffer(offer, today);
        } else {
            Tour last = club.getTours().get(club.getTours().size() - 1);
            add(line(last.getNews(), "text.secondary")).left().growX().row();
        }
    }

    private void showOffer(Tours.Offer o, LocalDate today) {
        VisTable box = new VisTable(true);
        box.setName(OFFER_NAME);
        box.add(line(LanguageModLoader.format("tour_offer_line", LanguageModLoader.getValue(Tours.hostKey(o.host())),
                GameFormat.weekdayDate(o.departure()), o.weeksAway(), o.seaDays()), null)).left().growX().row();
        box.add(line(LanguageModLoader.format("tour_offer_money", money(o.costPence()), money(o.guaranteePence()),
                o.games(), money(o.gatePence())), null)).left().growX().row();
        box.add(line(LanguageModLoader.format(o.netPence() >= 0 ? "tour_offer_net_gain" : "tour_offer_net_loss",
                money(Math.abs(o.netPence()))), "text.secondary")).left().growX().row();
        box.add(line(LanguageModLoader.getValue("tour_offer_tired"), "text.muted")).left().growX().row();
        add(box).left().growX().row();
        VisTextButton accept = new VisTextButton(LanguageModLoader.getValue("tour_accept"));
        accept.setName(ACCEPT_NAME);
        accept.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Tours.Reason why = Tours.accept(game, rules, club, o, today, false);
                note = why == Tours.Reason.NONE ? null : LanguageModLoader.getValue(why.key());
                build();
                if (why == Tours.Reason.NONE && changed != null) {
                    changed.run();
                }
            }
        });
        add(accept).left().padTop(UiTheme.space("xs")).row();
        if (note != null) {
            VisLabel n = line(note, "text.muted");
            n.setName(NOTE_NAME);
            add(n).left().growX().row();
        }
    }

    private void showTour(Tour t) {
        add(line(LanguageModLoader.format(Tour.BOOKED.equals(t.getState()) ? "tour_booked_line" : "tour_away_line",
                LanguageModLoader.getValue(Tours.hostKey(t.getHost())), GameFormat.weekdayDate(t.getDeparture()),
                GameFormat.weekdayDate(t.getReturning())), null)).left().growX().row();
        VisTable games = new VisTable(true);
        games.setName(GAMES_NAME);
        for (Tour.Game g : t.getGames()) {
            String text = g.isPlayed()
                    ? LanguageModLoader.format("tour_game_played", GameFormat.shortDate(g.getDate()),
                            Tours.opponentName(g), g.getGoalsFor(), g.getGoalsAgainst())
                    : LanguageModLoader.format("tour_game_open", GameFormat.shortDate(g.getDate()),
                            Tours.opponentName(g));
            games.add(line(text, g.isPlayed() ? null : "text.muted")).left().growX().row();
        }
        add(games).left().growX().row();
        add(line(LanguageModLoader.format("tour_money_line", money(t.getCostPence()), money(t.getGuaranteePence()),
                money(t.getGatePence())), "text.secondary")).left().growX().row();
    }
}
