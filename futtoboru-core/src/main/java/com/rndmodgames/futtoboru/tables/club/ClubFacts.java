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
        Stadium s = club.getStadium();
        if (s == null) {
            return null;
        }
        VisTable card = Cards.card();
        Cards.section(card, t("club_stadium_information"), 2);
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
            Cards.fact(card, t("club_capacity"), GroundRating.capacity(s, observer));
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
            Cards.fact(card, t("club_estimated_value"), Money.format(s.getValue()));
        }
        Cards.fact(card, t("club_ownership"), s.isOwned() ? t("club_owned") : t("club_rented"));
        if (s.isOwned() && s.getLandValue() != null && s.getLandValue().compareTo(BigDecimal.ZERO) > 0) {
            Cards.fact(card, t("club_land_value"), Money.format(s.getLandValue()));
        }
        if (!s.isOwned() && s.getAnnualRent() != null && s.getAnnualRent().compareTo(BigDecimal.ZERO) > 0) {
            Cards.fact(card, t("club_annual_rent"), LanguageModLoader.format("club_per_year", Money.format(s.getAnnualRent())));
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
        Cards.section(card, t("club_historical_summary"), 2);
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
