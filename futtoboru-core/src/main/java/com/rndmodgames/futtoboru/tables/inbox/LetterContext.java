package com.rndmodgames.futtoboru.tables.inbox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.Mentions;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-13: what surrounds a letter's prose. The header says why the letter reached the secretary (who sent it, about
 * what, and whether it wants an answer) and, when it has a day to answer by, the day and the days left; the side
 * column holds the facts the letter is about: the man's card (his place, age and club), the clubs it names, the
 * match of a fixture letter. Dates are in the game's form; nothing here names an era or a country.
 */
final class LetterContext {

    /** name of the "why you got this" line */
    static final String WHY = "letter-why";
    /** name of the deadline line (the day and the days left) */
    static final String DEADLINE = "letter-deadline";
    /** name of the side column */
    static final String SIDE = "letter-side";
    /** name of a man's card in the side column: this + his id */
    static final String MAN_PREFIX = "letter-side-man-";
    /** name of the match line of a fixture letter */
    static final String MATCH = "letter-side-match";

    private LetterContext() {
    }

    /** the header lines under the title: why you got this, and the deadline when there is one */
    static VisTable header(SaveGame game, Message m, String sender, String about, LocalDate today) {
        VisTable t = new VisTable();
        t.left();
        boolean asks = Boolean.TRUE.equals(m.getNeedsReply());
        VisLabel why = new WrapLabel(LanguageModLoader.format(asks ? "letter_why_asks" : "letter_why_tells", sender, about));
        why.setName(WHY);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().growX().minWidth(WrapLabel.narrowest()).row();
        if (today != null && ReplyMarks.awaiting(game, m, today)) {
            VisLabel by = new WrapLabel(InboxData.deadlineLine(m, today));
            by.setName(DEADLINE);
            by.setWrap(true);
            by.setColor(UiTheme.color("state.warning"));
            t.add(by).left().growX().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        }
        return t;
    }

    /** the side column of related facts, or null when the letter has none (or there is no menu to open pages with) */
    static VisTable side(SaveGame game, Message m, MessageView.Opener menu, LocalDate today, float width) {
        if (game == null || m == null) {
            return null;
        }
        List<Player> men = new ArrayList<>();
        List<Club> clubs = new ArrayList<>();
        for (Mentions.Target t : Mentions.resolve(game, m)) {
            add(men, clubs, t.player(), t.club());
        }
        if (m.getPlainTextMessage() != null) {
            for (LetterTokens.Span s : LetterTokens.resolve(game, m)) {
                add(men, clubs, s.target().player(), s.target().club());
            }
        }
        Match match = matchOf(game, m);
        if (men.isEmpty() && clubs.isEmpty() && match == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(SIDE);
        t.top().left();
        t.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("letter_side_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().row();
        if (match != null) {
            t.add(matchLine(game, match, menu)).left().row();
        }
        for (Player p : men) {
            t.add(manCard(game, p, menu, today, width)).left().width(width).row();
        }
        for (Club c : clubs) {
            t.add(clubLink(c, menu)).left().row();
        }
        return t;
    }

    private static void add(List<Player> men, List<Club> clubs, Player p, Club c) {
        if (p != null && p.getPerson() != null && !men.contains(p)) {
            men.add(p);
        }
        if (c != null && !clubs.contains(c)) {
            clubs.add(c);
        }
    }

    private static VisLabel clubLink(Club c, MessageView.Opener menu) {
        return new EntityLink(c.getName() != null ? c.getName() : "?", () -> {
            if (menu != null) {
                menu.club(c);
            }
        });
    }

    /** his name as a link over one line: place, age and the club that holds him */
    private static VisTable manCard(SaveGame game, Player p, MessageView.Opener menu, LocalDate today, float width) {
        VisTable card = new VisTable();
        card.setName(MAN_PREFIX + p.getId());
        card.left();
        String name = TeamSheets.nameOf(p);
        card.add(new EntityLink(name, () -> {
            if (menu != null) {
                menu.player(p);
            }
        })).left().row();
        List<String> facts = new ArrayList<>();
        if (p.getPosition() != null) {
            facts.add(LanguageModLoader.getValue(p.getPosition().labelKey(today)));
        }
        if (today != null && p.getPerson().getBirthDate() != null) {
            facts.add(LanguageModLoader.format("letter_side_age", ContractTerms.age(p, today)));
        }
        Club holder = p.getPerson().getCurrentClubId() == null ? null : game.getClubById(p.getPerson().getCurrentClubId());
        if (!facts.isEmpty()) {
            VisLabel line = new WrapLabel(String.join(", ", facts));
            line.setWrap(true);
            line.setColor(UiTheme.color("text.secondary"));
            card.add(line).left().width(width).minWidth(WrapLabel.narrowest()).row();
        }
        if (holder == null) {
            VisLabel free = new WrapLabel(LanguageModLoader.getValue("letter_side_free"));
            free.setColor(UiTheme.color("text.secondary"));
            card.add(free).left().row();
        } else {
            VisTable at = new VisTable(true);
            VisLabel caption = new WrapLabel(LanguageModLoader.getValue("letter_side_plays_for"));
            caption.setColor(UiTheme.color("text.secondary"));
            at.add(caption).left();
            at.add(clubLink(holder, menu)).left();
            card.add(at).left().row();
        }
        return card;
    }

    private static VisTable matchLine(SaveGame game, Match match, MessageView.Opener menu) {
        Club home = match.getHomeClubId() == null ? null : game.getClubById(match.getHomeClubId());
        Club away = match.getAwayClubId() == null ? null : game.getClubById(match.getAwayClubId());
        VisTable t = new VisTable(true);
        t.setName(MATCH);
        t.left();
        if (home != null) {
            t.add(clubLink(home, menu)).left();
        }
        VisLabel against = new WrapLabel(LanguageModLoader.getValue("letter_side_against"));
        against.setColor(UiTheme.color("text.secondary"));
        t.add(against).left();
        if (away != null) {
            t.add(clubLink(away, menu)).left();
        }
        if (match.getMatchDateTime() != null) {
            t.row();
            VisLabel date = new WrapLabel(GameFormat.mediumDate(match.getMatchDateTime().toLocalDate()));
            date.setColor(UiTheme.color("text.secondary"));
            t.add(date).left().colspan(3);
        }
        VisLabel competition = competitionLink(game, match, menu); // UXP-15b: the league or cup it counts for
        if (competition != null) {
            t.row();
            t.add(competition).left().colspan(3);
        }
        return t;
    }

    /** the match's league or cup as a link, or null for a friendly (it belongs to no competition) */
    private static VisLabel competitionLink(SaveGame game, Match match, MessageView.Opener menu) {
        Long id = match.getCompetitionId();
        if (id == null) {
            return null;
        }
        if (game.getAllCups() != null) {
            for (com.rndmodgames.futtoboru.data.Competition cup : game.getAllCups()) {
                if (cup != null && id.equals(cup.getId()) && cup.getName() != null) {
                    return new EntityLink(cup.getName(), () -> {
                        if (menu != null) {
                            menu.cup(cup);
                        }
                    });
                }
            }
        }
        for (com.rndmodgames.futtoboru.data.League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league != null && id.equals(league.getId()) && league.getName() != null) {
                return new EntityLink(league.getName(), () -> {
                    if (menu != null) {
                        menu.league(league);
                    }
                });
            }
        }
        return null;
    }

    /** the letters whose action data is a match's id: the friendly's offer and its answers, a result and a preview */
    private static final java.util.Set<String> MATCH_LETTERS = java.util.Set.of(
            com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.MESSAGE_INVITATION,
            com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.MESSAGE_ACCEPTED,
            com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.MESSAGE_DECLINED,
            com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.MESSAGE_CANCELLED,
            com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.MESSAGE_LAPSED, "MATCH_RESULT", "MATCH_PREVIEW");

    /** the match a fixture or result letter is about (its action data is the match's id, played or not), or null */
    static Match matchOf(SaveGame game, Message m) {
        if (m.getMessageType() == null || !MATCH_LETTERS.contains(m.getMessageType())
                || !(m.getActionData() instanceof Number id)) {
            return null;
        }
        for (Club club : game.getAllClubs()) {
            if (club == null) {
                continue;
            }
            for (java.util.List<Match> list : java.util.Arrays.asList(club.getProposedMatches(),
                    club.getScheduledMatches(), club.getPlayedMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match x : list) {
                    if (x != null && x.getId() != null && x.getId() == id.longValue()) {
                        return x;
                    }
                }
            }
        }
        return null;
    }
}
