package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.StateFootball;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * H-14b (D82 Q-10): the squads of the 1966 World Cup ({@link WorldCup1966}). {@link #NOTICE_DAYS} before the first day
 * each finalist's selectors name {@link #SQUAD} men from the best of its nationality in every club of the game (the
 * player's and the AI's alike, D31), by position; the player's secretary gets one letter naming his men. From the
 * first day to the day their side goes out the men are away (not for matches, friendlies or tours); on return a man
 * who played gains reputation, more for the winners and the finalists, with a news line for the player's men. A
 * country with too few men in the game simply takes none from the clubs (its side is made up of generated men).
 */
public final class WorldCupCallUps {

    public static final String MSG = "WORLD_CUP";

    /** Placeholder (D30): days between the selectors' letter and the first day. */
    static final int NOTICE_DAYS = 7;
    /** 1966 rule: twenty-two men to a squad. */
    static final int SQUAD = 22;
    /** Placeholder (D30): men by line (goal, back, half, forward); the rest of the 22 are filled by ability. */
    static final int[] QUOTA = { 3, 7, 6, 6 };
    /** Placeholder (D30): the squad's best men who play (the eleven; the others sit). */
    static final int PLAYERS = 11;
    /** Placeholder (D30): reputation gain on return: winners, finalists, semi-finalists, quarter-finalists, others. */
    static final int[] GAIN = { 8, 6, 4, 3, 2 };

    private WorldCupCallUps() {
    }

    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null || game.getSeed() == null) {
            return;
        }
        WorldCup1966.Result cup = WorldCup1966.of(game.getSeed());
        if (cup != null) {
            daily(game, today, messages, cup, CallUps::countryName);
        }
    }

    /** One day's step on a given tournament (every club). */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages, WorldCup1966.Result cup,
            Function<String, String> countryName) {
        LocalDate day = today.toLocalDate();
        LocalDate opens = cup.opens();
        List<Club> clubs = ContractManager.uniqueClubs(game);
        boolean any = false;
        for (Club club : clubs) {
            for (Player p : men(club)) {
                String side = p.getWorldCupSide();
                if (side == null) {
                    continue;
                }
                any = true;
                LocalDate out = exit(cup, side);
                if (out == null || day.isAfter(out)) {
                    returned(game, club, p, cup, side, messages, countryName);
                } else if (!day.isBefore(opens)) {
                    p.setAwayUntil(out.atTime(23, 59, 59));
                }
            }
        }
        if (!any && !day.isBefore(opens.minusDays(NOTICE_DAYS)) && day.isBefore(opens)) {
            choose(game, clubs, cup, messages, countryName);
        }
    }

    /** The day {@code country}'s side goes out: its last match (the final for the finalists). */
    static LocalDate exit(WorldCup1966.Result cup, String country) {
        LocalDate last = null;
        for (WorldCup1966.Played m : cup.matches()) {
            if (country.equals(m.home()) || country.equals(m.away())) {
                LocalDate d = m.fixture().date();
                if (last == null || d.isAfter(last)) {
                    last = d;
                }
            }
        }
        return last;
    }

    private static void choose(SaveGame game, List<Club> clubs, WorldCup1966.Result cup, MessageManager messages,
            Function<String, String> countryName) {
        LocalDateTime when = cup.opens().atStartOfDay();
        List<Club> pool = CallUps.withMen(game, clubs);
        for (String country : cup.sides()) {
            List<Player> side = squad(pool, country, when);
            side.sort(Comparator.comparingDouble((Player p) -> -CallUps.score(p, country)).thenComparing(Player::getId,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            for (int i = 0; i < side.size(); i++) {
                side.get(i).setWorldCup(country, i < PLAYERS);
            }
        }
        Club mineClub = game.getCurrentClub();
        if (mineClub == null || messages == null) {
            return;
        }
        List<Player> mine = new ArrayList<>();
        for (Player p : men(mineClub)) {
            if (p.getWorldCupSide() != null) {
                mine.add(p);
            }
        }
        if (!mine.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (Player p : mine) {
                names.append("\n").append(LanguageModLoader.format("msg_wc_callup_line", full(p),
                        countryName.apply(p.getWorldCupSide())));
            }
            messages.deliverMessage(letter(LanguageModLoader.format("msg_wc_callup_title", mine.size()),
                    LanguageModLoader.format("msg_wc_callup_text", cup.opens().toString()) + names));
        }
    }

    /** The twenty-two of {@code country}: best by position quota across the clubs, then the best of the rest. */
    static List<Player> squad(List<Club> clubs, String country, LocalDateTime when) {
        List<Player> cands = new ArrayList<>();
        Set<Player> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Club club : clubs) {
            for (Player p : men(club)) {
                if (seen.add(p) && country.equals(CallUps.nationality(p)) && Availability.of(p, when).isAvailable()
                        && !StateFootball.lostTo(p, country)) {
                    cands.add(p);
                }
            }
        }
        cands.sort(Comparator.comparingDouble((Player p) -> -CallUps.score(p, country)).thenComparing(Player::getId,
                Comparator.nullsLast(Comparator.naturalOrder())));
        List<Player> out = new ArrayList<>();
        int[] taken = new int[QUOTA.length];
        for (Player p : cands) {
            int line = line(p);
            if (taken[line] < QUOTA[line]) {
                taken[line]++;
                out.add(p);
            }
        }
        for (Player p : cands) {
            if (out.size() >= SQUAD) {
                break;
            }
            if (!out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    private static int line(Player p) {
        Position pos = p.getPosition();
        return pos == null ? 2 : pos.getLine().ordinal();
    }

    private static void returned(SaveGame game, Club club, Player p, WorldCup1966.Result cup, String side,
            MessageManager messages, Function<String, String> countryName) {
        Person person = p.getPerson();
        int gain = 0;
        if (p.isWorldCupPlayed() && person != null) {
            gain = side.equals(cup.winner()) ? GAIN[0] : side.equals(cup.runnerUp()) ? GAIN[1]
                    : reached(cup, side, "semi-final") ? GAIN[2] : reached(cup, side, "quarter-final") ? GAIN[3] : GAIN[4];
            int rep = person.getReputation() != null ? person.getReputation() : 50;
            person.setReputation(Math.min(100, rep + gain));
        }
        p.setAwayUntil(null);
        p.setWorldCup(null, false);
        if (messages != null && club == game.getCurrentClub() && gain > 0) {
            String country = countryName.apply(side);
            messages.deliverMessage(letter(LanguageModLoader.format("msg_wc_return_title", full(p), country),
                    LanguageModLoader.format("msg_wc_return_text", full(p), country, gain)));
        }
    }

    private static boolean reached(WorldCup1966.Result cup, String side, String stage) {
        for (WorldCup1966.Played m : cup.stage(stage)) {
            if (side.equals(m.home()) || side.equals(m.away())) {
                return true;
            }
        }
        return false;
    }

    private static Message letter(String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static String full(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        return ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
    }

    private static List<Player> men(Club club) {
        List<Player> out = new ArrayList<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null) {
                    out.add(p);
                }
            }
        }
        return out;
    }
}
