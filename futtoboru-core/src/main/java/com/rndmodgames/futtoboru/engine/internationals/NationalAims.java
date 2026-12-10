package com.rndmodgames.futtoboru.engine.internationals;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-20 NAT-FAME (D88, Q-NAT-7 A): the body sets each national manager (the player's and every AI side's) an aim for
 * the coming edition of a finals tournament: qualify, reach a knock-out round, or win. The level comes from the side's
 * tier and the edition's format (a field with no qualifying asks at least a round). When the edition ends the result
 * moves the body's confidence (NAT-13) and the manager's reputation (the national fame): a met aim raises both, a
 * missed one lowers confidence, and a manager left under {@link NationalManagers#DISMISS_BELOW} is dismissed: the
 * player gets a letter and the post opens on the job board (NAT-14b); a generated AI manager is replaced the same way.
 * All numbers are placeholders (D30). No tournament, country or year is named here (D80).
 */
public final class NationalAims {

    public static final String MSG_AIM = "NATIONAL_AIM";
    public static final String MSG_VERDICT = "NATIONAL_VERDICT";
    public static final String MSG_DISMISSED = "NATIONAL_DISMISSED";

    public static final int QUALIFY = 1;
    public static final int ROUND = 2;
    public static final int WIN = 3;

    /** Placeholder (D30): an aim is set this many days before an edition opens. */
    static final int LEAD_DAYS = 400;
    /** Placeholder (D30): confidence gained by meeting the aim, lost per level missed. */
    static final int MET_BONUS = 15;
    static final int MISS_PENALTY = 20;

    private NationalAims() {
    }

    /** @return the level asked of a side of {@code tier} (1 strongest .. 4): top tier wins, second a round, else qualify */
    public static int levelFor(int tier, boolean qualifying) {
        int level = tier <= 1 ? WIN : tier == 2 ? ROUND : QUALIFY;
        return !qualifying && level < ROUND ? ROUND : level; // a field with no qualifying is no aim by itself
    }

    /** @return the words key of a level */
    public static String levelKey(int level) {
        return "nat_aim_level_" + Math.max(QUALIFY, Math.min(WIN, level));
    }

    /** @return the 1..5 stars of how hard the aim is (D46) */
    public static int stars(int level) {
        return level <= QUALIFY ? 2 : level == ROUND ? 3 : 5;
    }

    /** What the side achieved in {@code r}: 0 not in the finals, 1 qualified, 2 played a knock-out match, 3 won it. */
    public static int achieved(Tournament.Result r, String country) {
        if (r == null || country == null) {
            return 0;
        }
        if (country.equals(r.winner())) {
            return WIN;
        }
        for (Tournament.Played m : r.matches()) {
            if (!"group".equals(m.fixture().stage()) && (country.equals(m.home()) || country.equals(m.away()))) {
                return ROUND;
            }
        }
        return r.finalist(country) ? QUALIFY : 0;
    }

    /**
     * The verdict on one manager's aim: confidence and reputation move, a letter reaches the player, and a manager the
     * body no longer trusts is dismissed (the post opens). The aim is cleared. No-op when he has none.
     *
     * @return true when he was dismissed
     */
    static boolean verdict(SaveGame game, NationalManagers.Post p, int achieved, LocalDate day, MessageManager messages) {
        if (p == null || p.aimLevel() <= 0) {
            return false;
        }
        int gap = p.aimLevel() - achieved;
        String competition = p.aimCompetition();
        p.aim(null, 0);
        Person who = p.person();
        int rep = who.getReputation() == null ? 50 : who.getReputation();
        if (gap <= 0) {
            p.moveConfidence(MET_BONUS);
            who.setReputation(Math.max(0, Math.min(100, rep + (gap < 0 ? 3 : 2))));
        } else {
            p.moveConfidence(-MISS_PENALTY * gap);
            who.setReputation(Math.max(0, Math.min(100, rep - gap)));
        }
        boolean out = gap > 0 && p.confidence() < NationalManagers.DISMISS_BELOW && (p.generated() || p.player());
        String name = CallUps.countryName(p.country());
        if (out) {
            if (p.player()) {
                game.getNationalManagerNews().add(new NationalManagers.News(day, "dismissed", p.country(), p.fullName()));
                NationalJob.relinquish(game);
                NationalOffers.open(game, p.country(), day, "dismissed");
                if (messages != null) {
                    messages.deliverMessage(letter(MSG_DISMISSED, "nat_aim_dismissed_title", "nat_aim_dismissed_text", name));
                }
            } else {
                NationalManagers.dismiss(game, p, day);
            }
            Log.info(Log.ENGINE_JOBS, "NationalAims", name + "'s manager is dismissed after missing his aim in " + competition);
        } else if (p.player() && messages != null) {
            messages.deliverMessage(gap <= 0
                    ? letter(MSG_VERDICT, "nat_aim_met_title", "nat_aim_met_text", name)
                    : letter(MSG_VERDICT, "nat_aim_missed_title", "nat_aim_missed_text", name));
        }
        return out;
    }

    /** The day's step on the loaded data (Mondays: it reads every edition): judges ended editions, gives aims for coming ones. */
    public static void daily(SaveGame game, LocalDate day, MessageManager messages) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        if (game == null || day == null || db == null || db.getGameData() == null
                || day.getDayOfWeek() != DayOfWeek.MONDAY || game.getNationalManagers().isEmpty()) {
            return;
        }
        run(game, db.getGameData(), CallUps.national(), day, messages);
    }

    /** Judges and assigns today on the loaded data, whatever the weekday (taking a post). */
    public static void now(SaveGame game, LocalDate day, MessageManager messages) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        if (game != null && day != null && db != null && db.getGameData() != null) {
            run(game, db.getGameData(), CallUps.national(), day, messages);
        }
    }

    /** Judges and assigns on {@code day}. */
    public static void run(SaveGame game, GameData data, NationalData national, LocalDate day, MessageManager messages) {
        if (game.getNationalManagers().isEmpty()) {
            return;
        }
        List<Tournament.Result> all = Tournament.all(game);
        for (NationalManagers.Post p : List.copyOf(game.getNationalManagers())) {
            if (p.aimLevel() > 0) {
                Tournament.Result r = find(all, p.aimCompetition());
                if (r != null && !r.roundRobin() && !r.sides().isEmpty()
                        && (r.complete() && day.isAfter(r.closes()) || !r.finalist(p.country()))) {
                    verdict(game, p, achieved(r, p.country()), day, messages);
                }
            }
        }
        long seed = game.getSeed() == null ? 0L : game.getSeed();
        for (NationalManagers.Post p : List.copyOf(game.getNationalManagers())) {
            if (p.aimLevel() > 0) {
                continue;
            }
            String best = null;
            LocalDate bestClose = null;
            for (String id : Tournament.competitions(data)) {
                Tournament.Result empty = Tournament.fromState(data, id, null, seed);
                if (empty == null || empty.roundRobin() || empty.qualifying() || day.isAfter(empty.closes())
                        || empty.opens().isAfter(day.plusDays(LEAD_DAYS)) || !takesPart(data, all, id, p.country())) {
                    continue;
                }
                if (bestClose == null || empty.closes().isBefore(bestClose)) {
                    best = id;
                    bestClose = empty.closes();
                }
            }
            if (best != null) {
                boolean qualifying = TournamentGen.qualifyingOf(data, best) != null;
                NationalData.Side side = national == null ? null : national.side(p.country());
                p.aim(best, levelFor(side == null ? 3 : side.tier(), qualifying));
                if (p.player() && messages != null) {
                    messages.deliverMessage(aimLetter(p, find(all, best), day));
                }
            }
        }
    }

    private static boolean takesPart(GameData data, List<Tournament.Result> all, String id, String country) {
        Tournament.Result finals = find(all, id);
        if (finals != null && !finals.sides().isEmpty()) {
            return finals.sides().contains(country);
        }
        String q = TournamentGen.qualifyingOf(data, id);
        Tournament.Result qr = q == null ? null : find(all, q);
        return qr != null && qr.sides().contains(country);
    }

    private static Tournament.Result find(List<Tournament.Result> all, String id) {
        for (Tournament.Result r : all) {
            if (r.competition().equals(id)) {
                return r;
            }
        }
        return null;
    }

    /** @return the name of the edition a manager's aim is for, on {@code day} */
    public static String editionName(SaveGame game, NationalManagers.Post p, LocalDate day) {
        Tournament.Result r = p == null || p.aimCompetition() == null ? null : find(Tournament.all(game), p.aimCompetition());
        return r != null ? r.name(day) : p == null ? "" : p.aimCompetition();
    }

    private static Message aimLetter(NationalManagers.Post p, Tournament.Result r, LocalDate day) {
        String edition = r == null ? p.aimCompetition() : r.name(day);
        String name = CallUps.countryName(p.country());
        Message m = letter(MSG_AIM, "nat_aim_title", "nat_aim_text", name);
        m.setTitle(LanguageModLoader.format("nat_aim_title", name, edition));
        LetterTokens.set(m, LanguageModLoader.format("nat_aim_text", CallUps.linked(p.country()), edition,
                LanguageModLoader.getValue(levelKey(p.aimLevel()))));
        return m;
    }

    static Message letter(String type, String titleKey, String textKey, String country) {
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format(titleKey, country));
        m.setPlainTextMessage(LanguageModLoader.format(textKey, country));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
