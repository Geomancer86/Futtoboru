package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.Map;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.Official;
import com.rndmodgames.futtoboru.engine.officials.OfficialsText;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REF-01 (D46): the officials of a fixture as the secretary sees them, one line each: "Referee  Mr J. Hartley
 * (Bolton)  Firm ★★★★☆, misses little", then each club's umpire. The stars are as precise as his view (narrower after
 * the man has stood at the club's matches; his own umpire exact). Shown on the match preview and the result.
 */
public final class OfficialsCard {

    /** the preview's card */
    public static final String NAME = "preview-officials";
    /** one official's line */
    public static final String LINE_NAME = "official-line";

    private OfficialsCard() {
    }

    /** @return the card of a fixture for the game's club: a heading and the three officials */
    public static VisTable card(SaveGame save, Match match) {
        MatchOfficials.Crew crew = MatchOfficials.of(save, match);
        Club mine = save.getCurrentClub();
        Map<String, Integer> seen = MatchOfficials.exposure(save, mine);
        Map<String, Integer> season = MatchOfficials.exposureInSeasonOf(save, mine, match);
        VisTable card = new VisTable();
        card.setName(NAME);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("official_heading"));
        heading.setColor(UiTheme.color("text.heading"));
        card.add(heading).colspan(2).left().row();
        Club home = save.getClubById(match.getHomeClubId());
        Club away = save.getClubById(match.getAwayClubId());
        addRow(card, LanguageModLoader.getValue("official_referee"), crew.referee(), mine, seen, season);
        addRow(card, umpireLabel(home, crew, 1), crew.homeUmpire(), mine, seen, season);
        addRow(card, umpireLabel(away, crew, 2), crew.awayUmpire(), mine, seen, season);
        return card;
    }

    /** "Preston North End's umpire" */
    public static String umpireLabel(Club club) {
        return umpireLabel(club, false);
    }

    /** FIX-MATCHREV: as below, or "First linesman" / "Second linesman" when the crew's linesmen are neutral (1965) */
    public static String umpireLabel(Club club, MatchOfficials.Crew crew, int which) {
        return crew.neutral() ? LanguageModLoader.getValue(which == 1 ? "official_linesman_neutral_1" : "official_linesman_neutral_2")
                : umpireLabel(club, crew.linesmen());
    }

    /** "Preston North End's umpire", or "Preston North End's linesman" from 1891-92 (ERA-1891-VIEW) */
    public static String umpireLabel(Club club, boolean linesmen) {
        return LanguageModLoader.format(linesmen ? "official_linesman_of" : "official_umpire_of",
                club != null && club.getName() != null ? club.getName() : "?");
    }

    /** a label and an official's entry on one row of {@code table} */
    public static void addRow(VisTable table, String label, Official o, Club observer, Map<String, Integer> seen) {
        addRow(table, label, o, observer, seen, null);
    }

    /**
     * POL-25: as above; an official has no page of his own, so his name carries a small card on hover
     * ({@link #cardText}): name, home town, the matches he has taken of ours this season ({@code season}, may be null).
     */
    public static void addRow(VisTable table, String label, Official o, Club observer, Map<String, Integer> seen,
            Map<String, Integer> season) {
        // UX-SWEEP: the label wraps in its column, so "Preston North End's umpire" is never cut short
        VisLabel l = CompetitionUi.dim(label);
        l.setWrap(true);
        l.setAlignment(com.badlogic.gdx.utils.Align.topLeft);
        table.add(l).left().top().width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
        table.add(entry(o, MatchOfficials.eyeView(o, observer, seen),
                season != null ? season.getOrDefault(o.id(), 0) : 0)).left().padTop(UiTheme.space("xxs")).row();
    }

    /** POL-25: name of an official's name label (it carries the hover card) */
    public static final String NAME_LABEL = "official-name";

    /** POL-25: "Mr J. Hartley, of Bolton. He has taken 3 of your matches this season." (an umpire has no town) */
    public static String cardText(Official o, int matchesThisSeason) {
        String who = OfficialsText.name(o, LanguageModLoader::getValue);
        String taken = LanguageModLoader.format(matchesThisSeason == 0 ? "official_card_taken_none"
                : matchesThisSeason == 1 ? "official_card_taken_one" : "official_card_taken",
                GameFormat.integer(matchesThisSeason));
        return o.town() != null ? LanguageModLoader.format("official_card_town", who, o.town(), taken)
                : LanguageModLoader.format("official_card_notown", who, taken);
    }

    /**
     * "Mr J. Hartley (Bolton)  Firm ★★★★☆, misses little" (the stars as precise as {@code eye}). FIX-SPILL: the man
     * and his verdict sit side by side where there is room and the verdict goes under the name where there is not
     * (the result's facts beside the ground's picture: one line was ~490 px in a ~380 px column).
     */
    public static VisTable entry(Official o, Perception.Range eye) {
        return entry(o, eye, 0);
    }

    /** as {@link #entry(Official, Perception.Range)}, with the hover card telling {@code matchesThisSeason} */
    public static VisTable entry(Official o, Perception.Range eye, int matchesThisSeason) {
        VisTable who = new VisTable();
        VisLabel nameLabel = new WrapLabel(OfficialsText.name(o, LanguageModLoader::getValue));
        nameLabel.setName(NAME_LABEL);
        UiTooltips.tipText(nameLabel, cardText(o, matchesThisSeason));
        who.add(nameLabel).left();
        if (o.fromClub()) {
            who.add(CompetitionUi.dim(LanguageModLoader.getValue("official_umpire_own"))).left()
                    .padLeft(UiTheme.space("xs"));
        }
        VisTable verdict = new VisTable();
        verdict.add(new WrapLabel(LanguageModLoader.getValue(MatchOfficials.mannerKey(o)))).left()
                .padRight(UiTheme.space("xs"));
        verdict.add(PerceptionCard.stars(MatchOfficials.stars(eye))).left();
        verdict.add(new WrapLabel(LanguageModLoader.format("official_eye_tail",
                LanguageModLoader.getValue(MatchOfficials.eyeKey(eye))))).left();
        SideBySide t = new SideBySide(who, verdict, UiTheme.space("sm"), 0f, false);
        t.setName(LINE_NAME);
        return t;
    }
}
