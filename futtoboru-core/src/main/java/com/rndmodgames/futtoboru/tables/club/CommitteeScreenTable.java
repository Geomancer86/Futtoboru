package com.rndmodgames.futtoboru.tables.club;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.jobs.StatusChip;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-05: the Committee screen of the player's club (club menu): the season's expectations, the confidence in the
 * secretary in words, warnings given, and the members (name, role, occupation, year of birth). No numbers for the
 * confidence: the committee speaks in words.
 *
 * <p>U-20 lane D: the standing of the secretary (confidence and warnings as chips) and the season's expectations on
 * cards, the members as a table of their own (header, row bands from the in-game walker).
 */
public class CommitteeScreenTable extends VisTable {

    private final Futtoboru game;

    public CommitteeScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void updateDynamicComponents() {
        clear();
        top().left();
        SaveGame currentGame = game.getSession().getGame();
        Club club = currentGame != null ? currentGame.getCurrentClub() : null;
        if (club == null) {
            add(new VisLabel(LanguageModLoader.getValue("club_none_selected"))).left().pad(UiTheme.space("lg"));
            return;
        }
        ClubCommittee c = club.getCommittee();
        float gap = UiTheme.space("sm");

        add(com.rndmodgames.futtoboru.ui.UiTooltips.term(Cards.heading(LanguageModLoader.format("committee_title", club.getName()), "title"), "committee_title")).colspan(2).left()
                .pad(gap).row();

        if (c == null || c.getSeasonYear() == null) {
            add(Cards.prose(LanguageModLoader.getValue("committee_no_season"), "text.primary")).colspan(2).left()
                    .width(UiTheme.size("text.wrap")).pad(gap);
            return;
        }

        // the secretary's standing: who, the confidence in words, warnings
        VisTable standing = Cards.card();
        Person secretary = c.getSecretaryId() != null ? personById(currentGame, c.getSecretaryId()) : null;
        Cards.fact(standing, LanguageModLoader.getValue("committee_secretary"), secretary != null
                ? (secretary.getName() + " " + secretary.getLastname()).trim()
                : LanguageModLoader.getValue("committee_secretary_none"));
        chipRow(standing, LanguageModLoader.getValue("committee_confidence"),
                LanguageModLoader.getValue(Committee.confidenceKey(c.getConfidence())), confidenceColour(c.getConfidence()));
        String warnings = c.getWarnings() >= 2 ? "committee_warnings_final"
                : c.getWarnings() == 1 ? "committee_warnings_one" : "committee_warnings_none";
        chipRow(standing, LanguageModLoader.getValue("committee_warnings"), LanguageModLoader.getValue(warnings),
                c.getWarnings() >= 2 ? "state.negative" : c.getWarnings() == 1 ? "state.warning" : "text.secondary");

        // the season's expectations (and the wage band that needs a vote)
        VisTable expectations = Cards.card();
        Cards.section(expectations, LanguageModLoader.format("committee_expectations", Season.label(c.getSeasonYear())), 1);
        for (String line : CommitteeManager.expectationLines(currentGame, c, club)) {
            expectations.add(Cards.prose("- " + line, "text.primary")).left().width(UiTheme.size("text.wrap.narrow"))
                    .row();
        }

        add(standing).top().left().growX().fillY().pad(gap);
        add(expectations).top().left().growX().fillY().pad(gap);
        row();

        // members: a table of their own (header, bands)
        add(Cards.heading(LanguageModLoader.getValue("committee_members"), "subheading")).colspan(2).left()
                .padLeft(gap).padTop(gap).row();
        VisTable members = new VisTable(true);
        for (String key : new String[] { "committee_col_name", "committee_col_role", "committee_col_occupation",
                "committee_col_born" }) {
            members.add(Cards.header(LanguageModLoader.getValue(key))).left().minWidth(UiTheme.size("col.label"));
        }
        members.row();
        for (CommitteeMember m : c.getMembers()) {
            members.add(new VisLabel(m.getFullName())).left();
            members.add(new VisLabel(LanguageModLoader.getValue(Committee.roleKey(m.getRole())))).left();
            members.add(new VisLabel(LanguageModLoader.getValue(Committee.occupationKey(m.getOccupation())))).left();
            members.add(new VisLabel(m.getBirthYear() != null ? String.valueOf(m.getBirthYear()) : "")).left();
            members.row();
        }
        add(members).colspan(2).top().left().growX().pad(gap);
    }

    /** a fact row whose value is a chip in a state colour */
    private static void chipRow(VisTable table, String label, String value, String colourToken) {
        VisLabel k = new VisLabel(label);
        k.setColor(UiTheme.color("text.secondary"));
        table.add(k).left().minWidth(UiTheme.size("col.label")).padRight(UiTheme.space("sm"));
        table.add(new StatusChip(value, colourToken)).left().expandX();
        table.row();
    }

    private static String confidenceColour(int confidence) {
        return confidence >= 65 ? "state.positive" : confidence >= 35 ? "text.secondary"
                : confidence >= 20 ? "state.warning" : "state.negative";
    }

    private static Person personById(SaveGame game, Long id) {
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
