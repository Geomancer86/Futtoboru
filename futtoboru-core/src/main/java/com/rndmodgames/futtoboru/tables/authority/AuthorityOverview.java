package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;

/**
 * PT-D01: what the Authorities screen shows, as plain data (headless, unit tested): the bodies that rule football in
 * 1888-89, the circulars they have sent (era events announced to the game), the registration rules in force and the
 * club's own dealings (registrations waiting for the FA, the League's annual meeting, the letters from the bodies).
 * Only what the engine already models; the screen formats the text.
 */
public final class AuthorityOverview {

    /**
     * The bodies of the era events, in the order the screen lists them: the legacy pyramid's body (DC-06w2, D80: its
     * {@code pyramids.json} {@code body}, the Football League), then the FA and the IFAB.
     */
    public static List<String> bodies() {
        String league = com.rndmodgames.futtoboru.engine.season.Pyramids.bodyOfWithoutLoading(
                com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid());
        return league != null ? List.of(league, "fa", "ifab") : List.of("fa", "ifab");
    }

    /** How many circulars the screen lists. */
    public static final int MAX_CIRCULARS = 8;

    private static final java.util.function.Function<String, com.rndmodgames.futtoboru.data.Country> DEFAULT_LOOKUP =
            id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId(id);

    private AuthorityOverview() {
    }

    /**
     * FIX-ARG-WORLD: the bodies the screen lists for a club of {@code country}: the bodies of that country in the
     * file ({@code era/bodies.json}, the AAFL for Argentina), or {@link #bodies} when the country is one of theirs,
     * has no body of its own, or is unknown (England's careers unchanged).
     */
    public static List<String> bodiesFor(LivingHistoryData data, String country) {
        return bodiesFor(data, country, null);
    }

    /** FU-SUCCESSOR: {@link #bodiesFor(LivingHistoryData, String)} on a day: a body of an ended state is its successor's (the DFB is Germany's from 3 Oct 1990). */
    public static List<String> bodiesFor(LivingHistoryData data, String country, java.time.LocalDate day) {
        return bodiesFor(data, country, day, DEFAULT_LOOKUP);
    }

    public static List<String> bodiesFor(LivingHistoryData data, String country, java.time.LocalDate day,
            java.util.function.Function<String, com.rndmodgames.futtoboru.data.Country> lookup) {
        if (data == null || country == null) {
            return bodies();
        }
        List<String> own = new ArrayList<>();
        for (LivingHistoryData.Body b : data.bodies()) {
            if (country.equals(countryOf(data, b, day, lookup))) {
                if (bodies().contains(b.id())) {
                    return bodies();
                }
                own.add(b.id());
            }
        }
        return own.isEmpty() ? bodies() : own;
    }

    /**
     * FIX-ARG-WORLD: the country of a body: its own, else its first parent's (the Football League sits under the FA,
     * England); null for an international body
     */
    public static String countryOf(LivingHistoryData data, LivingHistoryData.Body body) {
        return countryOf(data, body, null, null);
    }

    /** FU-SUCCESSOR: {@link #countryOf(LivingHistoryData, LivingHistoryData.Body)} on a day, following the successor of an ended state. */
    public static String countryOf(LivingHistoryData data, LivingHistoryData.Body body, java.time.LocalDate day,
            java.util.function.Function<String, com.rndmodgames.futtoboru.data.Country> lookup) {
        if (body == null) {
            return null;
        }
        if (body.country() != null) {
            return com.rndmodgames.futtoboru.system.data.StatesByDate.countryIdOn(body.country(), day, lookup);
        }
        if (data != null && body.parents() != null) {
            for (LivingHistoryData.Parent p : body.parents()) {
                LivingHistoryData.Body parent = data.body(p.id());
                if (parent != null && parent != body && parent.country() != null) {
                    return com.rndmodgames.futtoboru.system.data.StatesByDate.countryIdOn(parent.country(), day, lookup);
                }
            }
        }
        return null;
    }

    /**
     * FIX-ARG-WORLD: true when the offices of the League committee and the FA council (GB-2/GB-3) are the player's to
     * seek: his club is in their country, or he has no club or country
     */
    public static boolean officesInCountry(LivingHistoryData data, String country, String officeBody) {
        return officesInCountry(data, country, officeBody, null);
    }

    /** FU-SUCCESSOR: {@link #officesInCountry(LivingHistoryData, String, String)} on a day. */
    public static boolean officesInCountry(LivingHistoryData data, String country, String officeBody, java.time.LocalDate day) {
        if (country == null || data == null) {
            return true;
        }
        String own = countryOf(data, data.body(officeBody), day, DEFAULT_LOOKUP);
        return own == null || own.equals(country);
    }

    /** A circular: the era event, and whether its change already holds on the day. */
    public record Circular(EraProfile.Event event, boolean inForce) {
    }

    /** The League's annual meeting that decides re-election (a finished season waits for it). */
    public record Meeting(LocalDateTime when, int places, int retiring, boolean ourClubRetiring) {
    }

    /** The circulars of the three bodies announced to the game up to {@code today}, newest first (at most {@code max}). */
    public static List<Circular> circulars(EraProfile era, SaveGame game, LocalDate today, int max) {
        List<Circular> out = new ArrayList<>();
        if (era == null || today == null) {
            return out;
        }
        LocalDate start = game != null && game.getGameStartDate() != null ? game.getGameStartDate().toLocalDate() : null;
        List<EraProfile.Event> events = new ArrayList<>(era.events());
        events.sort(Comparator.comparing(EraProfile.Event::announced).reversed());
        for (EraProfile.Event e : events) {
            if (!bodies().contains(e.authority()) || e.announced().isAfter(today)
                    || (start != null && e.announced().isBefore(start))) {
                continue;
            }
            out.add(new Circular(e, !e.effective().isAfter(today)));
            if (out.size() >= max) {
                break;
            }
        }
        return out;
    }

    /** How many circulars a body has sent up to today (the same filter as {@link #circulars}). */
    public static int circularCount(EraProfile era, SaveGame game, LocalDate today, String body) {
        int n = 0;
        for (Circular c : circulars(era, game, today, Integer.MAX_VALUE)) {
            if (body.equals(c.event().authority())) {
                n++;
            }
        }
        return n;
    }

    /**
     * The registration rules in force on the day for {@code country}'s clubs, as the data lists them (FIX-1211a, D80:
     * a Boca Juniors career reads the AFA's rows, a Liverpool one the FA's and the League's; a null country, the
     * data's default country's).
     */
    public static List<RegistrationRule> rules(RecruitmentData data, LocalDate today, String country) {
        List<RegistrationRule> out = new ArrayList<>();
        if (data != null && today != null) {
            out.addAll(data.rulesInForce(today, country != null ? country
                    : com.rndmodgames.futtoboru.engine.country.CountryContext.economyDefault()));
        }
        return out;
    }

    /** The club's registrations the FA has not yet approved, by approval day. */
    public static List<Registration> pendingRegistrations(SaveGame game, Club club) {
        List<Registration> out = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return out;
        }
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && club.getId().equals(r.getClub()) && r.getApproval() != null) {
                out.add(r);
            }
        }
        out.sort(Comparator.comparing(Registration::getApproval));
        return out;
    }

    /** The annual meeting a league's finished season waits for, or null. */
    public static Meeting meeting(League league, Club club) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            ReElection r = e != null ? e.getReElection() : null;
            if (r != null && !r.isHeld() && r.getMeeting() != null) {
                boolean ours = club != null && club.getId() != null && r.getRetiringIds().contains(club.getId());
                return new Meeting(r.getMeeting(), r.getPlaces() != null ? r.getPlaces() : 0, r.getRetiringIds().size(),
                        ours);
            }
        }
        return null;
    }

    /** The letters the bodies sent (inbox category AUTHORITY, not deleted), newest first. */
    public static List<Message> letters(SaveGame game) {
        List<Message> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getCategory() == MessageCategory.AUTHORITY && !Boolean.TRUE.equals(m.getIsDeleted())) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(Message::getMessageTime, Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()))
                .reversed());
        return out;
    }

    /** How many of those letters are still unread. */
    public static int unread(List<Message> letters) {
        int n = 0;
        for (Message m : letters) {
            if (!Boolean.TRUE.equals(m.getIsRead())) {
                n++;
            }
        }
        return n;
    }
}
