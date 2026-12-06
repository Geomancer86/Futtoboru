package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-05 (D73, MANAGER_CAREER §3.2): the "Who decides" panel on the Committee screen: each power of the club, who
 * holds it today in words ("Transfer fees: the committee"), and a why line ("You propose; the committee votes it").
 * Read only; the holders are {@link ClubPowers}' (MGR-02's {@link ClubRoles#holderOf}). No hidden rules.
 */
public final class WhoDecidesPanel {

    private WhoDecidesPanel() {
    }

    /** One power in words: "Transfer fees: the committee" and its why line. */
    public record Line(String power, String text, String why) {
    }

    /** @return the panel's lines for the club on the date, as these roles give the holders */
    public static List<Line> lines(ClubRoles roles, Club club, LocalDate date, String bodyKind) {
        return lines(roles, club, date, bodyKind, null);
    }

    /**
     * MGR-07b: the panel's lines where the top post is another man's ({@code overName}: the man appointed over the
     * player, named with his post), or the player's own ({@code overName} null: "you").
     */
    public static List<Line> lines(ClubRoles roles, Club club, LocalDate date, String bodyKind, String overName) {
        List<Line> out = new ArrayList<>();
        String body = LanguageModLoader.getValue(key("who_body_", bodyKind(bodyKind)));
        for (ClubPowers.Decision d : ClubPowers.all(roles, club, date)) {
            boolean his = overName != null && ClubPowers.TOP_POST.equals(d.holder());
            String holder = ClubPowers.COMMITTEE.equals(d.holder()) ? body
                    : his ? overName : LanguageModLoader.getValue(key("who_holder_", d.holder()));
            String text = LanguageModLoader.format("who_decides_line",
                    LanguageModLoader.getValue(key("who_power_", d.power())), holder);
            String why;
            if (ClubPowers.COMMITTEE.equals(d.holder())) {
                why = LanguageModLoader.format(ClubPowers.TOP_POST.equals(d.proposer()) ? "who_why_committee_proposes"
                        : "who_why_committee", body);
            } else if (his) {
                why = LanguageModLoader.getValue("who_why_top_post_over");
            } else {
                why = LanguageModLoader.getValue(key("who_why_", d.holder()));
            }
            out.add(new Line(d.power(), text, why));
        }
        return out;
    }

    /** @return the panel for the club today: its heading, the post it reads for, each power and its why line */
    public static VisTable card(SaveGame game, Club club) {
        VisTable card = Cards.card();
        card.setName("who-decides");
        Cards.section(card, LanguageModLoader.getValue("who_decides_heading"), 1);
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        if (club == null || today == null) {
            return card;
        }
        float wide = UiTheme.size("text.wrap");
        card.add(Cards.prose(LanguageModLoader.format("who_decides_intro",
                RoleTitles.shownFor(game, club, game.getOwner()), club.getName()), "text.secondary")).left()
                .width(wide).minWidth(WrapLabel.narrowest()).row();
        String over = overName(game, club);
        for (Line line : lines(ClubPowers.roles(game), club, today, CommitteeBodies.kindOf(game, club), over)) {
            card.add(Cards.prose(line.text(), "text.primary")).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            card.add(Cards.prose(line.why(), "text.secondary")).left().width(wide).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("lg")).padBottom(UiTheme.space("xs")).row();
        }
        return card;
    }

    /**
     * MGR-07b: the man who holds the player's club's top post over him, in words ("John Smith, the Secretary-manager"),
     * or null while the post is the player's.
     */
    public static String overName(SaveGame game, Club club) {
        if (game == null || club == null || club != game.getCurrentClub() || ClubPowers.playerIsTopPost(game, club)) {
            return null;
        }
        Person man = StaffRoles.topPostOf(game, club);
        if (man == null) {
            return null;
        }
        String name = ((man.getName() == null ? "" : man.getName()) + " "
                + (man.getLastname() == null ? "" : man.getLastname())).trim();
        return LanguageModLoader.format("who_holder_top_post_over", name, RoleTitles.shown(game, club));
    }

    /** @return the bundle key of an id under a prefix ({@code who_power_retained_list}) */
    static String key(String prefix, String id) {
        return prefix + ClubPowers.keyPart(id);
    }

    private static String bodyKind(String kind) {
        return CommitteeBodies.BOARD.equals(kind) || CommitteeBodies.COMISION_DIRECTIVA.equals(kind) ? kind
                : CommitteeBodies.MEMBERS_COMMITTEE;
    }
}
