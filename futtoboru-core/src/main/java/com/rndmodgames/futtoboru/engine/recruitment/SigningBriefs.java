package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BRIEF-01 (docs/design/QOL_SIGNINGS_1210.md section 3, producer decisions 1 to 4): the signing brief. The secretary
 * files "sign me an X for up to Y" with whoever holds the club's transfer-fees power today
 * ({@link ClubPowers#FEE}: the committee, the chairman or board, or the top post, as the era's ladder gives it), and a
 * letter says it was filed. This class holds the model's rules: what a brief may ask, the caps kept inside the
 * club's {@link TransferBudget} and wage budget, the deadline, the holder and the words. Working a brief (search,
 * shortlist, signing) is BRIEF-02. Every club files the same way (D31); the form and letter are the player's.
 * Nothing here names an era or a country: the holder and the window come from the club's own rules and calendar.
 */
public final class SigningBriefs {

    /** the attributes a brief may set a floor on (the {@code attr_<name>} bundle words) */
    public static final List<String> ATTRIBUTES = Collections.unmodifiableList(Arrays.asList("speed", "passing",
            "dribbling", "kicking", "heading", "tackling", "strength", "stamina"));
    public static final List<String> ROLES = Collections.unmodifiableList(Arrays.asList(SigningBrief.ROLE_FIRST,
            SigningBrief.ROLE_SQUAD, SigningBrief.ROLE_PROSPECT));
    /** a brief's age range lies inside these (placeholder, D30) */
    public static final int YOUNGEST = 15;
    public static final int OLDEST = 45;
    /** the form starts at these ages (placeholder, D30) */
    public static final int DEFAULT_MIN_AGE = 18;
    public static final int DEFAULT_MAX_AGE = 32;
    /** the form's first fee and wage cap: this share of the most the board's budgets allow (placeholder, D30) */
    static final double DEFAULT_SHARE = 0.25;
    /** the deadline choices in days; 0 is the end of the club's season */
    public static final List<Integer> DEADLINE_DAYS = Collections.unmodifiableList(Arrays.asList(14, 30, 90, 0));

    private SigningBriefs() {
    }

    /** the most a brief's caps may be, in the club's book money; null where nothing bounds them */
    public record Caps(Long fee, Long wage) {
    }

    /** what filing came to: the brief, or the bundle key of what is wrong with it */
    public record Result(SigningBrief brief, String problemKey) {
        public boolean filed() {
            return brief != null;
        }
    }

    // ------------------------------------------------------------------------------------------------ caps

    /**
     * The ceilings of a club's caps: the fee cap inside the season's {@link TransferBudget} (the club's balance where
     * the board sets none), the wage cap inside the weekly wage budget (none where the board sets none).
     */
    public static Caps caps(SaveGame game, Club club) {
        BigDecimal budget = TransferBudget.of(game, club);
        Long fee = null;
        if (budget != null) {
            fee = whole(budget);
        } else if (club != null && club.getClubBalance() != null) {
            fee = Math.max(0L, whole(club.getClubBalance()));
        }
        WageBudget wages = WageBudget.of(game, club);
        Long wage = wages != null && wages.budget() != null ? Long.valueOf(whole(wages.budget())) : null;
        return new Caps(fee, wage);
    }

    private static long whole(BigDecimal money) {
        return money.setScale(0, RoundingMode.HALF_UP).longValue();
    }

    // ------------------------------------------------------------------------------------------------ the form's start

    /** @return a brief with the form's starting values for the club on the day (not filed) */
    public static SigningBrief draft(SaveGame game, Club club, LocalDate day) {
        SigningBrief b = new SigningBrief();
        b.setClubId(club != null ? club.getId() : null);
        b.setRole(SigningBrief.ROLE_FIRST);
        b.setMinAge(DEFAULT_MIN_AGE);
        b.setMaxAge(DEFAULT_MAX_AGE);
        Caps caps = caps(game, club);
        b.setFeeCap(caps.fee() != null ? Math.round(caps.fee() * DEFAULT_SHARE) : 0L);
        b.setWageCap(caps.wage() != null ? Math.round(caps.wage() * DEFAULT_SHARE) : 0L);
        b.setDeadline(deadline(club, day, DEADLINE_DAYS.get(DEADLINE_DAYS.size() - 1)).toString());
        return b;
    }

    /** @return the last day for a deadline choice: that many days on, or (0) the last day of the club's season */
    public static LocalDate deadline(Club club, LocalDate day, int days) {
        if (days > 0) {
            return day.plusDays(days);
        }
        LocalDateTime end = ContractCalendar.seasonEnd(club, CommitteeManager.footballYear(day.atStartOfDay()));
        return end.toLocalDate().isBefore(day) ? day : end.toLocalDate();
    }

    /** @return the places the form offers the club: the era's eight or more, plus any a man of its squad holds */
    public static List<Position> positionsFor(Club club) {
        Set<Position> out = new LinkedHashSet<>();
        for (Position p : Position.values()) {
            if (!p.isV2()) {
                out.add(p);
            }
        }
        if (club != null && club.getPlayers() != null) {
            for (Player m : club.getPlayers()) {
                if (m != null && m.getPosition() != null) {
                    out.add(m.getPosition());
                }
            }
        }
        List<Position> list = new ArrayList<>(out);
        list.sort(java.util.Comparator.comparingInt(Position::displayOrder));
        return list;
    }

    // ------------------------------------------------------------------------------------------------ the holder

    /** @return who holds the club's transfer-fees power today (a {@code Ladder.HOLDERS} id; the committee when unknown) */
    public static String holderOf(SaveGame game, Club club) {
        return ClubPowers.decide(game, club, ClubPowers.FEE).holder();
    }

    /** @return the holder as the letters say it: "the committee", "the chairman", or the top post's title today */
    public static String holderText(SaveGame game, Club club, String holder) {
        if (ClubPowers.TOP_POST.equals(holder)) {
            return LanguageModLoader.format("brief_holder_toppost", RoleTitles.shown(game, club));
        }
        String key = "brief_holder_" + holder;
        String text = LanguageModLoader.getValue(key);
        return key.equals(text) || text == null ? holder : text;
    }

    // ------------------------------------------------------------------------------------------------ filing

    /**
     * Files the brief for the club on the day: checks it, keeps the caps inside the budgets, sets its holder, deadline,
     * id and date, adds it to the game and posts the confirming letter.
     */
    public static Result file(SaveGame game, Club club, SigningBrief wish, LocalDateTime now) {
        if (game == null || club == null || wish == null || now == null) {
            return new Result(null, "brief_problem_none");
        }
        LocalDate day = now.toLocalDate();
        if (wish.getPositions().isEmpty()) {
            return new Result(null, "brief_problem_position");
        }
        if (!ROLES.contains(wish.getRole())) {
            wish.setRole(SigningBrief.ROLE_FIRST);
        }
        int lo = clamp(wish.getMinAge(), YOUNGEST, OLDEST);
        int hi = clamp(wish.getMaxAge(), YOUNGEST, OLDEST);
        wish.setMinAge(Math.min(lo, hi));
        wish.setMaxAge(Math.max(lo, hi));
        Caps caps = caps(game, club);
        wish.setFeeCap(clampCap(wish.getFeeCap(), caps.fee()));
        wish.setWageCap(clampCap(wish.getWageCap(), caps.wage()));
        LocalDate by = parse(wish.getDeadline());
        if (by == null || by.isBefore(day)) {
            return new Result(null, "brief_problem_deadline");
        }
        List<String> kept = new ArrayList<>();
        for (String s : wish.getMinStars()) {
            int at = s.indexOf(':');
            if (at > 0 && ATTRIBUTES.contains(s.substring(0, at))) {
                int stars = clamp(Integer.parseInt(s.substring(at + 1)), 0, 5);
                if (stars > 0) {
                    kept.add(s.substring(0, at) + ":" + stars);
                }
            }
        }
        wish.setMinStars(kept);
        wish.setClubId(club.getId());
        wish.setHolder(holderOf(game, club));
        wish.setFiledOn(day.toString());
        wish.setStatus(SigningBrief.OPEN);
        wish.setId(nextId(game));
        game.getSigningBriefs().add(wish);
        letter(game, club, wish, now);
        return new Result(wish, null);
    }

    /** @return the cap inside its ceiling (none: as asked), never below nothing */
    static long clampCap(long asked, Long ceiling) {
        long v = Math.max(0L, asked);
        return ceiling == null ? v : Math.min(v, Math.max(0L, ceiling));
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static LocalDate parse(String iso) {
        try {
            return iso == null ? null : LocalDate.parse(iso);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private static long nextId(SaveGame game) {
        long top = 0;
        for (SigningBrief b : game.getSigningBriefs()) {
            top = Math.max(top, b.getId());
        }
        return top + 1;
    }

    /** @return the club's open briefs, oldest first */
    public static List<SigningBrief> open(SaveGame game, Club club) {
        List<SigningBrief> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        for (SigningBrief b : game.getSigningBriefs()) {
            if (b.isOpen() && club.getId() != null && club.getId().equals(b.getClubId())) {
                out.add(b);
            }
        }
        return out;
    }

    /** the secretary takes an open brief back */
    public static boolean withdraw(SaveGame game, long id) {
        for (SigningBrief b : game.getSigningBriefs()) {
            if (b.getId() == id && b.isOpen()) {
                b.setStatus(SigningBrief.WITHDRAWN);
                return true;
            }
        }
        return false;
    }

    /** @return the whole stars an attribute floor asks, as the lowest value on the attribute scale a man must reach */
    public static float floorValue(int stars) {
        if (stars <= 1) {
            return 0f;
        }
        return Perception.BANDS[Math.min(stars, Perception.BANDS.length + 1) - 2];
    }

    // ------------------------------------------------------------------------------------------------ words

    /** @return the brief in one line of words: places, role, ages, caps, deadline, the holder, automatic or not */
    public static String summary(SaveGame game, Club club, SigningBrief b) {
        LocalDate by = parse(b.getDeadline());
        List<String> places = new ArrayList<>();
        for (String name : b.getPositions()) {
            try {
                Position p = Position.valueOf(name);
                places.add(LanguageModLoader.getValue(p.labelKey(by)));
            } catch (IllegalArgumentException e) {
                places.add(name);
            }
        }
        String place = places.isEmpty() ? LanguageModLoader.getValue("brief_any_place") : String.join(" / ", places);
        String line = LanguageModLoader.format("brief_summary", place,
                LanguageModLoader.getValue(roleKey(b.getRole())), b.getMinAge(), b.getMaxAge(),
                money(club, b.getFeeCap()), money(club, b.getWageCap()), by == null ? "" : com.rndmodgames.localization.GameFormat.mediumDate(by),
                holderText(game, club, b.getHolder()));
        if (b.isAutoSign()) {
            line = line + " " + LanguageModLoader.getValue("brief_summary_auto");
        }
        return line;
    }

    /** @return the bundle key of a role's words */
    public static String roleKey(String role) {
        return switch (role == null ? "" : role) {
        case SigningBrief.ROLE_SQUAD -> "brief_role_squad";
        case SigningBrief.ROLE_PROSPECT -> "brief_role_prospect";
        default -> "brief_role_first";
        };
    }

    /** @return a cap as the club's money, "nothing" at zero */
    public static String money(Club club, long books) {
        return books <= 0 ? LanguageModLoader.getValue("brief_nothing")
                : BookMoney.text(club, BigDecimal.valueOf(books));
    }

    /** the letter that says the brief is filed (inbox, opens the Transfers screen) */
    private static void letter(SaveGame game, Club club, SigningBrief b, LocalDateTime now) {
        Message m = Signings.post(game, club, now, "brief_filed", LanguageModLoader.getValue("brief_letter_title"),
                LanguageModLoader.format("brief_letter_body", holderText(game, club, b.getHolder()),
                        summary(game, club, b)));
        m.setActionScreen(GameScreenId.TRANSFERS);
    }
}
