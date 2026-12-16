package com.rndmodgames.futtoboru.engine.discipline;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.vices.ViceWording;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DIS-01: a discipline case by letter. On Wednesdays a man of any club may have committed an offence on the Tuesday
 * (kinds {@link #KINDS}); a man with low spirits is likelier ({@code low-spirits-weight}). The secretary answers:
 * accept the apology, fine him ({@link Spirits#fine}, the money booked as income) or leave him out of the club's next
 * match ({@code Player.suspendedUntil}, "suspended by the club" in {@link Availability}). The player's club gets a letter
 * that needs a reply (BUG-01 {@link ReplyMarks}); an AI club's case is answered at once by {@link #advise}, the same
 * function the PlayerBot uses (D31). Draws come from their own streams {@code discipline:<club>:<week>} (offence) and
 * {@code discipline-answer:<club>:<case>} (the advice). Numbers are placeholders ({@code gamedata/core/discipline/rules.json}, D30).
 */
public final class DisciplineCases {

    public static final String MSG_CASE = "DISCIPLINE_CASE";
    public static final String MSG_FOLLOW_UP = "DISCIPLINE_FOLLOWUP";

    public static final String ABSENCE = "absence";
    public static final String LATE_TRAIN = "late-train";
    public static final String DRINK = "drink";
    /** DIS-03: insolence to the trainer or the committee. */
    public static final String INSOLENCE = "insolence";
    public static final String[] KINDS = { ABSENCE, LATE_TRAIN, DRINK, INSOLENCE };

    /** VH-5a: PLEDGE, RETREAT and RELEASE answer a drink case that asks for a choice ({@link DrinkHabits}). */
    public enum Answer { ACCEPT, FINE, LEAVE_OUT, PLEDGE, RETREAT, RELEASE }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Double> cached;

    private DisciplineCases() {
    }

    /** The code defaults (the shipped placeholders). */
    public static Map<String, Double> defaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("man-week-rate", 0.004);
        m.put("low-spirits-weight", 3.0);
        m.put("low-spirits-below", 40.0);
        m.put("first-month-days", 30.0);
        m.put("reply-days", 4.0);
        m.put("fine-min", 0.25);
        m.put("fine-max", 1.0);
        m.put("fine-step", 0.25);
        m.put("repeat-days", 365.0);
        m.put("accept-gain", 1.0);
        m.put("out-spirits", -4.0);
        m.put("lenient", 0.2);
        m.put("kind-absence", 5.0);
        m.put("kind-late-train", 3.0);
        m.put("kind-drink", 2.0);
        m.put("kind-insolence", 1.0);
        m.put("fa-rate-per-match", 0.01);
        m.put("fa-wait-min-days", 21.0);
        m.put("fa-wait-max-days", 42.0);
        m.put("fa-ban-min-matches", 4.0);
        m.put("fa-ban-max-matches", 8.0);
        m.put("fa-kind-violent", 60.0);
        m.put("fa-kind-abusive", 30.0);
        m.put("fa-kind-rough", 10.0);
        return m;
    }

    /** The rule values of the loaded game data over the code defaults. */
    public static synchronized Map<String, Double> rules() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return defaults();
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = defaults();
            for (DataRecord r : data.all(GameData.DISCIPLINE_RULE)) {
                if (r.has("value") && r.decimal("value") != null) {
                    m.put(r.id(), r.decimal("value").doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** Called once a day, after the date moved: ends suspensions, lets old letters lapse, draws Wednesday's offences. */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        Map<String, Double> rules = rules();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getSuspendedUntil() != null
                        && today.toLocalDate().isAfter(p.getSuspendedUntil().toLocalDate())) {
                    p.setSuspendedUntil(null); // one match, then free
                }
            }
        }
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (c.isOpen() && c.getReplyBy() != null && today.toLocalDate().isAfter(c.getReplyBy().toLocalDate())) {
                answer(game, c, byRule(game.getClubById(c.getClubId()), c), today, null); // unanswered: the posted rule applies (DIS-03)
            }
        }
        if (today.getDayOfWeek() != DayOfWeek.WEDNESDAY || root == null || game.getGameStartDate() == null
                || today.isBefore(game.getGameStartDate().plusDays(rules.get("first-month-days").longValue()))) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            offence(game, club, today, rules, root, messages);
        }
    }

    /** One club's Wednesday: at most one man offends, drawn man by man in squad order on the club's own stream. */
    static DisciplineCase offence(SaveGame game, Club club, LocalDateTime today, Map<String, Double> rules,
            RandomSource root, MessageManager messages) {
        if (club.getPlayers() == null || club.getId() == null) {
            return null;
        }
        RandomSource r = root.fork("discipline:" + club.getId() + ":" + today.toLocalDate().minusDays(2));
        double level = Spirits.defaults().get(Spirits.LEVEL);
        for (Player p : club.getPlayers()) {
            if (p == null || p.getId() == null || p.getPerson() == null) {
                continue;
            }
            double low = Math.max(0, (level - Spirits.of(p)) / level);
            // DIS-03: a soft book lets the trouble spread, a strict one keeps the men careful
            double chance = rules.get("man-week-rate") * (1 + rules.get("low-spirits-weight") * low) * RuleBook.rate(club);
            // VH-5a: his drink habit moves the drink share of that chance (a club of average men offends as before)
            chance *= habitScale(rules, club, p);
            if (r.nextDouble() >= chance || !Availability.isAvailable(p)) {
                continue;
            }
            return open(game, club, p, drawKind(r, rules, club, p), today, false, rules, root, messages);
        }
        return null;
    }

    /** One offence recorded and handled: the letter (or the choice letter) for the player's club, the answer for an AI club. */
    static DisciplineCase open(SaveGame game, Club club, Player p, String kind, LocalDateTime today, boolean relapse,
            Map<String, Double> rules, RandomSource root, MessageManager messages) {
        DisciplineCase c = new DisciplineCase();
        c.setId(nextId(game));
        c.setClubId(club.getId());
        c.setPlayerId(p.getId());
        c.setKind(kind);
        c.setOffenceDate(today.toLocalDate().minusDays(1).atStartOfDay());
        c.setRepeat(repeatOf(game, p, today, rules));
        c.setFine(RuleBook.fineFor(club, c.getKind())); // DIS-03: the posted scale, not a draw
        c.setNth(RuleBook.offencesThisYear(game, p, today) + 1);
        c.setRelapse(relapse ? Boolean.TRUE : null);
        // VH-5a: his second drink offence of the year, or a broken pledge, asks for a choice (not the three answers)
        c.setDrinkChoice(DRINK.equals(kind) && (relapse || drinkOffencesThisYear(game, p, today) >= 1) ? Boolean.TRUE : null);
        game.getDisciplineCases().add(c);
        if (c.getNth() >= RuleBook.HEARD_AT) {
            heardByCommittee(game, club, c, p, today, messages);
        } else if (TeamSheets.isManaged(club, game)) {
            c.setReplyBy(today.toLocalDate().plusDays(rules.get("reply-days").longValue()).atTime(23, 59, 59));
            Message letter = letter(game, c, p, today, club);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            c.setLetterId(letter.getId());
        } else {
            answer(game, c, advise(game, c, root), today, null); // D31: the AI secretary, same function
        }
        return c;
    }

    /** VH-5a: a pledged man broke it: a new drink case, answered by the letter's choice (or at once by an AI club). */
    static DisciplineCase relapse(SaveGame game, Club club, Player p, LocalDateTime today, RandomSource root,
            MessageManager messages) {
        return open(game, club, p, DRINK, today, true, rules(), root, messages);
    }

    /** @return how many drink offences the man has on the books this football year */
    static int drinkOffencesThisYear(SaveGame game, Player p, LocalDateTime day) {
        int year = com.rndmodgames.futtoboru.engine.committee.CommitteeManager.seasonOf(game, day);
        int n = 0;
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (DRINK.equals(c.getKind()) && p.getId().equals(c.getPlayerId()) && c.getOffenceDate() != null
                    && com.rndmodgames.futtoboru.engine.committee.CommitteeManager.seasonOf(game, c.getOffenceDate()) == year) {
                n++;
            }
        }
        return n;
    }

    /** VH-5a: his chance of an offence over an average man's: the drink part of the weights moves with his habit. */
    static double habitScale(Map<String, Double> rules, Club club, Player p) {
        double other = 0;
        double otherHis = 0;
        for (String k : KINDS) {
            if (!DRINK.equals(k)) {
                other += rules.get("kind-" + k);
                otherHis += rules.get("kind-" + k) * (hotKind(k) ? Temperament.offenceFactor(p) : 1.0);
            }
        }
        double drink = weight(rules, DRINK, club);
        return (otherHis + drink * DrinkHabits.factor(p)) / (other + drink);
    }

    private static String drawKind(RandomSource r, Map<String, Double> rules, Club club, Player p) {
        double total = 0;
        for (String k : KINDS) {
            total += weight(rules, k, club, p);
        }
        double x = r.nextDouble() * total;
        for (String k : KINDS) {
            x -= weight(rules, k, club, p);
            if (x < 0) {
                return k;
            }
        }
        return KINDS[0];
    }

    private static double weight(Map<String, Double> rules, String kind, Club club, Player p) {
        double w = weight(rules, kind, club);
        if (hotKind(kind)) {
            return w * Temperament.offenceFactor(p); // VH-3a: a hot head is late and insolent more often
        }
        return DRINK.equals(kind) ? w * DrinkHabits.factor(p) : w;
    }

    /** VH-3a: the offences a man's temperament moves (lateness, insolence). */
    static boolean hotKind(String kind) {
        return LATE_TRAIN.equals(kind) || INSOLENCE.equals(kind);
    }

    private static double weight(Map<String, Double> rules, String kind, Club club) {
        double w = rules.get("kind-" + kind);
        return DRINK.equals(kind) ? w * RuleBook.drinkWeight(club) : w;
    }

    /**
     * DIS-03: a man's third offence of the football year goes to the committee, not to the scale: it votes by name
     * ({@link RuleBook#hear}) and suspends him, lists him open to offers or releases him. The player's club gets a
     * letter naming the votes; an AI club's committee decides the same way (D31).
     */
    private static void heardByCommittee(SaveGame game, Club club, DisciplineCase c, Player p, LocalDateTime today,
            MessageManager messages) {
        boolean managed = TeamSheets.isManaged(club, game);
        java.util.List<com.rndmodgames.futtoboru.data.CommitteeMotion.MemberVote> votes = RuleBook.hear(game, club, c, p,
                today, managed);
        c.setAnswer("COMMITTEE");
        c.setAnsweredOn(today);
        if (!managed || messages == null) {
            return;
        }
        String name = TeamSheets.nameOf(p);
        StringBuilder text = new StringBuilder(LanguageModLoader.format(kindKey(c.getKind()), name, day(c.getOffenceDate())));
        text.append(" ").append(LanguageModLoader.format("rules_heard_third", GameFormat.integer(c.getNth())));
        text.append("\n").append(LanguageModLoader.format(switch (c.getDecision()) {
            case RuleBook.RELEASE -> "rules_heard_release";
            case RuleBook.LIST -> "rules_heard_list";
            default -> "rules_heard_suspend";
        }, name));
        for (com.rndmodgames.futtoboru.data.CommitteeMotion.MemberVote v : votes) {
            text.append("\n").append(LanguageModLoader.format(v.isYes() ? "motion_vote_yes" : "motion_vote_no",
                    v.getName(), LanguageModLoader.getValue(Committee.roleKey(v.getRole())),
                    LanguageModLoader.getValue(v.getReason())));
        }
        Message m = base(MSG_FOLLOW_UP, LanguageModLoader.format("rules_heard_title", name,
                GameFormat.mediumDate(today.toLocalDate())), text.toString(), today);
        messages.deliverMessage(m);
        c.setLetterId(m.getId());
    }

    private static String kindKey(String kind) {
        return switch (kind) {
            case LATE_TRAIN -> "discipline_kind_late_train";
            case DRINK -> ViceWording.key("discipline_kind_drink");
            case INSOLENCE -> "discipline_kind_insolence";
            default -> "discipline_kind_absence";
        };
    }

    private static boolean repeatOf(SaveGame game, Player p, LocalDateTime today, Map<String, Double> rules) {
        LocalDateTime from = today.minusDays(rules.get("repeat-days").longValue());
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (p.getId().equals(c.getPlayerId()) && c.getOffenceDate() != null && c.getOffenceDate().isAfter(from)) {
                return true;
            }
        }
        return false;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (c.getId() != null) {
                max = Math.max(max, c.getId());
            }
        }
        return max + 1;
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /**
     * What a sensible secretary does: the very function of every AI club and of the PlayerBot. A man whose spirits are
     * already low is forgiven the first time; a second offence is left out; drink is fined; the rest is accepted. A
     * small share of secretaries are lenient. Draws on {@code discipline-answer:<club>:<case>}.
     */
    public static Answer advise(SaveGame game, DisciplineCase c, RandomSource root) {
        Map<String, Double> rules = rules();
        Player p = playerOf(game, c);
        if (c.isDrinkChoice() && p != null) {
            return DrinkHabits.advise(game.getClubById(c.getClubId()), p); // VH-5a: by the rule book and the purse, no dice
        }
        RandomSource r = root.fork("discipline-answer:" + c.getClubId() + ":" + c.getId());
        double lenient = r.nextDouble();
        if (p == null) {
            return Answer.ACCEPT;
        }
        if (!c.isRepeat() && Spirits.of(p) < rules.get("low-spirits-below")) {
            return Answer.ACCEPT;
        }
        Club club = game.getClubById(c.getClubId());
        Answer a = c.isRepeat() && RuleBook.STRICT.equals(RuleBook.scaleOf(club)) ? Answer.LEAVE_OUT : byRule(club, c);
        return a != Answer.ACCEPT && lenient < rules.get("lenient") ? Answer.ACCEPT : a;
    }

    /** DIS-03: what the posted rule book says of a case: fined by its scale (a soft book lets small offences go). */
    static Answer byRule(Club club, DisciplineCase c) {
        return RuleBook.SOFT.equals(RuleBook.scaleOf(club)) && !DRINK.equals(c.getKind()) ? Answer.ACCEPT : Answer.FINE;
    }

    /**
     * Applies an answer: the man's spirits, the money, the suspension. Returns the follow-up letter for the player's
     * club (null for an AI club or when the case was answered already); the caller delivers it.
     */
    public static Message answer(SaveGame game, DisciplineCase c, Answer a, LocalDateTime today, MessageManager messages) {
        if (game == null || c == null || a == null || !c.isOpen()) {
            return null;
        }
        Player p = playerOf(game, c);
        Club club = game.getClubById(c.getClubId());
        c.setAnswer(a.name());
        c.setAnsweredOn(today);
        if (p == null || club == null) {
            return null;
        }
        Map<String, Double> rules = rules();
        // VH-5a: a release that cannot be done (squad at eleven, no money) falls back to the rule book's fine
        if (a == Answer.RELEASE && (MidSeasonRelease.whyNot(club, p) != null
                || !MidSeasonRelease.release(game, club, p, today, TeamSheets.isManaged(club, game)))) {
            a = Answer.FINE;
            c.setAnswer(a.name());
        }
        switch (a) {
            case RELEASE -> {
                // gone: the club pays him up (MidSeasonRelease); a man released for drink is no longer its habit
            }
            case PLEDGE -> DrinkHabits.pledge(club, p, today);
            case RETREAT -> {
                if (CandidateSources.canAfford(club, DrinkHabits.defaults().get("retreat-pence").intValue())) {
                    DrinkHabits.retreat(club, p, today);
                } else {
                    a = Answer.PLEDGE; // cannot pay for the stay: he takes the pledge instead
                    c.setAnswer(a.name());
                    DrinkHabits.pledge(club, p, today);
                }
            }
            case FINE -> {
                DrinkHabits.fined(p);
                Spirits.fine(p);
                BigDecimal fine = c.getFine() != null ? c.getFine() : BigDecimal.ZERO;
                // FIX-RED5: booked once as a one-off income line (otherIncome), so the books explain the balance
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club,
                        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(fine.multiply(BigDecimal.valueOf(240))
                                .setScale(0, RoundingMode.HALF_UP).intValueExact()),
                        today, com.rndmodgames.futtoboru.engine.vices.VicesForm.TAG_FINE); // VH-4b: named on the finance screen
            }
            case LEAVE_OUT -> {
                p.setSuspendedUntil(nextMatchDay(club, today));
                Spirits.shift(p, Temperament.swing(p, rules.get("out-spirits"))); // VH-3a
            }
            default -> Spirits.shift(p, rules.get("accept-gain"));
        }
        com.rndmodgames.futtoboru.engine.career.DressingRoom.discipline(
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, club), a, c.isRepeat(),
                today.toLocalDate()); // CAREER-08: fair or harsh, in his men's eyes
        if (!TeamSheets.isManaged(club, game) || messages == null) {
            return null;
        }
        Message follow = followUp(c, p, a, today);
        messages.deliverMessage(follow);
        return follow;
    }

    /** The day of the club's next scheduled match, else a week on. */
    static LocalDateTime nextMatchDay(Club club, LocalDateTime today) {
        LocalDateTime best = null;
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && !m.getMatchDateTime().toLocalDate().isBefore(today.toLocalDate())
                        && (best == null || m.getMatchDateTime().isBefore(best))) {
                    best = m.getMatchDateTime();
                }
            }
        }
        return best != null ? best : today.plusDays(7);
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static Player playerOf(SaveGame game, DisciplineCase c) {
        Club club = game.getClubById(c.getClubId());
        if (club == null || club.getPlayers() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && c.getPlayerId() != null && c.getPlayerId().equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** The case a letter asks about (its action data is the case id), or null. */
    public static DisciplineCase ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (c.getId() != null && c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static String day(LocalDateTime d) {
        return LanguageModLoader.getValue(switch (d.getDayOfWeek()) {
            case MONDAY -> "report_weekday_1";
            case TUESDAY -> "report_weekday_2";
            case WEDNESDAY -> "report_weekday_3";
            case THURSDAY -> "report_weekday_4";
            case FRIDAY -> "report_weekday_5";
            case SATURDAY -> "report_weekday_6";
            case SUNDAY -> "report_weekday_7";
        });
    }

    private static Message letter(SaveGame game, DisciplineCase c, Player p, LocalDateTime today, Club club) {
        String name = TeamSheets.nameOf(p);
        if (c.isDrinkChoice()) {
            return drinkLetter(game, c, p, today, club, name);
        }
        StringBuilder text = new StringBuilder(LanguageModLoader.format(kindKey(c.getKind()), name, day(c.getOffenceDate())));
        if (c.isRepeat()) {
            text.append(" ").append(LanguageModLoader.getValue("discipline_repeat"));
        }
        // VH-3a: a quick temper is on the trainer's note once the club has seen enough of him
        if (hotKind(c.getKind()) && com.rndmodgames.futtoboru.engine.recruitment.MakeupKnown.known(game, p)) {
            text.append("\n").append(LanguageModLoader.format("drink_note_line", name,
                    LanguageModLoader.getValue(Temperament.wordKey(p))));
        }
        // DIS-03: the why line: what the posted scale says, and how many times this year
        text.append("\n").append(LanguageModLoader.format("rules_letter_scale",
                LanguageModLoader.getValue(RuleBook.scaleKey(RuleBook.scaleOf(club))), Money.format(c.getFine()),
                GameFormat.integer(c.getNth())));
        text.append("\n").append(LanguageModLoader.format("discipline_fine_offer", Money.format(c.getFine())));
        Message m = base(MSG_CASE, LanguageModLoader.format("discipline_letter_title", name,
                com.rndmodgames.localization.GameFormat.mediumDate(c.getOffenceDate().toLocalDate())), text.toString(), today);
        m.setActionData(c.getId());
        ReplyMarks.mark(m, c.getReplyBy().toLocalDate());
        return m;
    }

    /** VH-5a: the choice letter of a second drink offence or a broken pledge: why it comes, the trainer's note, the choices. */
    private static Message drinkLetter(SaveGame game, DisciplineCase c, Player p, LocalDateTime today, Club club,
            String name) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format(
                ViceWording.key(c.isRelapse() ? "drink_letter_relapse" : "drink_letter_second"), name,
                day(c.getOffenceDate())));
        if (ViceWording.softened()) {
            text.append("\n").append(LanguageModLoader.format("drink_note_line_soft", name)); // VH-2a: no drink words
        } else {
            text.append("\n").append(LanguageModLoader.format("drink_note_line", name,
                    LanguageModLoader.getValue(DrinkHabits.noteKey(game, p))));
        }
        text.append("\n").append(LanguageModLoader.format("rules_letter_scale",
                LanguageModLoader.getValue(RuleBook.scaleKey(RuleBook.scaleOf(club))), Money.format(c.getFine()),
                GameFormat.integer(c.getNth())));
        Message m = base(MSG_CASE, LanguageModLoader.format(ViceWording.key("drink_letter_title"), name,
                GameFormat.mediumDate(c.getOffenceDate().toLocalDate())), text.toString(), today);
        m.setActionData(c.getId());
        ReplyMarks.mark(m, c.getReplyBy().toLocalDate());
        return m;
    }

    private static Message followUp(DisciplineCase c, Player p, Answer a, LocalDateTime today) {
        String name = TeamSheets.nameOf(p);
        String key = a.name().toLowerCase(java.util.Locale.ROOT);
        String others = "discipline_others_" + key + (a == Answer.ACCEPT && c.isRepeat() ? "_repeat" : "");
        String text = LanguageModLoader.format(switch (a) {
            case FINE -> "discipline_him_fine";
            case LEAVE_OUT -> "discipline_him_leave_out";
            case PLEDGE -> ViceWording.key("discipline_him_pledge");
            case RETREAT -> ViceWording.key("discipline_him_retreat");
            case RELEASE -> "discipline_him_release";
            default -> "discipline_him_accept";
        }, name,
                LanguageModLoader.getValue(Spirits.of(p) < 35 ? "discipline_mood_low" : "discipline_mood_ok"))
                + "\n" + LanguageModLoader.getValue(others);
        return base(MSG_FOLLOW_UP, LanguageModLoader.format("discipline_followup_title", name,
                com.rndmodgames.localization.GameFormat.mediumDate(today.toLocalDate())), text, today);
    }

    private static Message base(String type, String title, String text, LocalDateTime today) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
