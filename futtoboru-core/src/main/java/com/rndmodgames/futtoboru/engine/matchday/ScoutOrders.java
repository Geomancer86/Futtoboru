package com.rndmodgames.futtoboru.engine.matchday;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-03a (Council FUT-05): the chief scout's orders. The secretary orders the club's chief scout (the staff post of
 * {@link StaffPosts}) to watch a named man or the club's next opponent. He files a dated report every
 * {@link #REPORT_DAYS} days (at most {@link #MAX_MAN_REPORTS} for a man; for an opponent the last comes the day
 * before the match); each report adds ninety minutes to what he has seen of those men ({@link Perception#watch}), so
 * the club's range, and its stars ({@code PerceptionStars}), narrow. The player's club reads each report as a letter and,
 * for an opponent, on the match preview. The AI clubs (D31) order their scout to watch their next opponent through the
 * same {@link #order}, on one named draw per club and match. One open order per club (one scout, one errand); the
 * scout's wage is the cost. Every number a placeholder (D30). No libGDX; no draw but the named ones.
 */
public final class ScoutOrders {

    public static final String MSG_REPORT = "SCOUT_REPORT";
    private static final String LEVEL_KEY = "opinion_level_";
    /** placeholder (D30): days between reports */
    public static final int REPORT_DAYS = 7;
    /** placeholder (D30): the most reports on one man */
    public static final int MAX_MAN_REPORTS = 4;
    /** placeholder (D30): the chance an AI club with a chief scout orders him to watch its next opponent */
    public static final double AI_CHANCE = 0.4;
    /** placeholder (D30): how far ahead an AI club looks for the match */
    public static final int AI_HORIZON_DAYS = 14;
    /** how many danger men a report names */
    public static final int DANGER_MEN = 2;

    private ScoutOrders() {
    }

    /** @return the club's chief scout as an observer, or null when it has none */
    public static Observers.Observer scoutOf(SaveGame game, Club club, RandomSource root) {
        for (Observers.Observer o : Observers.of(game, club, root)) {
            if (Observers.SCOUT.equals(o.role())) {
                return o;
            }
        }
        return null;
    }

    /** @return the club's open order, or null */
    public static ScoutOrder openOrder(SaveGame game, Long club) {
        ScoutOrder found = null;
        if (game == null || club == null) {
            return null;
        }
        for (ScoutOrder o : game.getScoutOrders()) {
            if (!o.isDone() && club.equals(o.getClub())) {
                found = o;
            }
        }
        return found;
    }

    /** @return the latest order of the club for this match (open or done), or null */
    public static ScoutOrder forMatch(SaveGame game, Long club, Long match) {
        ScoutOrder found = null;
        if (game == null || club == null || match == null) {
            return null;
        }
        for (ScoutOrder o : game.getScoutOrders()) {
            if (ScoutOrder.OPPONENT.equals(o.getKind()) && club.equals(o.getClub()) && match.equals(o.getForMatch())) {
                found = o;
            }
        }
        return found;
    }

    /** @return the latest order of the club on this man, or null */
    public static ScoutOrder forMan(SaveGame game, Long club, Long player) {
        ScoutOrder found = null;
        if (game == null || club == null || player == null) {
            return null;
        }
        for (ScoutOrder o : game.getScoutOrders()) {
            if (ScoutOrder.MAN.equals(o.getKind()) && club.equals(o.getClub()) && player.equals(o.getPlayer())) {
                found = o;
            }
        }
        return found;
    }

    /** @return true when the club can give an order now (a chief scout in the post, none on an errand) */
    public static boolean canOrder(SaveGame game, Club club, RandomSource root) {
        return club != null && openOrder(game, club.getId()) == null && scoutOf(game, club, root) != null;
    }

    /**
     * Orders the chief scout to watch a man (never one of the club's own).
     *
     * @return the order, or null when the club cannot order now or the man is its own
     */
    public static ScoutOrder orderMan(SaveGame game, Club club, Player man, LocalDateTime now, RandomSource root) {
        if (man == null || man.getId() == null || now == null || Perception.isOwn(game, man)
                || !canOrder(game, club, root)) {
            return null;
        }
        Observers.Observer scout = scoutOf(game, club, root);
        ScoutOrder order = new ScoutOrder(club.getId(), ScoutOrder.MAN, man.getId(), null, null, scout.key(),
                scout.name(), now, now.plusDays(REPORT_DAYS));
        game.getScoutOrders().add(order);
        return order;
    }

    /**
     * Orders the chief scout to watch the opponent of {@code ours}; his reports come before the match.
     *
     * @return the order, or null when the club cannot order now, the match is not one to come, or one was ordered
     */
    public static ScoutOrder orderOpponent(SaveGame game, Club club, Match ours, LocalDateTime now,
            RandomSource root) {
        Club opp = OppositionWatch.opponentOf(game, club, ours);
        if (opp == null || ours.getId() == null || ours.getMatchDateTime() == null || now == null
                || Boolean.TRUE.equals(ours.getIsPlayed()) || !ours.getMatchDateTime().toLocalDate().isAfter(now.toLocalDate())
                || forMatch(game, club.getId(), ours.getId()) != null || !canOrder(game, club, root)) {
            return null;
        }
        Observers.Observer scout = scoutOf(game, club, root);
        ScoutOrder order = new ScoutOrder(club.getId(), ScoutOrder.OPPONENT, null, opp.getId(), ours.getId(),
                scout.key(), scout.name(), now, null);
        order.setNextReport(nextOpponentReport(now, ours.getMatchDateTime()));
        game.getScoutOrders().add(order);
        return order;
    }

    /** the next report day: a week on, but no later than the day before the match and no sooner than tomorrow */
    static LocalDateTime nextOpponentReport(LocalDateTime from, LocalDateTime matchTime) {
        LocalDate day = from.toLocalDate().plusDays(REPORT_DAYS);
        LocalDate last = matchTime.toLocalDate().minusDays(1);
        if (day.isAfter(last)) {
            day = last;
        }
        if (!day.isAfter(from.toLocalDate())) {
            day = from.toLocalDate().plusDays(1);
        }
        return day.atStartOfDay();
    }

    /** The day: every open order whose report is due files it; the AI clubs may give an order. */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null) {
            return;
        }
        for (ScoutOrder o : new ArrayList<>(game.getScoutOrders())) {
            if (!o.isDone() && o.getNextReport() != null && !o.getNextReport().isAfter(now)) {
                report(game, o, now, root);
            }
        }
        aiOrders(game, now, root);
    }

    private static void report(SaveGame game, ScoutOrder order, LocalDateTime now, RandomSource root) {
        Club club = game.getClubById(order.getClub());
        Observers.Observer scout = club != null ? scoutOf(game, club, root) : null;
        if (club == null || scout == null || !scout.key().equals(order.getScout())) {
            order.setDone(true); // the scout has left the club's service: nobody writes it down
            return;
        }
        boolean human = Shortlists.isHuman(game, club);
        if (ScoutOrder.MAN.equals(order.getKind())) {
            reportMan(game, club, order, scout, human, now, root);
        } else {
            reportOpponent(game, club, order, scout, human, now, root);
        }
    }

    private static void reportMan(SaveGame game, Club club, ScoutOrder order, Observers.Observer scout, boolean human,
            LocalDateTime now, RandomSource root) {
        Player man = Shortlists.man(game, order.getPlayer());
        if (man == null) {
            order.setDone(true);
            return;
        }
        Perception.watch(game, scout.key(), man, Perception.MATCH_MINUTES);
        Map<Perception.Attr, Perception.Range> ranges = OppositionWatch.view(game, scout, man, root);
        String conf = Perception.confidenceKey(ranges, Perception.isKeeper(man));
        order.file(new ScoutOrder.Report(now, null, null, null, List.of(), conf));
        if (order.getReports() >= MAX_MAN_REPORTS) {
            order.setDone(true);
        } else {
            order.setNextReport(now.plusDays(REPORT_DAYS));
        }
        if (human) {
            Person p = man.getPerson();
            String who = p != null ? TeamSheets.nameOf(man) : "?";
            boolean keeper = Perception.isKeeper(man);
            Float ability = CandidateOpinions.ability(ranges, keeper);
            StringBuilder words = new StringBuilder();
            for (String key : Perception.phraseKeys(ranges, keeper)) {
                words.append(words.length() == 0 ? "" : LanguageModLoader.getValue("perceive_join"))
                        .append(LanguageModLoader.getValue(key));
            }
            String level = PerceptionStars.withText(
                    LanguageModLoader.getValue(LEVEL_KEY + CandidateOpinions.level(ability)),
                    PerceptionStars.onScale(CandidateOpinions.abilityRange(ranges, keeper),
                            CandidateOpinions.LEVEL_CUTS));
            letter(game, club, now, LanguageModLoader.format("scout_report_man_title", scout.name(), who,
                    String.valueOf(order.getReports())),
                    LanguageModLoader.format("scout_report_man_body", scout.name(), who, level,
                            conf != null ? LanguageModLoader.getValue(conf) : "?", words.toString()),
                    GameScreenId.SHORTLIST);
        }
    }

    private static void reportOpponent(SaveGame game, Club club, ScoutOrder order, Observers.Observer scout,
            boolean human, LocalDateTime now, RandomSource root) {
        Club opp = game.getClubById(order.getOpponent());
        Match ours = OppositionWatch.matchOf(club, order.getForMatch());
        if (opp == null || ours == null || Boolean.TRUE.equals(ours.getIsPlayed())) {
            order.setDone(true);
            return;
        }
        TeamSheet sheet = TeamSheets.peek(opp);
        Map<Long, Player> squad = TeamSheets.squadById(opp);
        List<Player> men = new ArrayList<>();
        if (sheet != null) {
            for (Long id : sheet.selectedIds()) {
                Player p = id != null ? squad.get(id) : null;
                if (p != null) {
                    men.add(p);
                }
            }
        }
        if (men.isEmpty()) {
            men.addAll(squad.values());
            men.sort(Comparator.comparing(Player::getId));
        }
        for (Player p : men) {
            Perception.watch(game, scout.key(), p, Perception.MATCH_MINUTES);
        }
        List<Player> ranked = new ArrayList<>(men);
        Map<Long, Double> quality = new java.util.HashMap<>();
        Map<Long, Map<Perception.Attr, Perception.Range>> views = new java.util.HashMap<>();
        for (Player p : men) {
            Map<Perception.Attr, Perception.Range> r = OppositionWatch.view(game, scout, p, root);
            views.put(p.getId(), r);
            quality.put(p.getId(), OppositionWatch.quality(r, OppositionWatch.isKeeper(p)));
        }
        ranked.sort(Comparator.comparingDouble((Player p) -> -quality.get(p.getId())));
        List<Long> danger = new ArrayList<>();
        for (int i = 0; i < Math.min(DANGER_MEN, ranked.size()); i++) {
            danger.add(ranked.get(i).getId());
        }
        String conf = ranked.isEmpty() ? null
                : Perception.confidenceKey(views.get(ranked.get(0).getId()), OppositionWatch.isKeeper(ranked.get(0)));
        StringBuilder form = new StringBuilder();
        for (char c : MatchPreviewData.recentForm(opp)) {
            form.append(c);
        }
        ScoutOrder.Report r = new ScoutOrder.Report(now, sheet != null && sheet.getShape() != null
                ? sheet.getShape().name() : null, sheet != null && sheet.getStyle() != null ? sheet.getStyle().name()
                        : null, form.toString(), danger, conf);
        order.file(r);
        LocalDate matchDay = ours.getMatchDateTime() != null ? ours.getMatchDateTime().toLocalDate() : null;
        LocalDateTime next = matchDay != null && now.toLocalDate().plusDays(1).isBefore(matchDay)
                ? nextOpponentReport(now, ours.getMatchDateTime()) : null;
        if (next == null || !next.isAfter(now)) {
            order.setDone(true);
        } else {
            order.setNextReport(next);
        }
        if (human) {
            StringBuilder names = new StringBuilder();
            for (Long id : danger) {
                Player p = squad.get(id);
                names.append(names.length() == 0 ? "" : ", ").append(p != null ? TeamSheets.nameOf(p) : "?");
            }
            letter(game, club, now,
                    LanguageModLoader.format("scout_report_opp_title", scout.name(), opp.getName(),
                            String.valueOf(order.getReports())),
                    LanguageModLoader.format("scout_report_opp_body", scout.name(), opp.getName(), names.toString(),
                            conf != null ? LanguageModLoader.getValue(conf) : "?"),
                    GameScreenId.SHORTLIST);
        }
    }

    private static void letter(SaveGame game, Club club, LocalDateTime now, String title, String body,
            GameScreenId screen) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_REPORT);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(screen);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }

    /**
     * The AI side (D31): each club the player does not run, with a chief scout and none on an errand, may order him to
     * watch its next opponent (one named draw per club and match, so the answer does not change day to day).
     *
     * @return the orders given today
     */
    public static int aiOrders(SaveGame game, LocalDateTime now, RandomSource root) {
        int given = 0;
        if (root == null) {
            return 0;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club)
                    || StaffPosts.holderOf(game, club, Profession.CHIEF_SCOUT) == null
                    || openOrder(game, club.getId()) != null) {
                continue;
            }
            LocalDate today = now.toLocalDate();
            for (Match ours : OppositionWatch.comingMatches(club, today.plusDays(1), today.plusDays(AI_HORIZON_DAYS))) {
                if (forMatch(game, club.getId(), ours.getId()) != null) {
                    continue;
                }
                if (root.fork("scoutorder:" + club.getId() + ":" + ours.getId()).nextDouble() < AI_CHANCE
                        && orderOpponent(game, club, ours, now, root) != null) {
                    given++;
                }
                break; // the next match is the one he looks at
            }
        }
        return given;
    }
}
