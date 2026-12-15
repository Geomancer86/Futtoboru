package com.rndmodgames.futtoboru.engine.training;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-7a (the optional line of TR-6b): a short news item on how a rival trains, in the club's training name ("Bolton's
 * men are worked hard this winter"), from its TR-6a profile. Rate-limited (D30 placeholders): on a Monday, at most
 * one line every {@link #GAP_DAYS} days, never about the same club again within {@link #SAME_CLUB_DAYS}; the club is
 * drawn from the player's own League when it has rivals with a profile, else from any. Only the player's club hears.
 */
public final class RivalTrainingNews {

    public static final String MSG_TYPE = "TRAINING_RIVAL";
    /** placeholder (D30): days between two lines */
    public static final int GAP_DAYS = 21;
    /** placeholder (D30): days before the same club is named again */
    public static final int SAME_CLUB_DAYS = 120;

    private RivalTrainingNews() {
    }

    /** @return the club named today, or null (not a Monday, too soon, nobody to name) */
    static Club deliver(SaveGame game, RandomSource root, LocalDateTime today, MessageManager messages) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || messages == null || root == null || today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return null;
        }
        ClubTraining mem = Training.of(mine);
        LocalDate day = today.toLocalDate();
        if (mem.getRivalNewsOn() != null && ChronoUnit.DAYS.between(mem.getRivalNewsOn(), day) < GAP_DAYS) {
            return null;
        }
        List<Club> near = new ArrayList<>();
        List<Club> any = new ArrayList<>();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club == mine || club.isPlaceholderEntrant() || club.getTraining() == null || club.getTraining().getProfile() == null) {
                continue;
            }
            LocalDate seen = mem.getRivalNewsOf(club.getId());
            if (seen != null && ChronoUnit.DAYS.between(seen, day) < SAME_CLUB_DAYS) {
                continue;
            }
            any.add(club);
            if (mine.getCurrentLeague() != null && mine.getCurrentLeague() == club.getCurrentLeague()) {
                near.add(club);
            }
        }
        List<Club> pool = near.isEmpty() ? any : near;
        if (pool.isEmpty()) {
            return null;
        }
        pool.sort(Comparator.comparing(c -> c.getId() != null ? c.getId() : 0L));
        Club named = pool.get(root.fork("rival-training-news:" + day).nextInt(pool.size()));
        mem.setRivalNews(named.getId(), day);
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_TYPE);
        m.setPriority(MessagePriority.LOW);
        m.setTitle(LanguageModLoader.format("msg_training_rival_title", GameFormat.mediumDate(day)));
        m.setPlainTextMessage(line(named, day));
        m.setIsRead(false);
        m.setIsDeleted(false);
        messages.deliverMessage(m);
        return named;
    }

    /** @return the line about the club from its profile ("this winter" from November to February in the north) */
    public static String line(Club club, LocalDate day) {
        String profile = club.getTraining() != null ? club.getTraining().getProfile() : null;
        // ARG-PLAY-2b: the winter of the club's hemisphere (Climate: May to August in Argentina)
        String season = com.rndmodgames.futtoboru.engine.temporal.Climate.isColdMonths(day,
                com.rndmodgames.futtoboru.engine.temporal.Climate.countryOf(club)) ? "_winter" : "";
        String key = "msg_training_rival_" + (profile != null ? profile : TrainingProfiles.CAREFUL) + season;
        String name = club.getShortName() != null && !club.getShortName().isBlank() ? club.getShortName()
                : club.getName();
        return LanguageModLoader.format(key, name);
    }
}
