package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-08 (D89, AUTHORITY_POLITICS rung R1, D80, D31): the player stands at his club's election, first for a board seat,
 * later for the presidency. The electorate is the club's socios as blocs ({@link #BLOCS}); the vote is ASM-05's
 * {@link BlocVote} with the lobby actions of ASM-06 (trust and favours kept under the club's body id) and the promises
 * of ASM-07 settled on the club's ledger. AI slates are generated people (the club country's name pool, seeded) and
 * every club with an election holds it on its day, the player or not (D31).
 * <p>
 * Where a club elects at all is the club's own data: only a club whose body is a members' club
 * ({@link ComisionElections#votes}) holds one, on the day {@link ComisionElections#dateOf} gives; a limited company's
 * directors are not elected here (Q-POL-11 B). No country, competition or year is named (D80). All numbers are
 * placeholders (D30); every draw is a fork of the caller's {@link RandomSource}.
 */
public final class ClubBoardElection {

    public static final String MSG = "CLUB_BOARD_ELECTION";
    public static final String NONE = "none";
    public static final String BOARD = "board";
    public static final String PRESIDENT = "president";

    /** the socios blocs of a club and what each needs most (placeholder, D30): the old members, the families, the young */
    static final Map<String, Map<String, Double>> BLOCS = new LinkedHashMap<>();
    static {
        BLOCS.put("socios_veterans", Map.of("safety", 0.3, "prices", 0.8, "split", 0.5, "places", 0.2));
        BLOCS.put("socios_families", Map.of("safety", 0.8, "prices", 0.7, "wages", 0.2, "access", 0.4));
        BLOCS.put("socios_young", Map.of("places", 0.8, "tv", 0.6, "access", 0.7, "wages", 0.3));
    }
    /** the weight of a socios bloc (placeholder) */
    static final double BLOC_WEIGHT = 10;
    /** what the player's platform offers on its focus, and elsewhere */
    static final double FOCUS_OFFER = 0.9;
    static final double OTHER_OFFER = 0.1;
    /** the sitting list offers this on every need */
    static final double SITTING_OFFER = 0.25;

    private ClubBoardElection() {
    }

    // ------------------------------------------------------------------------------------------ who and where

    public static boolean elects(SaveGame game, Club club) {
        return ComisionElections.votes(game, club);
    }

    public static String bodyId(Club club) {
        return "club:" + (club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId()));
    }

    /** the office the player holds at the club: {@link #NONE}, {@link #BOARD} or {@link #PRESIDENT} */
    public static String held(SaveGame game, Club club) {
        String s = game.getBlocs().get("clubboard/office/" + bodyId(club));
        return s == null ? NONE : s;
    }

    /** the office the next stand is for, or null when he is president already or the club holds no election */
    public static String next(SaveGame game, Club club) {
        if (!elects(game, club)) {
            return null;
        }
        return switch (held(game, club)) {
            case NONE -> BOARD;
            case BOARD -> PRESIDENT;
            default -> null;
        };
    }

    /** the player puts his name down for the next election of his club, with a platform on {@code focus} (a need) */
    public static boolean stand(SaveGame game, String focus) {
        Club club = game == null ? null : game.getCurrentClub();
        if (club == null || next(game, club) == null || !Needs.DIMS.contains(focus)) {
            return false;
        }
        game.getBlocs().put("clubboard/stand/" + bodyId(club), next(game, club) + "|" + focus);
        return true;
    }

    /**
     * ASMR-02: the player leaves the club office he holds (board seat or presidency), e.g. to stand for an authority's
     * chair its statute forbids holding with it. His stand for the club, if any, lapses too. False when he held none.
     */
    public static boolean resign(SaveGame game) {
        Club club = game == null ? null : game.getCurrentClub();
        if (club == null || NONE.equals(held(game, club))) {
            return false;
        }
        game.getBlocs().remove("clubboard/office/" + bodyId(club));
        game.getBlocs().remove("clubboard/stand/" + bodyId(club));
        return true;
    }

    public static void withdraw(SaveGame game) {
        if (game != null && game.getCurrentClub() != null) {
            game.getBlocs().remove("clubboard/stand/" + bodyId(game.getCurrentClub()));
        }
    }

    /** ASM-08c: the mean trust (0..1) of the socios blocs in the player's chair at this club, for the confidence vote */
    public static double seatTrust(SaveGame game, Club club) {
        double sum = 0;
        for (String bloc : BLOCS.keySet()) {
            sum += BlocVote.trust(game, bodyId(club), bloc);
        }
        return sum / BLOCS.size();
    }

    /** PAR-RESCUE: moves the trust of every socios bloc of the club by {@code delta} (kept within 0..1) */
    public static void shiftTrust(SaveGame game, Club club, double delta) {
        if (game == null || club == null) {
            return;
        }
        for (String bloc : BLOCS.keySet()) {
            BlocVote.setTrust(game, bodyId(club), bloc, BlocVote.trust(game, bodyId(club), bloc) + delta);
        }
    }

    /** the office and platform the player stands on, or null */
    public static String[] standing(SaveGame game, Club club) {
        String s = game.getBlocs().get("clubboard/stand/" + bodyId(club));
        return s == null ? null : s.split("\\|");
    }

    /** the name of the list that governs a club (or beat the player), or null before its first vote */
    public static String slateOf(SaveGame game, Club club) {
        return game.getBlocs().get("clubboard/slate/" + bodyId(club));
    }

    // ------------------------------------------------------------------------------------------ the vote

    /** the socios blocs as voter groups, with the trust and favours the player's campaign has built */
    public static List<BlocVote.Group> groups(SaveGame game, Club club) {
        String body = bodyId(club);
        List<BlocVote.Group> out = new ArrayList<>();
        for (Map.Entry<String, Map<String, Double>> e : BLOCS.entrySet()) {
            out.add(new BlocVote.Group(e.getKey(), "bloc", BLOC_WEIGHT, true, e.getValue(),
                    BlocVote.trust(game, body, e.getKey()), BlocVote.favours(game, body, e.getKey()), 0));
        }
        return out;
    }

    private static BlocVote.Option slate(Club club, LocalDate day, RandomSource rng, String id, boolean sitting) {
        RandomSource r = rng.fork("clubboard:slate:" + bodyId(club) + ":" + day + ":" + id);
        String[] n = NameGenerator.generateName(club.getCountry(), day.getYear() - 50, r);
        String name = n[0] + " " + n[1];
        Map<String, Double> offer;
        if (sitting) {
            offer = new LinkedHashMap<>();
            for (String d : Needs.DIMS) {
                offer.put(d, SITTING_OFFER);
            }
        } else {
            offer = BlocVote.offerOf(Needs.stance(rng, name, day));
        }
        return new BlocVote.Option(id, LanguageModLoader.format("asm_club_slate", name), offer,
                BlocVote.Backer.NEWCOMER);
    }

    /** the options on the day: the player's platform when he stands, the sitting list and one rival slate */
    public static List<BlocVote.Option> options(Club club, LocalDate day, RandomSource rng, String playerFocus) {
        List<BlocVote.Option> out = new ArrayList<>();
        if (playerFocus != null) {
            Map<String, Double> offer = new LinkedHashMap<>();
            for (String d : Needs.DIMS) {
                offer.put(d, d.equals(playerFocus) ? FOCUS_OFFER : OTHER_OFFER);
            }
            out.add(new BlocVote.Option("player", LanguageModLoader.getValue("asm_club_your_list"), offer,
                    BlocVote.Backer.CHAIR));
        }
        out.add(slate(club, day, rng, "sitting", true));
        out.add(slate(club, day, rng, "rival", false));
        return out;
    }

    /** the forecast per bloc for the player's stand (no draw) */
    public static List<BlocVote.Stance> forecast(SaveGame game, Club club, LocalDate day, RandomSource rng) {
        String[] st = standing(game, club);
        return BlocVote.stances(groups(game, club), options(club, day, rng, st == null ? null : st[1]));
    }

    /**
     * The club's day: promises of the player's club settle, and on the club's election day the vote is held (the
     * player's stand counts only at his own club). Returns true when a vote was held.
     */
    public static boolean day(SaveGame game, Club club, LocalDateTime today, RandomSource root) {
        if (game == null || club == null || today == null || root == null || !elects(game, club)) {
            return false;
        }
        LocalDate d = today.toLocalDate();
        if (club == game.getCurrentClub()) {
            Promises.settle(game, bodyId(club), d, root);
        }
        if (!d.equals(ComisionElections.dateOf(club, d.getYear()))) {
            return false;
        }
        hold(game, club, today, root);
        return true;
    }

    /** the vote itself; the player's list stands when he put his name down at his own club */
    public static BlocVote.Result hold(SaveGame game, Club club, LocalDateTime today, RandomSource root) {
        LocalDate d = today.toLocalDate();
        boolean ours = club == game.getCurrentClub();
        String[] st = ours ? standing(game, club) : null;
        List<BlocVote.Option> options = options(club, d, root, st == null ? null : st[1]);
        BlocVote.Result r = BlocVote.vote(groups(game, club), options, root.fork("pol:" + bodyId(club) + ":vote:" + d));
        BlocVote.Option winner = options.get(r.winner());
        game.getBlocs().put("clubboard/last/" + bodyId(club), BlocVote.encode(d, r, options));
        boolean won = "player".equals(winner.id());
        if (won) {
            game.getBlocs().put("clubboard/office/" + bodyId(club), st[0]);
        } else {
            game.getBlocs().put("clubboard/slate/" + bodyId(club), winner.label());
        }
        if (st != null) {
            game.getBlocs().remove("clubboard/stand/" + bodyId(club));
            letter(game, club, today, st[0], won, r, options);
        }
        return r;
    }

    private static void letter(SaveGame game, Club club, LocalDateTime today, String office, boolean won,
            BlocVote.Result r, List<BlocVote.Option> options) {
        BlocVote.Saved saved = BlocVote.decode(BlocVote.encode(today.toLocalDate(), r, options));
        String post = LanguageModLoader.getValue(BOARD.equals(office) ? "asm_club_office_board" : "asm_club_office_president");
        StringBuilder text = new StringBuilder(won ? LanguageModLoader.format("asm_club_won", club.getName(), post, saved.winner())
                : LanguageModLoader.format("asm_club_lost", club.getName(), post, saved.winner()));
        for (BlocVote.SavedGroup g : saved.groups()) {
            text.append("\n\n").append(BlocVote.whyText(g, saved.winner(), saved.day()));
        }
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(won ? LanguageModLoader.format("asm_club_title_won", post, club.getName())
                : LanguageModLoader.format("asm_club_title_lost", post, club.getName()));
        m.setPlainTextMessage(text.toString());
        m.setMessageTime(today);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.COMMITTEE);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }
}
