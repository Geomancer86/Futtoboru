package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.SuccessionRules;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-11 (D83 Q-10, docs/design/SUCCESSION_V2.md 4.5): the old man on the committee backs (or, disgraced, weighs on)
 * his successor for his first seasons, as a start bonus on the committee's trust, a weekly mover in the committee's
 * judgement and a why line on the Personal details card; and the doctor's letter a season before the seeded death of
 * the player's man (the chance and the death date stay exactly as they were: the letter only reads the same seeded
 * draw ahead of time). Player only; every number is a placeholder in {@code succession.json}, no country or era literal.
 */
public final class SuccessionCare {

    public static final String MSG_DOCTOR = "SUCCESSION_DOCTOR";
    public static final String MOVER_BACKS = "predecessor_backs";
    public static final String MOVER_STAIN = "predecessor_stain";

    private SuccessionCare() {
    }

    private static String countryOf(SaveGame game, Person p) {
        Club club = p != null && p.getCurrentClubId() != null ? game.getClubById(p.getCurrentClubId()) : null;
        return club != null ? CountryContext.of(club) : null;
    }

    // ------------------------------------------------------------------------------------------------ backing

    /**
     * The old man stayed on the committee: by his name he backs his successor (a good name), weighs on him (a
     * disgraced one) or does neither. A stranger he did not choose gets nothing.
     */
    static void backing(SaveGame game, Person old, Person man, Club club, String kind, int year) {
        if (old == null || man == null || "stranger".equals(kind)) {
            return;
        }
        String country = club != null ? CountryContext.of(club) : null;
        int sign = old.getReputation() >= SuccessionRules.backing("good-fame", country, year) ? 1
                : old.getReputation() < SuccessionRules.backing("bad-fame", country, year) ? -1 : 0;
        int weekly = sign * (int) SuccessionRules.backing("weekly", country, year);
        if (sign == 0 || weekly == 0) {
            return;
        }
        man.setLegacyTrust(man.getLegacyTrust() + sign * (int) SuccessionRules.backing("start", country, year));
        man.setBacking(Succession.fullName(old), weekly,
                game.getGameDate().plusYears((long) SuccessionRules.backing("seasons", country, year)));
    }

    /**
     * The committee's weekly judgement of the man: what his old man's backing adds (or takes), with its mover so the
     * committee screen and the paper say why. 0 when it has run out.
     */
    public static int backingWeekly(Person man, LocalDateTime today, List<CommitteeMover> movers) {
        if (man == null || man.getBackingWeekly() == 0 || man.getBackingUntil() == null
                || !today.isBefore(man.getBackingUntil())) {
            return 0;
        }
        int w = man.getBackingWeekly();
        if (movers != null) {
            CommitteeMover m = new CommitteeMover(today, w > 0 ? MOVER_BACKS : MOVER_STAIN, w > 0, Math.abs(w), null);
            m.setSubject(man.getBackerName());
            movers.add(m);
        }
        return w;
    }

    /** The why line of the backing on the Personal details card, null when there is none (or it has run out). */
    public static String backingWhy(Person man, LocalDateTime today) {
        if (man == null || man.getBackingWeekly() == 0 || man.getBackingUntil() == null || today == null
                || !today.isBefore(man.getBackingUntil())) {
            return null;
        }
        return LanguageModLoader.format(man.getBackingWeekly() > 0 ? "succession_backing_why" : "succession_stain_why",
                man.getBackerName(), man.getBackingUntil().getYear());
    }

    // ------------------------------------------------------------------------------------------------ the doctor

    /**
     * On the 1st of a month, for the player's man: when the seeded draw of the month {@code lead-months} ahead is his
     * death (the first one), at an age the risk counts as high, the doctor writes now: URGENT, with the age and the
     * year's risk, and the way to hand over early. It reads the very draw {@link Succession} will make then (a named
     * fork, which depends on nothing drawn before), so it never moves the date and never comes after it.
     */
    static void doctor(SaveGame game, Person owner, LocalDateTime today, RandomSource root, MessageManager messages) {
        String country = countryOf(game, owner);
        int year = CommitteeManager.seasonOf(game, today);
        int lead = (int) SuccessionRules.doctor("lead-months", country, year);
        int minAge = (int) SuccessionRules.doctor("min-age", country, year);
        if (lead <= 0 || minAge <= 0) {
            return;
        }
        LocalDateTime then = today.plusMonths(lead);
        int ageThen = Succession.age(owner, then);
        if (ageThen < minAge || Succession.age(owner, then.minusMonths(1)) >= Succession.FORCED_AT
                || !Succession.deathDraw(root, owner, then)) {
            return;
        }
        for (int m = 1; m < lead; m++) { // an earlier death is the one a letter would be for
            if (Succession.deathDraw(root, owner, today.plusMonths(m))) {
                return;
            }
        }
        int perMille = (int) Math.round(12 * Succession.deathChance(ageThen) * 1000);
        Succession.letter(game, messages, "succession_doctor_title", LanguageModLoader.format("succession_doctor_text",
                Succession.age(owner, today), perMille), MessagePriority.URGENT, MSG_DOCTOR);
    }

    /** True while the doctor's letter can still be answered by handing over: nothing pending, a man with a club. */
    public static boolean canHandOver(SaveGame game) {
        Person owner = game == null ? null : game.getOwner();
        return owner != null && !owner.isRetired() && owner.getCurrentClubId() != null && game.getSuccession() == null;
    }

    /** The player answers the doctor's letter: hand over early (opens SUCC-07's hand-over). */
    public static boolean handOver(SaveGame game) {
        return canHandOver(game) && Succession.handOver(game) != null;
    }
}
