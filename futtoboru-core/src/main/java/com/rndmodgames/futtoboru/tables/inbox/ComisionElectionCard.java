package com.rndmodgames.futtoboru.tables.inbox;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ComisionElection;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-12 (D46): the block under a comision directiva's election letters. The notice: the opposition's strength in a
 * word and the stars the club is unsure of. The result: the margin of the vote (word + stars), the comision's
 * confidence now (word + stars), the why line and the paper's line. Shown only while the letter is the club's latest
 * election (an older letter keeps its text alone).
 */
public final class ComisionElectionCard {

    public static final String TABLE_NAME = "comision-election";
    /** the confidence of a comision cut into five words, as the Committee screen's (placeholder, D30) */
    static final double[] CONFIDENCE_CUTS = { 25, 40, 60, 80 };

    private ComisionElectionCard() {
    }

    /** @return the block of this letter, or null when it is not an election letter (or no longer the latest) */
    public static VisTable of(SaveGame game, Message letter) {
        Club club = ComisionElections.clubOf(game, letter);
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        int confidence = c.getConfidence();
        if (ComisionElections.MSG_NOTICE.equals(letter.getMessageType())) {
            String word = LanguageModLoader.getValue(ComisionElections.threatKey(confidence));
            row(t, LanguageModLoader.getValue("comision_card_threat"), word, ComisionElections.threat(confidence),
                    "comision-threat");
            return t;
        }
        ComisionElection e = c.getElection();
        if (e == null || e.getDay() == null || letter.getMessageTime() == null
                || !e.getDay().toLocalDate().equals(letter.getMessageTime().toLocalDate())) {
            return null;
        }
        double lead = Math.abs(e.getShare() - 50) * 2.0;
        row(t, LanguageModLoader.format("comision_card_vote", e.getShare()),
                LanguageModLoader.getValue(ComisionElections.marginKey(lead)),
                PerceptionStars.onScale(lead, ComisionElections.MARGIN_CUTS), "comision-margin");
        String kind = CommitteeBodies.kindOf(game, club);
        row(t, LanguageModLoader.getValue(CommitteeBodies.confidenceLabelKey(kind)),
                LanguageModLoader.getValue(CommitteeBodies.confidenceKey(kind, confidence)),
                PerceptionStars.onScale(confidence, CONFIDENCE_CUTS), "comision-confidence");
        line(t, LanguageModLoader.getValue(e.getWhy()), "comision-why", "text.secondary");
        line(t, ComisionElections.pressLine(club, e), "comision-press", "text.muted");
        return t;
    }

    private static void row(VisTable t, String label, String word, PerceptionStars.Rating rating, String name) {
        VisLabel l = new WrapLabel(label);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left();
        VisLabel w = new WrapLabel(word);
        w.setName(name);
        t.add(w).left();
        t.add(PerceptionCard.starsWithWord(word, rating)).left().row();
    }

    private static void line(VisTable t, String text, String name, String color) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        l.setName(name);
        l.setColor(UiTheme.color(color));
        t.add(l).left().colspan(3).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }
}
