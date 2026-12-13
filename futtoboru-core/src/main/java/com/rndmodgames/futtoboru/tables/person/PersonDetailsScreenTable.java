package com.rndmodgames.futtoboru.tables.person;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.format.DateTimeFormatter;
import java.util.Set;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.components.FlowGrid;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CareerLanguages;
import com.rndmodgames.futtoboru.engine.career.CareerLevels;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.ui.XpBar;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Person Details Screen Table v3 (PT-D02, UI-LINKS-A/LINK-02): the page of ANY person in the game. The player's own
 * manager page (who he is, his post and the committee's view of him, this season's record, the club's past seasons,
 * and links to the pages he uses most) is one case; every other person (committee men, trainers, candidates,
 * officials, free agents) gets a shorter read-only page of who he is and his post. Everything is read from the save
 * through {@link ManagerDetailsData} and is null-safe (PT-E01). Nationality and current country are now
 * {@link EntityLink} links to the country page (LINK-03).
 *
 * @author Geomancer86
 */
public class PersonDetailsScreenTable extends VisTable {

    /** CAREER-02: lines of why his name moved shown on the page */
    private static final int FAME_LINES = 3;
    /** CAREER-04a: why lines of his skills shown, and the cuts of the five skill words (the attribute scale) */
    private static final int CRAFT_LINES = 3;
    private static final String CLASSES_OFF = "lang_classes_off";
    private static final String WHY_OFF = "lang_classes_why_off";
    private static final String WHY_ON = "lang_classes_why_on";
    private static final String CLASSES_ON = "lang_classes_on";
    private static final double[] CRAFT_CUTS = { 7, 11, 15, 19 };
    private static final Set<GameScreenId> NO_LINK = Set.of(GameScreenId.PERSON_DETAILS, GameScreenId.AUTHORITY);

    private final Game game;
    private MainMenuManager menuManager;
    /** SUCC-13: the next rebuild shows the family screen (read once) */
    private boolean familyOpen;
    /** SUCC-09: the dynasty page replaces the page until "Back" */
    private boolean dynastyOpen;

    private final DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language

    public PersonDetailsScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
    }

    /** the menu the link buttons open screens through */
    /** D36-9b: the player's own person, shown as "Secretary" whatever an old save says */
    private Person owner;

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** TEST-01: a card's paragraph, narrow enough for two cards side by side in a 1280x720 window */
    private static float paragraph() {
        return UiTheme.size("col.xwide");
    }

    /** FIX-LANG-SELECT: the actor name of the evening classes list (tests find it by name) */
    public static final String CLASSES_SELECT = "lang-classes-select";

    /** FIX-LANG-SELECT (root fix): a lever on the page rebuilds it in place; the scroll pane above keeps its position */
    public void rebuildKeepingScroll(Person person) {
        com.badlogic.gdx.scenes.scene2d.ui.ScrollPane pane = null;
        for (com.badlogic.gdx.scenes.scene2d.Group g = getParent(); g != null; g = g.getParent()) {
            if (g instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                pane = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) g;
                break;
            }
        }
        float y = pane == null ? 0f : pane.getScrollY();
        updateDynamicPersonComponents(person);
        if (pane != null) {
            pane.layout();
            pane.setScrollY(y);
            pane.updateVisualScroll();
        }
    }

    /** rebuilds the page from the save: it is shown each time a person is opened (the owner, or a link to anyone) */
    public void updateDynamicPersonComponents(Person person) {
        clearChildren();
        top().left();
        if (person == null) {
            add(Cards.wrap(Cards.dim(PersonDisplay.unknown()))).left().top().minWidth(UiTheme.size("col.xwide"));
            return;
        }
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        Club club = person.getCurrentClubId() == null || save == null ? null : save.getClubById(person.getCurrentClubId());
        LocalDateTime today = save == null ? null : save.getGameDate();
        owner = save == null ? null : save.getOwner();
        if (person.getSeat() != null) { // UXP-19: a man of a committee, board or comision directiva
            familyOpen = false;
            dynastyOpen = false;
            if (save != null && menuManager != null) {
                add(PersonActions.other(save, person, club, menuManager)).top().left().growX().padBottom(UiTheme.space("sm")).row();
            }
            add(CommitteeSeatPage.of(save, person, club, menuManager)).top().left().growX();
            row();
            add().grow();
            return;
        }
        boolean family = familyOpen && save != null && person == owner;
        familyOpen = false;
        boolean dynasty = dynastyOpen && save != null && person == owner;
        dynastyOpen = false;
        if (dynasty) { // SUCC-09: "Your line"
            add(DynastyPage.of(save, "dynasty_back", () -> rebuildKeepingScroll(person))).left().top().grow();
            return;
        }
        if (family) { // SUCC-13: the family screen replaces the page until "Back"
            add(FamilyPage.of(save, person, () -> rebuildKeepingScroll(person))).left().top().grow();
            return;
        }
        ManagerDetailsData data = ManagerDetailsData.of(save, person, club, today);

        if (person == owner) {
            buildManagerPage(data, save, person);
        } else {
            buildGenericPage(data, save);
        }
    }

    /** LINK-02: the player's own full manager page (the committee, the record, the career, the links he uses). */
    private void buildManagerPage(ManagerDetailsData data, SaveGame save, Person person) {
        float gap = UiTheme.space("sm");
        // UXP-16: one primary action with its why line
        if (save != null && menuManager != null) {
            add(PersonActions.own(save, person, data.club,
                    game instanceof Futtoboru ? ((Futtoboru) game).getJobManager() : null, menuManager))
                    .colspan(2).top().left().growX().padBottom(gap);
            row();
        }
        add(identityCard(data, save)).top().left().growX().uniformX().padRight(gap).padBottom(gap);
        add(postCard(data, save)).top().left().growX().uniformX().padBottom(gap);
        row();
        add(recordCard(data)).top().left().growX().uniformX().padRight(gap).padBottom(gap);
        add(careerCard(data, save)).top().left().growX().uniformX().padBottom(gap);
        row();
        // CAREER-04a: the skills he learns by doing, as words and stars (D46), with the last why lines
        add(craftCard(person)).colspan(2).left().top().growX().padBottom(gap);
        row();
        // CAREER-12: retire, or the committee's men to follow him; the men before him
        if (save != null && game instanceof Futtoboru) {
            VisTable succession = SuccessionCard.of(save, person, ((Futtoboru) game).random(),
                    () -> rebuildKeepingScroll(save.getOwner()),
                    () -> {
                        if (menuManager != null && menuManager.getTopMenu() != null) {
                            menuManager.getTopMenu().openSuccessionChoice();
                        }
                    });
            if (succession != null) {
                add(succession).colspan(2).left().top().growX().padBottom(gap);
                row();
            }
        }
        // SUCC-13: the family screen
        VisTable familyCard = Cards.card("family_open");
        familyCard.add(Cards.dim(LanguageModLoader.getValue("family_open_hint"))).left().growX().row();
        VisTextButton familyButton = new VisTextButton(LanguageModLoader.getValue("family_open"));
        familyButton.setName(FamilyPage.OPEN_NAME);
        familyButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                familyOpen = true;
                rebuildKeepingScroll(person);
            }
        });
        familyCard.add(familyButton).left();
        add(familyCard).colspan(2).left().top().growX().padBottom(gap);
        row();
        // SUCC-09: "Your line", the men of this career in order
        VisTable lineCard = Cards.card("dynasty_title");
        lineCard.add(Cards.dim(LanguageModLoader.getValue("dynasty_open_hint"))).left().growX().row();
        VisTextButton lineButton = new VisTextButton(LanguageModLoader.getValue("dynasty_open"));
        lineButton.setName(DynastyPage.OPEN_NAME);
        lineButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                dynastyOpen = true;
                rebuildKeepingScroll(person);
            }
        });
        lineCard.add(lineButton).left();
        add(lineCard).colspan(2).left().top().growX().padBottom(gap);
        row();
        // CAREER-08: his background, the five audiences and his spells in posts
        add(SecretaryProfileCard.of(save, person, owner, data.club, menuManager)).colspan(2).left().top().growX().padBottom(gap);
        row();
        // CAREER-11: his languages as words and stars, and the evening classes lever with its fee and why line
        add(languagesCard(person, save)).colspan(2).left().top().growX().padBottom(gap);
        row();
        add(linksCard(data)).colspan(2).left().top().growX();
        row();
        // DELEG-01: what this man answers for the club (his standing policies), assign/revoke, his judging stars
        if (save != null && game instanceof Futtoboru) {
            VisTable responsibilities = ResponsibilitiesCard.of(save, person, ((Futtoboru) game).random(),
                    () -> rebuildKeepingScroll(person));
            if (responsibilities != null) {
                add(responsibilities).colspan(2).left().top().growX();
                row();
            }
        }
        add().grow();
        com.rndmodgames.futtoboru.ui.UiFit.fit(this); // POL-23: the cards' fixed columns give up a few pixels beside the scroll bar
    }

    /**
     * LINK-02: the read-only page of anyone who is not the player: who he is and his post. The committee's private view
     * of the player (confidence, warnings, wage band) and the player's own menu links are not shown for another man.
     */
    private void buildGenericPage(ManagerDetailsData data, SaveGame save) {
        float gap = UiTheme.space("sm");
        // UXP-16: one primary action fitting his role, with its why line
        if (save != null && menuManager != null) {
            add(PersonActions.other(save, data.person, data.club, menuManager)).colspan(2).top().left().growX()
                    .padBottom(gap);
            row();
        }
        add(identityCard(data, save)).top().left().growX().uniformX().padRight(gap).padBottom(gap);
        add(roleCard(data, save)).top().left().growX().uniformX().padBottom(gap);
        row();
        // CAREER-08: any secretary's profile: his skills, background, five audiences and spells
        if (SecretaryProfileCard.applies(data.person, owner)) {
            add(craftCard(data.person)).top().left().growX().uniformX().padRight(gap).padBottom(gap);
            add(SecretaryProfileCard.of(save, data.person, owner, data.club, menuManager)).top().left().growX().uniformX()
                    .padBottom(gap);
            row();
        }
        // REF-02 (D68): a man the papers named as a match official: his seasons, read-only history
        VisTable officials = officialsCard(data.person);
        if (officials != null) {
            add(officials).colspan(2).top().left().growX().padBottom(gap);
            row();
        }
        add().grow();
    }

    /** REF-02: the seasons this person is printed as a match official (Marindin, Clegg, Hughes), or null when none. */
    private VisTable officialsCard(Person p) {
        if (!(game instanceof Futtoboru) || p == null || p.getDataId() == null) {
            return null;
        }
        java.util.List<com.rndmodgames.futtoboru.history.OfficialsHistory> rows = com.rndmodgames.futtoboru.history.OfficialsHistory
                .ofPerson(((Futtoboru) game).getSession().database().getGameData(), p.getDataId());
        if (rows.isEmpty()) {
            return null;
        }
        VisTable card = Cards.card("off_person_title");
        card.add(com.rndmodgames.futtoboru.tables.history.OfficialsView.list(rows, true)).left().top();
        card.row();
        Cards.paragraph(card, LanguageModLoader.getValue("off_note"), paragraph() * 2);
        card.row();
        return card;
    }

    /** LINK-02: another man's post, in plain words: his profession, his club and league, the club he last left. */
    private VisTable roleCard(ManagerDetailsData d, SaveGame save) {
        Person p = d.person;
        VisTable card = Cards.card("pd_post");
        pair(card, "current_job", PersonDisplay.postName(p, owner, save));
        if (d.hasClub()) {
            clubPair(card, "current_club", d.club);
            leaguePair(card, d.league);
        } else {
            pair(card, "current_club", LanguageModLoader.getValue("person_no_club"));
        }
        Club previous = p.getPreviousClubId() == null || save == null ? null : save.getClubById(p.getPreviousClubId());
        previousClubPair(card, previous);
        return card;
    }

    private VisTable identityCard(ManagerDetailsData d, SaveGame save) {
        Person p = d.person;
        VisTable card = Cards.card("personal_details");
        pair(card, "name", text(joinName(p)));
        // LINK-03: the nationality and current country open the country page
        Cards.pair(card, LanguageModLoader.getValue("nationality"),
                EntityLink.toCountry(menuManager, p.getCountry(), PersonDisplay.country(p.getCountry())));
        pair(card, "player_birth_date", PersonDisplay.date(p.getBirthDate(), dateFormatter));
        pair(card, "age", d.age < 0 ? "-" : String.valueOf(d.age));
        Cards.pair(card, LanguageModLoader.getValue("current_country"),
                EntityLink.toCountry(menuManager, p.getCurrentCountry(), PersonDisplay.country(p.getCurrentCountry())));
        // STARS-01 (D46): his name in the game as a word and stars, the figure only with "Show figures" on
        Cards.pair(card, LanguageModLoader.getValue("pd_reputation"), com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(ManagerDetailsData.reputationKey(d.reputation)),
                ManagerDetailsData.reputationStars(d.reputation,
                        p == owner ? ManagerDetailsData.SELF_SPREAD : ManagerDetailsData.OTHER_SPREAD),
                GameFormat.integer(d.reputation), false), "tip_uxp17_reputation");
        if (p != owner) { // UXP-16: what you know of him comes through others: the doubt is in the stars
            Cards.paragraph(card, LanguageModLoader.getValue("uxp16_known_other"), paragraph()).colspan(2);
            card.row();
        }
        // SUCC-08 (D46): what the crowd at his club thinks of him, in words and stars, with why
        Club postClub = save != null && p.getCurrentClubId() != null ? save.getClubById(p.getCurrentClubId()) : null;
        if (postClub != null && save.getGameDate() != null) {
            com.rndmodgames.futtoboru.engine.career.ManagerStanding.live(p, postClub.getId(),
                    com.rndmodgames.futtoboru.engine.country.CountryContext.of(postClub), save.getGameDate().getYear());
        }
        String fansWhy = ManagerDetailsData.fanStandingWhy(p, p.getCurrentClubId());
        if (fansWhy != null) {
            int fanTier = com.rndmodgames.futtoboru.engine.career.ManagerStanding.tierAt(p, p.getCurrentClubId());
            Cards.pair(card, LanguageModLoader.getValue("fans_standing"),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                            ManagerDetailsData.fanStandingWord(fanTier), ManagerDetailsData.fanStandingStars(fanTier),
                            GameFormat.integer((int) Math.round(
                                    com.rndmodgames.futtoboru.engine.career.ManagerStanding.pointsAt(p, p.getCurrentClubId()))),
                            false), "tip_uxp17_fans");
            Cards.paragraph(card, fansWhy, paragraph()).colspan(2);
            card.row();
        }
        // SUCC-11: the old man on the committee backs him (or weighs on him), with why
        String backing = save != null ? com.rndmodgames.futtoboru.engine.jobs.SuccessionCare.backingWhy(p, save.getGameDate()) : null;
        if (backing != null) {
            Cards.paragraph(card, backing, paragraph()).colspan(2);
            card.row();
        }
        // CAREER-02: why it moved, the last three lines (words only)
        for (com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry e : ManagerDetailsData.fameWhy(p, FAME_LINES)) {
            Cards.paragraph(card, ManagerDetailsData.fameWhyLine(e), paragraph()).colspan(2);
            card.row();
        }
        return card;
    }

    private VisTable postCard(ManagerDetailsData d, SaveGame save) {
        Person p = d.person;
        VisTable card = Cards.card("pd_post");
        pair(card, "current_job", PersonDisplay.postName(p, owner, save));
        if (!d.hasClub() && p == owner && save != null
                && com.rndmodgames.futtoboru.engine.internationals.NationalJob.holds(save)) {
            // REV-NAT66: his post is a national side, not "no club yet"
            pair(card, "current_club", com.rndmodgames.futtoboru.engine.internationals.CallUps
                    .countryName(com.rndmodgames.futtoboru.engine.internationals.NationalJob.country(save)));
            return card;
        }
        if (!d.hasClub()) {
            pair(card, "current_club", LanguageModLoader.getValue("person_no_club"));
            Cards.paragraph(card, LanguageModLoader.getValue("pd_no_club_note"), paragraph()).colspan(2);
            card.row();
            return card;
        }
        clubPair(card, "current_club", d.club);
        leaguePair(card, d.league);
        if (d.inPostSince != null) {
            pair(card, "pd_since", GameFormat.mediumDate(d.inPostSince));
        }
        if (d.confidence >= 0) {
            // STARS-01 (D46): the committee's word and stars, the figure only with "Show figures" on
            Cards.pair(card, LanguageModLoader.getValue("committee_confidence"),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                            LanguageModLoader.getValue(Committee.confidenceKey(d.confidence)),
                            ManagerDetailsData.confidenceStars(d.confidence), GameFormat.integer(d.confidence), false),
                    "tip_uxp17_confidence");
            pair(card, "pd_warnings", d.warnings + " / 2");
            if (d.targetPosition != null) {
                pair(card, "pd_target", LanguageModLoader.getValue("pd_target_value").replace("{0}", String.valueOf(d.targetPosition)));
            }
            if (d.wageBandPence != null) {
                pair(card, "pd_wage_limit", com.rndmodgames.futtoboru.engine.finances.BookMoney.text(d.club,
                        com.rndmodgames.futtoboru.engine.committee.Committee.bandWeekly(d.club))); // ARGREV-13: the one figure the letters give, in club money
                Cards.paragraph(card, LanguageModLoader.format("uxp16_wage_why", com.rndmodgames.futtoboru.tables.club.ClubActions.bodyWord(save, d.club)), paragraph()).colspan(2); // UXP-16
                card.row();
            }
        }
        return card;
    }

    private VisTable recordCard(ManagerDetailsData d) {
        VisTable card = Cards.card("pd_record");
        if (!d.hasClub()) {
            Cards.paragraph(card, LanguageModLoader.getValue("pd_no_record"), paragraph()).colspan(2);
            card.row();
            return card;
        }
        String place = d.played == 0 && d.leaguePosition > 0
                ? LanguageModLoader.getValue("league_season_not_started") // QOL2-U3
                : d.leaguePosition > 0
                ? LanguageModLoader.getValue("pd_place_value").replace("{0}", String.valueOf(d.leaguePosition)).replace("{1}", String.valueOf(d.leagueSize))
                : PersonDisplay.unknown();
        pair(card, "pd_league_place", place);
        pair(card, "history_p", String.valueOf(d.played));
        pair(card, "history_w", String.valueOf(d.won));
        pair(card, "history_d", String.valueOf(d.drawn));
        pair(card, "history_l", String.valueOf(d.lost));
        pair(card, "pd_goals", d.goalsFor + " - " + d.goalsAgainst);
        pair(card, "history_pts", String.valueOf(d.points));
        return card;
    }

    private VisTable careerCard(ManagerDetailsData d, SaveGame save) {
        VisTable card = Cards.card("pd_career");
        Person p = d.person;
        Club previous = p.getPreviousClubId() == null || save == null ? null : save.getClubById(p.getPreviousClubId());
        previousClubPair(card, previous);
        if (!d.hasClub()) {
            Cards.paragraph(card, LanguageModLoader.getValue("uxp16_career_empty"), paragraph()).colspan(2); // UXP-16
            card.row();
            return card;
        }
        pair(card, "pd_titles", String.valueOf(d.titles));
        if (d.seasons.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("pd_career_none"), paragraph()).colspan(2);
            card.row();
            return card;
        }
        for (ManagerDetailsData.Season s : d.seasons) {
            String line = LanguageModLoader.getValue("pd_season_line")
                    .replace("{0}", String.valueOf(s.position())).replace("{1}", String.valueOf(s.points()));
            VisLabel value = WrapLabel.wrapped(s.champion() ? line + "  " + LanguageModLoader.getValue("pd_champions") : line);
            if (s.champion()) {
                value.setColor(UiTheme.color("state.positive"));
            }
            card.add(Cards.dim(s.name())).left().width(UiTheme.size("col.label"));
            card.add(value).left();
            card.row();
        }
        return card;
    }

    /**
     * CAREER-04a: his five skills (judging in its four groups, negotiating, administration, press, coaching and
     * tactics) as words and stars, with the doubt of a man judging himself, and the last lines of why they moved.
     */
    VisTable craftCard(Person p) {
        VisTable card = Cards.card("craft_title");
        Cards.paragraph(card, LanguageModLoader.getValue("craft_intro"), paragraph()).colspan(2);
        card.row();
        for (String skill : CraftLearning.SKILLS) {
            int level = CraftLearning.level(p, skill);
            if (level < 0) {
                continue;
            }
            Cards.pair(card, LanguageModLoader.getValue(CraftLearning.skillKey(skill)), PerceptionCard.verdict(
                    LanguageModLoader.getValue(CraftLearning.wordKey(level)),
                    PerceptionStars.around(level, CRAFT_CUTS, ManagerDetailsData.SELF_SPREAD),
                    GameFormat.integer(level), false), "tip_uxp17_craft");
        }
        if (owner != null && p == owner) { // SUCC-18 (D83 Q-11): his own XP and levels; other men keep words + stars
            xpBlock(card, p);
        }
        java.util.List<String> why = CraftLearning.whyLines(p, CRAFT_LINES);
        if (why.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("craft_why_none"), paragraph()).colspan(2);
            card.row();
        }
        for (String spec : why) {
            Cards.paragraph(card, WhyLine.text(spec), paragraph()).colspan(2);
            card.row();
        }
        return card;
    }

    /** SUCC-18: the manager XP bar and a level with a small bar per skill, for the player's own man only. */
    private void xpBlock(VisTable card, Person p) {
        java.util.Map<String, CareerLevels.SkillLevel> levels = CareerLevels.levels(p);
        if (levels.isEmpty()) {
            return;
        }
        card.add(Cards.titleLabel(LanguageModLoader.getValue("xp_title"))).left().colspan(2).padTop(UiTheme.space("sm"));
        card.row();
        int total = 0;
        int cap = 0;
        int nearest = Integer.MAX_VALUE;
        for (CareerLevels.SkillLevel s : levels.values()) {
            total += s.xp();
            cap += CareerLevels.xpOf(com.rndmodgames.futtoboru.data.StaffJudgement.MAX, 0);
            if (!s.top()) {
                nearest = Math.min(nearest, s.toNext());
            }
        }
        VisTable manager = new VisTable(true);
        manager.add(new XpBar(cap <= 0 ? 0 : total / (double) cap)).left().growX();
        manager.row();
        manager.add(Cards.dim(nearest == Integer.MAX_VALUE ? LanguageModLoader.getValue("xp_manager_top")
                : LanguageModLoader.format("xp_manager_text", GameFormat.integer(total), GameFormat.integer(nearest))))
                .left().growX();
        Cards.pair(card, LanguageModLoader.getValue("xp_manager"), manager);
        for (CareerLevels.SkillLevel s : levels.values()) {
            VisTable row = new VisTable(true);
            row.add(Cards.dim(LanguageModLoader.format("xp_level", "" + s.level()))).left().growX();
            row.row();
            row.add(new XpBar(s.fraction())).left().growX();
            row.row();
            row.add(Cards.dim(s.top() ? LanguageModLoader.getValue("xp_progress_top")
                    : LanguageModLoader.format("xp_progress", GameFormat.integer(s.into()),
                            GameFormat.integer(s.nextXp() - s.levelXp()), "" + (s.level() + 1)))).left().growX();
            Cards.pair(card, LanguageModLoader.getValue(CraftLearning.skillKey(s.skill())), row);
        }
    }

    /** CAREER-11: his languages (words and stars, D46) and the evening classes lever (a weekly fee, off by default) */
    VisTable languagesCard(Person p, SaveGame save) {
        VisTable card = Cards.card("lang_title");
        Cards.paragraph(card, LanguageModLoader.getValue("lang_intro"), paragraph()).colspan(2);
        card.row();
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (com.rndmodgames.futtoboru.data.language.LanguageSkill s : p.getLanguages()) {
            ids.add(s.getLanguage());
        }
        if (ids.isEmpty()) {
            ids.add(com.rndmodgames.futtoboru.system.data.LanguageData.ENGLISH);
        }
        for (String id : ids) {
            int level = CareerLanguages.speak(p, id);
            Cards.pair(card, com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable.languageName(id), PerceptionCard.verdict(
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable.LANGUAGE_LEVEL_KEY + level), PerceptionStars.whole(level + 1),
                    GameFormat.integer(level), false), "tip_uxp17_language");
        }
        String learning = p.getCraft() == null ? null : p.getCraft().getClassesLanguage();
        java.util.List<String> choices = CareerLanguages.classChoices(p);
        String classesKey = learning == null ? CLASSES_OFF : CLASSES_ON;
        // FIX-LANG-SELECT (producer 1965 sheet bug 8): pick the language from a list; the old cycling button rebuilt the page
        // on each click and the scroll jumped to the top
        java.util.List<String> labels = new java.util.ArrayList<>();
        labels.add(LanguageModLoader.getValue(CLASSES_OFF));
        for (String c : choices) {
            labels.add(LanguageModLoader.format(CLASSES_ON, com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable.languageName(c),
                    com.rndmodgames.futtoboru.engine.recruitment.Signings.money(CareerLanguages.classesFee())));
        }
        com.kotcrab.vis.ui.widget.VisSelectBox<String> classes = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        classes.setName(CLASSES_SELECT);
        classes.setItems(labels.toArray(new String[0]));
        classes.setSelectedIndex(learning == null || !choices.contains(learning) ? 0 : choices.indexOf(learning) + 1);
        classes.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                int at = classes.getSelectedIndex();
                CareerLanguages.setClasses(p, at <= 0 ? null : choices.get(at - 1));
                rebuildKeepingScroll(p);
            }
        });
        classes.setDisabled(choices.isEmpty());
        card.add(dimLabel(LanguageModLoader.getValue("lang_classes"))).left();
        card.add(classes).left();
        card.row();
        Cards.paragraph(card, LanguageModLoader.getValue(learning == null ? WHY_OFF : WHY_ON),
                paragraph()).colspan(2);
        card.row();
        for (String spec : CraftLearning.whyLines(p, CRAFT_LINES)) {
            if (spec.startsWith("lang_why_")) {
                Cards.paragraph(card, WhyLine.text(spec), paragraph()).colspan(2);
                card.row();
            }
        }
        return card;
    }

    private static com.kotcrab.vis.ui.widget.VisLabel dimLabel(String text) {
        return Cards.dim(text);
    }

    private VisTable linksCard(ManagerDetailsData d) {
        VisTable card = Cards.card("pd_links");
        // TEST-01: the links wrap onto more rows (in one row they pushed both columns past the window at 1280x720)
        FlowGrid buttons = new FlowGrid(UiTheme.size("col.wide"), 0f, UiTheme.space("xs"));
        for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(d.hasClub())) {
            if (NO_LINK.contains(entry.screen()) || entry.screen() == GameScreenId.HOME) {
                continue;
            }
            VisTextButton button = new VisTextButton(LanguageModLoader.getValue(entry.labelKey()));
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (menuManager != null) {
                        menuManager.openMenuEntry(entry.screen());
                    }
                }
            });
            buttons.addActor(button);
        }
        card.add(buttons).left().growX();
        return card;
    }

    private static String joinName(Person p) {
        String name = p.getName() == null ? "" : p.getName();
        String last = p.getLastname() == null ? "" : p.getLastname();
        return (name + " " + last).trim();
    }

    private static String text(String value) {
        return PersonDisplay.orUnknown(value);
    }

    /** a dim label (bundle key) and its value text */
    private static void pair(VisTable card, String labelKey, String value) {
        Cards.pair(card, LanguageModLoader.getValue(labelKey), WrapLabel.wrapped(value)); // POL-23: a long post name wraps
    }

    /** LINK-04: a club value that opens the club's page (plain text without a live menu). */
    private void clubPair(VisTable card, String labelKey, Club club) {
        Cards.pair(card, LanguageModLoader.getValue(labelKey),
                EntityLink.toClub(menuManager, club, PersonDisplay.orUnknown(club == null ? null : club.getName())));
    }

    /** LINK-04: the previous club, a link when known, "no club" otherwise. */
    private void previousClubPair(VisTable card, Club previous) {
        if (previous == null) {
            pair(card, "pd_previous_club", LanguageModLoader.getValue("person_no_club"));
        } else {
            clubPair(card, "pd_previous_club", previous);
        }
    }

    /** LINK-04: the club's competition (league), a link when known. */
    private void leaguePair(VisTable card, com.rndmodgames.futtoboru.data.League league) {
        Cards.pair(card, LanguageModLoader.getValue("pd_league"), EntityLink.toLeague(menuManager, league,
                PersonDisplay.orUnknown(league == null ? null : league.getName())));
    }
}
