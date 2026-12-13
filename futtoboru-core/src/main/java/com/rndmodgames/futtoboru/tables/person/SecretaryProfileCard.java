package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.career.Spells;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.tables.club.CommitteeReadout;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-08: the secretary's profile for ANY secretary, the player or an AI man: where he came from, the five
 * audiences as words and 1-5 stars (D46) each with its last why lines (his committee, his players, the press, the
 * football world, his peers at the governing body), and the table of his spells in posts. Reads the save null-safe;
 * the skills card is the page's own ({@code PersonDetailsScreenTable#craftCard}). The spread of a star rating follows
 * the observer: exact where he is told in so many words, wider where he hears it by hearsay.
 */
public final class SecretaryProfileCard {

    /** the dressing room as 0..100 (neutral 50) cut into five words (placeholder, D30) */
    static final double[] ROOM_CUTS = { 20, 40, 60, 80 };
    /** the press as 0..200 (a relation of -100..100 plus 100), as {@code PressRelations} cuts it */
    static final double[] PRESS_CUTS = { 40, 80, 120, 160 };
    static final int WHY_LINES = 2;
    /** GB-2: the offices row of the secretary profile */
    public static final String OFFICES_NAME = "sp-offices";
    /** the doubt of the captain's word to the man himself, and of a stranger's view of the dressing room */
    public static final double ROOM_SPREAD_OWN = 1.0;
    public static final double ROOM_SPREAD_OTHER = 2.0;

    private SecretaryProfileCard() {
    }

    /** @return true when the page of this man carries the profile: he has a record as a secretary, or is the player */
    public static boolean applies(Person p, Person owner) {
        return p != null && (p == owner || p.getBackgroundId() != null || p.getCraft() != null
                || !p.getSpells().isEmpty() || p.getJudgement() != null && p.getCurrentClubId() != null);
    }

    /** @return the bundle key of the word of a dressing-room value ({@code dr_word_1..5}) */
    public static String roomKey(double room) {
        return "dr_word_" + PerceptionStars.band(roomScale(room), ROOM_CUTS);
    }

    public static PerceptionStars.Rating roomStars(double room, double spread) {
        return PerceptionStars.around(roomScale(room), ROOM_CUTS, spread);
    }

    private static double roomScale(double room) {
        return (room + DressingRoom.MAX) / 2;
    }

    /**
     * DIFF-04: the player's game aids ("Game aid: Born linguist") and, on Custom with a milestone reached, the card that
     * offers one more pick with its why line ("The club won the League.") and one button for each pick he may take.
     */
    static void gameAid(VisTable card, SaveGame save, float wrap) {
        java.util.List<String> picks = com.rndmodgames.futtoboru.system.newgame.RpgPicks.of(save);
        if (!picks.isEmpty()) {
            Cards.paragraph(card, com.rndmodgames.futtoboru.system.newgame.RpgPicks.recordLine(picks), wrap).colspan(2);
            card.row();
        }
        if (com.rndmodgames.futtoboru.system.newgame.RpgPicks.pending(save) <= 0) {
            return;
        }
        Cards.paragraph(card, com.rndmodgames.futtoboru.system.newgame.RpgPicks.milestoneText(save), wrap).colspan(2);
        card.row();
        VisTable choices = new VisTable();
        choices.setName("rpg-milestone");
        for (String id : com.rndmodgames.futtoboru.system.newgame.RpgPicks.ALL) {
            if (com.rndmodgames.futtoboru.system.newgame.RpgPicks.isFlaw(id) || !com.rndmodgames.futtoboru.system.newgame.RpgPicks
                    .canTake(com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.level(save), picks, id,
                            com.rndmodgames.futtoboru.system.newgame.RpgPicks.milestonesEarned(save))) {
                continue;
            }
            com.kotcrab.vis.ui.widget.VisTextButton take = new com.kotcrab.vis.ui.widget.VisTextButton(
                    LanguageModLoader.format("rpg_milestone_take", com.rndmodgames.futtoboru.system.newgame.RpgPicks.name(id)));
            take.setName("rpg-take-" + id);
            take.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (com.rndmodgames.futtoboru.system.newgame.RpgPicks.takeMilestone(save, id)) {
                        choices.clear();
                        choices.add(new WrapLabel(com.rndmodgames.futtoboru.system.newgame.RpgPicks.recordLine(
                                com.rndmodgames.futtoboru.system.newgame.RpgPicks.of(save)))).left();
                    }
                }
            });
            choices.add(take).left().padBottom(UiTheme.space("xs")).row();
        }
        card.add(choices).colspan(2).left().row();
    }

    /** the card: his background, the five audiences, the spells table */
    public static VisTable of(SaveGame save, Person p, Person owner, Club club) {
        return of(save, p, owner, club, null);
    }

    /** UXP-16: as above, each club of his spells a link to its page when a menu is given */
    public static VisTable of(SaveGame save, Person p, Person owner, Club club,
            com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        VisTable card = Cards.card(rungKey(save, club, "sp_title"));
        float wrap = UiTheme.size("col.xwide");
        boolean self = p == owner;
        // where he came from
        String bg = p.getBackgroundId() == null ? Backgrounds.DEFAULT : p.getBackgroundId();
        String bgKey = "career_bg_" + bg;
        Cards.pair(card, LanguageModLoader.getValue("career_background"), new WrapLabel(LanguageModLoader.getValue(bgKey)));
        if (self && save != null) {
            gameAid(card, save, wrap);
        }
        // 1. his committee
        ClubCommittee committee = club == null ? null : club.getCommittee();
        if (committee != null) {
            int confidence = committee.getConfidence();
            audience(card, rungKey(save, club, "sp_aud_committee"), PerceptionCard.verdict(
                    LanguageModLoader.getValue(Committee.confidenceKey(confidence)),
                    ManagerDetailsData.confidenceStars(confidence), GameFormat.integer(confidence), false));
            for (CommitteeMover m : CommitteeReadout.lately(committee).subList(0,
                    Math.min(WHY_LINES, CommitteeReadout.lately(committee).size()))) {
                Cards.paragraph(card, LanguageModLoader.format(CommitteeReadout.moverKey(m), m.args("")), wrap)
                        .colspan(2);
                card.row();
            }
        } else {
            audience(card, rungKey(save, club, "sp_aud_committee"), new WrapLabel(LanguageModLoader.getValue("sp_aud_none")));
        }
        // 2. his players: the captain's word, one star of doubt to himself, wider to another man
        double room = DressingRoom.of(p);
        audience(card, "sp_aud_players", PerceptionCard.verdict(LanguageModLoader.getValue(roomKey(room)),
                roomStars(room, self ? ROOM_SPREAD_OWN : ROOM_SPREAD_OTHER), GameFormat.integer((int) Math.round(room)),
                false));
        List<DressingRoom.Entry> why = DressingRoom.entries(p);
        if (why.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("dr_why_none"), wrap).colspan(2);
            card.row();
        }
        for (DressingRoom.Entry e : why.subList(0, Math.min(WHY_LINES, why.size()))) {
            Cards.paragraph(card, roomLine(e), wrap).colspan(2);
            card.row();
        }
        // 3. the press: the mean of his club's papers, he reads them
        PressBook book = committee == null ? null : committee.getPress();
        if (book != null && !book.getPapers().isEmpty()) {
            double sum = 0;
            for (PressBook.Entry e : book.getPapers()) {
                sum += e.getRelation();
            }
            int mean = (int) Math.round(sum / book.getPapers().size());
            audience(card, "sp_aud_press", PerceptionCard.verdict(
                    LanguageModLoader.getValue(PressRelations.relationKey(mean)),
                    PerceptionStars.around(mean + PressRelations.LIMIT, PRESS_CUTS, 1.0), GameFormat.integer(mean), false));
            if (book.getLastStatement() != null) {
                Cards.paragraph(card, LanguageModLoader.format("sp_press_last",
                        LanguageModLoader.getValue(PressRelations.statementKey(book.getLastStatement()))), wrap)
                        .colspan(2);
                card.row();
            }
        } else {
            audience(card, "sp_aud_press", new WrapLabel(LanguageModLoader.getValue("sp_aud_none")));
        }
        // 4. the football world: his name, by hearsay
        int fame = p.getReputation() == null ? 50 : p.getReputation();
        audience(card, "sp_aud_fame", PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(fame)),
                ManagerDetailsData.reputationStars(fame,
                        self ? ManagerDetailsData.SELF_SPREAD : ManagerDetailsData.OTHER_SPREAD),
                GameFormat.integer(fame), false));
        for (com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry e : ManagerDetailsData.fameWhy(p, WHY_LINES)) {
            Cards.paragraph(card, ManagerDetailsData.fameWhyLine(e), wrap).colspan(2);
            card.row();
        }
        // 5. his peers at the governing body: votes are counted in public (only the player sits in the room)
        if (self && save != null) {
            Delegate.Standing standing = Delegate.standing(save);
            audience(card, rungKey(save, club, "sp_aud_peers"), PerceptionCard.verdict(LanguageModLoader.getValue(standing.wordKey()),
                    standing.rating(), GameFormat.integer(standing.points()), false));
            // GB-2: the offices he holds (the League management committee beside the club's delegate seat)
            Integer since = com.rndmodgames.futtoboru.engine.era.Committee.since(save,
                    com.rndmodgames.futtoboru.engine.era.Committee.BODY,
                    com.rndmodgames.futtoboru.engine.era.Committee.OFFICE);
            // GB-3: the FA council (the Association route) beside it, one per route (D64-7)
            Integer council = com.rndmodgames.futtoboru.engine.era.Council.FA.since(save);
            StringBuilder held = new StringBuilder();
            if (since != null) {
                held.append(LanguageModLoader.format("sp_offices_committee", since));
            }
            if (council != null) {
                held.append(held.length() == 0 ? "" : "; ").append(LanguageModLoader.format("sp_offices_council",
                        council));
            }
            WrapLabel offices = new WrapLabel(held.length() == 0 ? LanguageModLoader.getValue("sp_offices_none")
                    : held.toString());
            offices.setName(OFFICES_NAME);
            Cards.pair(card, LanguageModLoader.getValue("sp_offices"), offices);
        } else {
            audience(card, rungKey(save, club, "sp_aud_peers"), new WrapLabel(LanguageModLoader.getValue("sp_aud_peers_unknown")));
        }
        // CAREER-05: the styles he has run, words and stars (the best three)
        List<java.util.Map.Entry<String, Double>> styles = com.rndmodgames.futtoboru.engine.team.StyleHabits.known(p);
        if (!styles.isEmpty()) {
            Cards.pair(card, LanguageModLoader.getValue("sp_styles"), new WrapLabel(LanguageModLoader.getValue("sp_styles_known")));
        }
        for (java.util.Map.Entry<String, Double> e : styles.subList(0, Math.min(3, styles.size()))) {
            Cards.pair(card, com.rndmodgames.futtoboru.engine.team.StyleHabits.name(e.getKey()), PerceptionCard.verdict(
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.team.Familiarity.word(e.getValue()).key()),
                    com.rndmodgames.futtoboru.engine.team.Familiarity.stars(e.getValue()),
                    GameFormat.integer((int) Math.round(e.getValue())), false), "tip_uxp17_style");
        }
        // the spells
        card.addSeparator().colspan(2).padTop(UiTheme.space("xs"));
        card.row();
        card.add(Cards.titleLabel(LanguageModLoader.getValue("sp_spells"))).left().colspan(2);
        card.row();
        List<Spells.Spell> spells = Spells.rows(p, p.getCurrentClubId());
        if (spells.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("sp_spells_none"), wrap).colspan(2);
            card.row();
        }
        for (Spells.Spell s : spells) {
            Club spellClub = s.clubId() == null || save == null ? null : save.getClubById(s.clubId());
            if (menu != null && spellClub != null) { // UXP-16: each club of his career is a link
                card.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menu, spellClub, spellClub.getName()))
                        .left().minWidth(UiTheme.size("col.label"));
                card.add(new WrapLabel(spellLine(s))).left();
                card.row();
            } else {
                Cards.pair(card, s.club().isEmpty() ? PersonDisplay.unknown() : s.club(), new WrapLabel(spellLine(s)));
            }
        }
        // CAREER-10: his honours, and who served longest at his club and in the game
        card.addSeparator().colspan(2).padTop(UiTheme.space("xs"));
        card.row();
        LegacyCard.honours(card, p, wrap);
        LegacyCard.longest(card, save, club, wrap);
        return card;
    }

    /** REV65-03: the audience words of a club on the manager rung ("_mgr": the board, the directors, fellow managers) */
    public static String rungKey(SaveGame save, Club club, String key) {
        boolean manager = save != null && club != null && com.rndmodgames.futtoboru.engine.club.ClubRoles
                .isManager(com.rndmodgames.futtoboru.engine.club.RoleTitles.of(save, club).rung());
        // NATARG: a national side's man without a club is the side's manager (the desk calls him so), never the secretary
        manager = manager || (club == null && com.rndmodgames.futtoboru.engine.internationals.NationalJob.deskOnly(save));
        return manager ? key + "_mgr" : key;
    }

    private static void audience(VisTable card, String nameKey, com.badlogic.gdx.scenes.scene2d.Actor value) {
        Cards.pair(card, LanguageModLoader.getValue(nameKey), value);
    }

    /** "1889-90 to 1891-92, one title: dismissed" */
    static String spellLine(Spells.Spell s) {
        String years = s.running() ? LanguageModLoader.format("sp_spell_since", Season.shown(s.from()))
                : LanguageModLoader.format("sp_spell_years", Season.shown(s.from()), Season.shown(Math.max(s.from(), s.to())));
        String honours = s.honours() <= 0 ? "" : ", " + LanguageModLoader.format("sp_spell_titles", s.honours());
        String endKey = "sp_end_" + s.end();
        String end = s.running() ? "" : ": " + LanguageModLoader.getValue(endKey);
        return years + honours + end;
    }

    /** "1889-90: his men thought better of him: a promise kept" */
    static String roomLine(DressingRoom.Entry e) {
        String key = e.change() > 0 ? "dr_line_up" : "dr_line_down";
        String whyKey = "dr_why_" + e.source();
        return LanguageModLoader.format(key, Season.shown(e.year()), LanguageModLoader.getValue(whyKey));
    }
}
