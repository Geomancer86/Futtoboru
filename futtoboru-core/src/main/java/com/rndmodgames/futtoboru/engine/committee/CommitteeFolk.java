package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * UXP-19: the committee, board and chairman as people a player can open. A {@link CommitteeMember} is not a game
 * person (no post on the job market, nothing saved of him but the member), so his page-person is built on demand from
 * the member: his name and birth year as the club's committee holds them (sourced chairmen keep their sourced name,
 * {@code PackPosts.chairmen}), his club, and a {@link Person#getSeat() seat} that tells the person page to show his
 * seat. "Since when" and "his view of you" are drawn from his own fields, no random draw, and are {@code placeholder}
 * numbers (D30) for the generated men. Nothing new is persisted, so old saves open every member unchanged.
 */
public final class CommitteeFolk {

    /** he joined the body no younger than this */
    private static final int MIN_AGE_ON_JOINING = 25;
    private static final int MAX_YEARS_SEATED = 12;

    private CommitteeFolk() {
    }

    /** the page-person of {@code m}, who sits on {@code club}'s committee */
    public static Person personOf(Club club, CommitteeMember m) {
        Person p = new Person();
        p.setName(m.getName());
        p.setLastname(m.getLastname());
        if (m.getBirthYear() != null) {
            p.setBirthDate(LocalDateTime.of(m.getBirthYear(), 7, 1, 0, 0)); // SEASON-WINDOW-OK: a birth date, not a season
        }
        p.setCurrentClubId(club == null ? null : club.getId());
        p.setSeat(m);
        return p;
    }

    /** the year he joined the body: a fixed draw-free spread of 1..12 years before {@code thisYear} (placeholder) */
    public static int sinceYear(CommitteeMember m, int thisYear) {
        int key = (m.getFullName() + "|" + m.getRole()).hashCode();
        int since = thisYear - (1 + Math.floorMod(key, MAX_YEARS_SEATED));
        if (m.getBirthYear() != null) {
            since = Math.max(since, m.getBirthYear() + MIN_AGE_ON_JOINING);
        }
        return Math.min(since, thisYear);
    }

    /** the year of the game's today (the committee's season year when no game is bound), 0 when neither is known */
    public static int yearOf(SaveGame save, Club club) {
        if (save != null && save.getGameDate() != null) {
            return save.getGameDate().getYear();
        }
        ClubCommittee c = club == null ? null : club.getCommittee();
        return c != null && c.getSeasonYear() != null ? c.getSeasonYear() : 0;
    }

    private static int confidenceOf(Club club) {
        ClubCommittee c = club == null ? null : club.getCommittee();
        return c == null ? 50 : c.getConfidence();
    }

    /** 0..100: how he rates the secretary: the body's confidence, bent by his generosity and his patience (placeholder) */
    public static int view(Club club, CommitteeMember m) {
        int confidence = confidenceOf(club);
        double bent = confidence + (m.getGenerosity() - 0.5) * 12.0;
        if (confidence < 50) {
            bent -= (0.5 - m.getPatience()) * 16.0; // an impatient man turns harder in a poor run
        }
        return (int) Math.max(0, Math.min(100, Math.round(bent)));
    }

    /** the bundle key of the one sentence that says why he feels so */
    public static String whyKey(Club club, CommitteeMember m) {
        int confidence = confidenceOf(club);
        if (confidence < 50 && m.getPatience() < 0.4) {
            return "uxp19_why_short";
        }
        if (confidence < 50 && m.getPatience() >= 0.65) {
            return "uxp19_why_patient";
        }
        if (m.getGenerosity() >= 0.65) {
            return "uxp19_why_open";
        }
        if (m.getGenerosity() < 0.35) {
            return "uxp19_why_tight";
        }
        return "uxp19_why_plain";
    }
}
