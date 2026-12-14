package com.rndmodgames.futtoboru.tables.club;

import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.math.BigDecimal;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20 lane D: the cards the Club Info and Club Detail screens share: the header card (badge, the name in the title
 * font, the full name and country under it, the ground picture in a thin rim on the right), the club's facts and the
 * ground's facts as aligned label/value rows, and the ground's history as prose at a readable width.
 */
final class ClubFacts {

    private ClubFacts() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** the header card; {@code picture} (the ground) may be null; {@code today} picks the season's kit for the crest */
    static VisTable header(Club club, Actor picture, java.time.LocalDate today) {
        VisTable card = Cards.card();
        // DESK-ART: the club's code-drawn crest (its kit pattern and a charge) in place of the initials badge
        com.rndmodgames.futtoboru.ui.gfx.PixelPicture crest = com.rndmodgames.futtoboru.ui.gfx.ClubCrest.picture(club,
                today, (int) UiTheme.size("crest.header.scale"));
        if (crest != null) {
            crest.setName(com.rndmodgames.futtoboru.ui.gfx.ClubCrest.CREST_NAME);
            card.add(crest).top().left().padRight(UiTheme.space("md"));
        } else {
            Table badge = Cards.badge(club.getName(), UiTheme.size("menu.badge"));
            if (badge != null) {
                card.add(badge).size(UiTheme.size("menu.badge")).top().left().padRight(UiTheme.space("md"));
            }
        }
        VisTable names = new VisTable(true);
        names.add(Cards.heading(club.getName(), "title")).left().row();
        if (club.getFullName() != null && !club.getFullName().equals(club.getName())) {
            names.add(Cards.tinted(club.getFullName(), "text.secondary")).left().row();
        }
        StringBuilder line = new StringBuilder();
        if (club.getCountry() != null) { // W65-15: the state the club played for on the day (Soviet Union in 1965)
            line.append(com.rndmodgames.futtoboru.system.data.StatesByDate.countryNameOf(club, today));
        }
        if (club.getYear() != null) {
            if (line.length() > 0) {
                line.append(",  ");
            }
            line.append(t("club_founded")).append(' ').append(club.getYear());
        }
        if (line.length() > 0) {
            names.add(Cards.tinted(line.toString(), "text.secondary")).left().row();
        }
        card.add(names).top().left().expandX();
        if (picture != null) {
            card.add(Cards.framed(picture)).top().right().padLeft(UiTheme.space("md"));
        }
        return card;
    }

    /** RIVAL-MONEY: the Balance row(s): exact for the viewer's own club, else a word and a band, and the last published report's figure */
    static final String BALANCE_NAME = "club_balance_fact";
    static final String REPORT_NAME = "club_report_fact";
    static final String EVENT_NAME = "club_event_fact_";
    static final String ADMIN_NAME = "club_admin_fact";

    static void balanceFacts(Table table, com.rndmodgames.futtoboru.game.Futtoboru game,
            com.rndmodgames.futtoboru.system.SaveGame save, Club club) {
        if (club.getClubBalance() == null) {
            return;
        }
        Club viewer = save == null ? null : save.getCurrentClub();
        boolean own = viewer != null && club.getId() != null && club.getId().equals(viewer.getId());
        String text = com.rndmodgames.futtoboru.engine.finances.PerceivedMoney.balance(save,
                com.rndmodgames.futtoboru.game.Futtoboru.randomOf(game), viewer, club);
        Cards.fact(table, LanguageModLoader.getValue("club_balance"), text,
                own && club.getClubBalance().signum() < 0 ? "state.negative" : null).setName(BALANCE_NAME);
        String admin = com.rndmodgames.futtoboru.engine.era.Consequences.administrationLine(save, club); // ASM-23b
        if (admin != null) {
            Cards.fact(table, "", admin, "state.negative").setName(ADMIN_NAME);
        }
        String report = own ? null : com.rndmodgames.futtoboru.engine.finances.PerceivedMoney.lastReport(save, club);
        if (report != null) {
            Cards.fact(table, "", report, null).setName(REPORT_NAME);
        }
        if (!own && save != null) { // PAR-LINE: the club's recent doings, as the paper told them (estimates only)
            java.time.LocalDate today = save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
            int n = 0;
            for (com.rndmodgames.futtoboru.data.AiClubEvent e : com.rndmodgames.futtoboru.engine.finances.AiClubEvents
                    .of(save, club.getId(), today == null ? null : today.minusDays(120), null)) {
                String line = com.rndmodgames.futtoboru.engine.finances.AiClubEvents.line(save, e,
                        LanguageModLoader::getValue);
                if (line != null && n++ < 2) {
                    Cards.fact(table, n == 1 ? LanguageModLoader.getValue("par_events_recent") : "",
                            com.rndmodgames.localization.GameFormat.mediumDate(e.getDay()) + ": " + line, null).setName(EVENT_NAME + n);
                }
            }
        }
    }
    /** the club's facts (name, full name, its country or state on {@code today} (W65-15, null = its own), founded) */
    static void clubFacts(Table table, Club club, java.time.LocalDate today) {
        Cards.fact(table, t("club_label_club"), club.getName());
        if (club.getFullName() != null && !club.getFullName().equals(club.getName())) {
            Cards.fact(table, t("club_full_name"), club.getFullName());
        }
        if (club.getCountry() != null) {
            Cards.fact(table, t("club_country"),
                    com.rndmodgames.futtoboru.system.data.StatesByDate.countryNameOf(club, today));
        }
        if (club.getYear() != null) {
            Cards.fact(table, t("club_founded"), club.getYear().toString());
        }
        // D60 P6: the club's stature as a word and stars (the figure only with "Show figures", D46)
        if (com.rndmodgames.futtoboru.engine.club.ClubStature.pointsOrNull(club) != null) {
            Cards.fact(table, t("club_stature"), stature(club));
        }
    }

    /** D60 P6 / D46: the club's stature as its word, the figure after it with "Show figures", and its stars */
    static VisTable stature(Club club) {
        double points = com.rndmodgames.futtoboru.engine.club.ClubStature.points(club);
        VisTable cell = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                t(com.rndmodgames.futtoboru.engine.club.ClubStature.wordKey(
                        com.rndmodgames.futtoboru.engine.club.ClubStature.of(club))),
                com.rndmodgames.futtoboru.engine.club.ClubStature.stars(club),
                com.rndmodgames.localization.GameFormat.integer(Math.round(points)), false);
        return com.rndmodgames.futtoboru.ui.UiTooltips.tipText(cell, t("club_stature_why"));
    }

    /** the ground card: name, capacity, built, value, ownership, land value or rent, total asset value; null without */
    static VisTable stadiumCard(Club club) {
        return stadiumCard(club, club);
    }

    /** the ground card as the secretary of {@code observer} knows it (how well he knows the ground sets the spread) */
    static VisTable stadiumCard(Club club, Club observer) {
        return stadiumCard(club, observer, null);
    }

    /** HON-a: "estimated" beside a ground figure when the data says it is a game estimate (the switch is on) */
    private static VisLabel groundMark(com.rndmodgames.futtoboru.system.data.GameData data, Stadium s, String field) {
        return com.rndmodgames.futtoboru.ui.RecordMarks.groundEstimated(data, s, field,
                com.rndmodgames.futtoboru.ui.RecordMarks.enabled())
                        ? com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_ground_tip") : null;
    }

    /** a fact row of a plain value with an optional mark beside it */
    private static void markedFact(VisTable card, String label, String value, VisLabel mark) {
        if (mark == null) {
            Cards.fact(card, label, value);
        } else {
            Cards.fact(card, label, com.rndmodgames.futtoboru.ui.RecordMarks.beside(new WrapLabel(value), mark));
        }
    }

    /**
     * the ground card as the secretary of {@code observer} knows it, with HON-a's quiet "estimated" marks read from
     * the game {@code data} (null: no marks)
     */
    static VisTable stadiumCard(Club club, Club observer, com.rndmodgames.futtoboru.system.data.GameData data) {
        return stadiumCard(club, observer, data, null);
    }

    /** the ground card as known on {@code today} (null: no date): a record gate dated later is not shown (H03-DATA) */
    static VisTable stadiumCard(Club club, Club observer, com.rndmodgames.futtoboru.system.data.GameData data,
            java.time.LocalDate today) {
        Stadium s = club.getStadium();
        if (s == null) {
            return null;
        }
        VisTable card = Cards.card();
        Cards.sectionKey(card, "club_stadium_information", 2);
        // DESK-ART: a small code-drawn picture of the ground (its stands, pavilion, banks and crowd from the ground data)
        com.rndmodgames.futtoboru.ui.gfx.PixelPicture vignette = com.rndmodgames.futtoboru.ui.gfx.GroundVignette.picture(s,
                (int) UiTheme.size("vignette.scale"));
        if (vignette != null) {
            vignette.setName(com.rndmodgames.futtoboru.ui.gfx.GroundVignette.VIGNETTE_NAME);
            card.add(vignette).colspan(2).left().padBottom(UiTheme.space("xs")).row();
        }
        Cards.fact(card, t("club_stadium"), s.getName());
        // STARS-04 (D46): capacity, pitch and accommodation as a word and stars (a figure only with "Show figures")
        if (s.getCapacity() != null) {
            Cards.fact(card, t("club_capacity"), com.rndmodgames.futtoboru.ui.RecordMarks.beside(
                    GroundRating.capacity(s, observer), groundMark(data, s, "capacity")));
        }
        Cards.fact(card, t("ground_pitch"), GroundRating.pitch(s, observer));
        String shape = PitchText.line(s); // PITCH-01a: the size and slope the match viewer draws
        if (shape != null) {
            Cards.fact(card, t("ground_pitch_shape"), shape);
        }
        Cards.fact(card, t("ground_accommodation"), GroundRating.accommodation(s, observer));
        String works = com.rndmodgames.futtoboru.engine.grounds.GroundWorks.builtLine(club); // GRD-01b
        if (works != null) {
            Cards.fact(card, t("ground_works_label"), works);
        }
        String gate = com.rndmodgames.futtoboru.engine.finances.AiGatePrices.whyLine(club); // GATE-02: an AI club's price, why
        if (gate != null) {
            Cards.fact(card, t("gate_why_label"), gate);
        }
        if (s.getBuiltYear() != null) {
            Cards.fact(card, t("club_built_year"), s.getBuiltYear().toString());
        }
        if (s.getValue() != null && s.getValue().compareTo(BigDecimal.ZERO) > 0) {
            markedFact(card, t("club_estimated_value"), Money.format(s.getValue()), groundMark(data, s, "value"));
        }
        Cards.fact(card, t("club_ownership"), s.isOwned() ? t("club_owned") : t("club_rented"));
        if (s.isOwned() && s.getLandValue() != null && s.getLandValue().compareTo(BigDecimal.ZERO) > 0) {
            markedFact(card, t("club_land_value"), Money.format(s.getLandValue()), groundMark(data, s, "landValue"));
        }
        if (!s.isOwned() && s.getAnnualRent() != null && s.getAnnualRent().compareTo(BigDecimal.ZERO) > 0) {
            markedFact(card, t("club_annual_rent"),
                    LanguageModLoader.format("club_per_year", Money.format(s.getAnnualRent())),
                    groundMark(data, s, "annualRent"));
        }
        // HON-a: the biggest crowd the ground held, where the data gives one, with its mark when it is an estimate
        com.rndmodgames.futtoboru.system.data.DataRecord record = data == null || s.getDataId() == null ? null
                : data.get(com.rndmodgames.futtoboru.system.data.GameData.GROUND, s.getDataId());
        com.rndmodgames.futtoboru.engine.grounds.GroundHistory.RecordGate crowd =
                com.rndmodgames.futtoboru.engine.grounds.GroundHistory.of(record).recordGateBy(today);
        if (crowd != null) {
            boolean estimated = com.rndmodgames.futtoboru.ui.RecordMarks.recordGateEstimated(data, s,
                    com.rndmodgames.futtoboru.ui.RecordMarks.enabled());
            markedFact(card, t("ground_record_gate"), LanguageModLoader.format("ground_record_gate_value",
                    com.rndmodgames.localization.GameFormat.integer(crowd.attendance()), crowd.date()),
                    estimated ? com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_ground_tip") : null);
        }
        if (s.isOwned()) {
            BigDecimal total = s.getTotalAssetValue();
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                Cards.fact(card, t("club_total_asset_value"), Money.format(total), "state.positive");
            }
        }
        return card;
    }

    /** the ground's history (description and source) as a card of prose, or null when it has none */
    static VisTable stadiumStory(Club club) {
        Stadium s = club.getStadium();
        boolean description = s != null && s.getDescription() != null && !s.getDescription().trim().isEmpty();
        boolean source = s != null && s.getUrlSource() != null && !s.getUrlSource().trim().isEmpty();
        if (!description && !source) {
            return null;
        }
        VisTable card = Cards.card();
        Cards.sectionKey(card, "club_historical_summary", 2);
        if (description) {
            VisLabel text = Cards.prose(s.getDescription(), "text.primary");
            card.add(text).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        if (source) {
            // U-12: a VisUI LinkLabel like every other link (skin colour, hand cursor, opens the browser)
            String url = s.getUrlSource();
            Cards.fact(card, t("club_source"), new LinkLabel(url, url));
        }
        return card;
    }
}
