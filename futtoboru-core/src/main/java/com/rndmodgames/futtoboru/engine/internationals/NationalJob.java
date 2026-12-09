package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-14a NO-CLUB-CAREER (D88): the player's national post. He may hold it beside his club (both menus show) or with
 * no club at all: then the national desk replaces the club menus and the days run as before, every club played by the
 * AI. Taking the post may leave his club: his posts there fall vacant (the club fills them as any AI club does) and he
 * is not counted out of work. The job offers and applications that lead here are NAT-14b; {@link #appoint} is the one
 * door they (and the tests) use. Nothing here names a country or a year (D80).
 */
public final class NationalJob {

    public static final String MSG_APPOINTED = "NATIONAL_POST";
    /** the letter naming the player's side's squad for a match (CallUps) */
    public static final String MSG_SQUAD = "NATIONAL_SQUAD";

    private NationalJob() {
    }

    /** @return the player's national post, or null */
    public static NationalPost post(SaveGame game) {
        return game == null ? null : game.getNationalPost();
    }

    /** @return true when the player holds a national post */
    public static boolean holds(SaveGame game) {
        NationalPost p = post(game);
        return p != null && p.country() != null;
    }

    /** @return true when the player holds the post of {@code country} */
    public static boolean holds(SaveGame game, String country) {
        NationalPost p = post(game);
        return p != null && country != null && country.equals(p.country());
    }

    /** @return the country data id of the player's side, or null */
    public static String country(SaveGame game) {
        NationalPost p = post(game);
        return p == null ? null : p.country();
    }

    /** @return true when the player holds a national post and no club: the national desk is his whole job */
    public static boolean deskOnly(SaveGame game) {
        return holds(game) && game.getCurrentClub() == null
                && (game.getOwner() == null || game.getOwner().getCurrentClubId() == null);
    }

    /**
     * Appoints the player to {@code country}'s post on {@code day}. With {@code leaveClub} he leaves his club first
     * ({@link #leaveClub}); otherwise he keeps it and holds both. The side's manager state (NAT-13) is his from today;
     * the man in post before him goes, and the paper reports it. A letter tells him (when {@code messages} is given).
     */
    public static NationalPost appoint(SaveGame game, String country, LocalDate day, boolean leaveClub,
            MessageManager messages) {
        if (game == null || country == null || day == null) {
            return null;
        }
        if (leaveClub) {
            leaveClub(game);
        }
        NationalPost post = new NationalPost(country, day);
        game.setNationalPost(post);
        NationalManagers.ensure(game, null, country, day); // his own post: no row is read
        Log.info(Log.ENGINE_JOBS, "NationalJob", "The player takes the national post of " + country + " on " + day
                + (leaveClub ? " and leaves his club" : ""));
        if (messages != null) {
            messages.deliverMessage(letter(country, leaveClub));
        }
        NationalAims.now(game, day, messages); // NAT-20: the body's aim for the next edition
        return post;
    }

    /** The player gives up his national post (the side gets a man of its own on its next day). */
    public static void relinquish(SaveGame game) {
        if (game == null || game.getNationalPost() == null) {
            return;
        }
        String country = game.getNationalPost().country();
        game.setNationalPost(null);
        NationalManagers.Post p = NationalManagers.post(game, country);
        if (p != null && p.player()) {
            game.getNationalManagers().remove(p);
        }
    }

    /**
     * He leaves his club of his own will: every post he holds there falls vacant (the club fills it as any AI club
     * does), the committee's book drops him without a dismissal, and he is no longer the club's. No-op without a club.
     */
    public static void leaveClub(SaveGame game) {
        Person me = game.getOwner();
        if (me == null || me.getCurrentClubId() == null) {
            return;
        }
        Club club = game.getClubById(me.getCurrentClubId());
        if (club != null && me.getId() != null) {
            for (Long post : new ArrayList<>(club.getStaff().keySet())) {
                if (me.getId().equals(club.getStaffId(post))) {
                    club.setStaffId(post, null);
                }
            }
            ClubCommittee c = club.getCommittee();
            if (c != null && me.getId().equals(c.getSecretaryId())) {
                c.setSecretaryId(null);
                c.setSecretarySince(null);
            }
        }
        me.setPreviousClubId(me.getCurrentClubId());
        me.setCurrentClubId(null);
        me.setJoblessSince(null);
        game.setCommitteeInCharge(false);
    }

    static Message letter(String country, boolean leftClub) {
        String name = CallUps.countryName(country);
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG_APPOINTED);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("nat_post_letter_title", name));
        m.setPlainTextMessage(leftClub ? LanguageModLoader.format("nat_post_letter_text_noclub", name)
                : LanguageModLoader.format("nat_post_letter_text_club", name));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
