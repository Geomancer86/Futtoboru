package com.rndmodgames.futtoboru.engine.era;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ER66-08 (ERA_RULES_1966_1972 section 5, Q-ER66-3): the {@code club.dissolved} era op. An event's
 * {@code clubOps} end a club on the event's {@code effective} day (any club id, any date; Third Lanark, 7 June 1967).
 * <ul>
 * <li>An AI club folds: it leaves every league and the next edition's fixtures (the clubs it was to play simply lose
 * those games, as the real Division Two went one club short), its men go to the free-agent pool, and the inbox carries
 * the news ({@code <message.key>.title/.body}). It signs and re-engages no one afterwards.</li>
 * <li>The player's club is offered a rescue first: on the op's {@code rescue.letter} day a letter explains the debts
 * and the price. Accept books the price and the club lives; refuse (or no answer by the day) ends his tenure the way a
 * dismissal does, and the club folds on its day like any other.</li>
 * </ul>
 * State lives in {@link SaveGame#getWorld()} under {@code club.dissolved.<club data id>}: {@link #PENDING},
 * {@link #RESCUED}, {@link #REFUSED}, {@link #FOLDED}. Sandbox never plays history's folds. Draw-free.
 */
public final class ClubDissolution {

    public static final String MSG_RESCUE = "CLUB_RESCUE";
    public static final String MSG_DISSOLVED = "CLUB_DISSOLVED";
    public static final String KEY = "club.dissolved.";
    public static final String PENDING = "pending";
    public static final String RESCUED = "rescued";
    public static final String REFUSED = "refused";
    public static final String FOLDED = "folded";
    /** placeholder (D30): the rescue is never cheaper than the books' debt plus this many pounds */
    static final double DEBT_MARGIN_POUNDS = 1000;
    private static final BigDecimal PENCE_A_POUND = BigDecimal.valueOf(240);

    private static final String TITLE = ".title";
    private static final String BODY = ".body";

    private ClubDissolution() {
    }

    private static String text(EraProfile.Event e, String part) {
        return LanguageModLoader.getValue(e.messageKey() + part);
    }

    /** What a rescue letter asks: the club, the price in engine pounds and the day it lapses. */
    public record Offer(Club club, BigDecimal pounds, LocalDate deadline) {
    }

    /** @return the club's state ({@link #PENDING}...), or null when no op has touched it */
    public static String stateOf(SaveGame game, String clubDataId) {
        return game == null || clubDataId == null ? null : game.getWorld().get(KEY + clubDataId);
    }

    /** @return true once the club has folded (it is in no league and does nothing) */
    public static boolean dissolved(SaveGame game, Club club) {
        return club != null && FOLDED.equals(stateOf(game, club.getDataId()));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** One game day: the rescue letters due and the folds due, from the era's club ops. */
    public static void daily(SaveGame game, LocalDate today, EraProfile era, MessageManager messages,
            ClubStaffManager staff) {
        if (game == null || era == null || today == null || WorldOptions.worldMode(game) == WorldMode.SANDBOX) {
            return;
        }
        LocalDate start = game.getGameStartDate() == null ? null : game.getGameStartDate().toLocalDate();
        for (EraProfile.Event e : era.events()) {
            for (EraProfile.ClubOp op : e.clubOps()) {
                if (start != null && !e.effective().isAfter(start)) {
                    continue; // history before the game began
                }
                Club club = clubOf(game, op.club());
                String state = stateOf(game, op.club());
                if (club == null || FOLDED.equals(state)) {
                    continue;
                }
                boolean ours = isOurs(game, club);
                if (ours && state == null && op.rescueLetter() != null && !today.isBefore(op.rescueLetter())
                        && today.isBefore(e.effective())) {
                    offer(game, e, op, club, today, messages);
                }
                if (today.isBefore(e.effective())) {
                    continue;
                }
                if (RESCUED.equals(state)) {
                    continue; // the club lives on
                }
                if (ours && !REFUSED.equals(state)) {
                    refuse(game, club, today.atStartOfDay(), staff); // no answer by the day: the creditors win
                }
                fold(game, e, club, today, messages);
            }
        }
    }

    private static boolean isOurs(SaveGame game, Club club) {
        Club mine = game.getCurrentClub();
        return mine != null && club.getId() != null && club.getId().equals(mine.getId());
    }

    static Club clubOf(SaveGame game, String dataId) {
        if (game == null || dataId == null) {
            return null;
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the rescue

    private static BigDecimal price(Club club, EraProfile.ClubOp op) {
        BigDecimal debt = BookMoney.balancePounds(club).negate().max(BigDecimal.ZERO);
        return debt.add(BigDecimal.valueOf(DEBT_MARGIN_POUNDS)).max(BigDecimal.valueOf(op.rescueCostPounds()))
                .setScale(0, RoundingMode.CEILING);
    }

    private static void offer(SaveGame game, EraProfile.Event e, EraProfile.ClubOp op, Club club, LocalDate today,
            MessageManager messages) {
        game.getWorld().put(KEY + op.club(), PENDING);
        if (messages == null) {
            return;
        }
        BigDecimal pounds = price(club, op);
        BigDecimal debt = BookMoney.balancePounds(club).negate().max(BigDecimal.ZERO);
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG_RESCUE);
        m.setPriority(MessagePriority.URGENT);
        m.setSender(club.getName());
        m.setTitle(LanguageModLoader.format("club_rescue_title", club.getName()));
        LetterTokens.set(m, LanguageModLoader.format("club_rescue_text", LetterTokens.club(club),
                BookMoney.text(club, BookMoney.toBooks(club, debt)), BookMoney.text(club, BookMoney.toBooks(club, pounds)),
                com.rndmodgames.localization.GameFormat.mediumDate(e.effective())));
        m.setActionData(op.club());
        m.setMessageTime(today.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        messages.deliverMessage(m);
    }

    /** @return the offer a rescue letter carries, or null when it is not one (or its club is unknown) */
    public static Offer offerOf(SaveGame game, EraProfile era, Message letter) {
        if (game == null || era == null || letter == null || !MSG_RESCUE.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String id)) {
            return null;
        }
        Club club = clubOf(game, id);
        for (EraProfile.Event e : era.events()) {
            for (EraProfile.ClubOp op : e.clubOps()) {
                if (club != null && id.equals(op.club())) {
                    return new Offer(club, price(club, op), e.effective());
                }
            }
        }
        return null;
    }

    /** @return true while the letter's rescue waits for an answer */
    public static boolean canAnswer(SaveGame game, Message letter) {
        return letter != null && MSG_RESCUE.equals(letter.getMessageType())
                && letter.getActionData() instanceof String id && PENDING.equals(stateOf(game, id));
    }

    /** @return {@link #RESCUED}, {@link #REFUSED} or {@link #FOLDED} once answered or settled; {@link #PENDING}; else null */
    public static String answerOf(SaveGame game, Message letter) {
        return letter != null && letter.getActionData() instanceof String id ? stateOf(game, id) : null;
    }

    /** Accept (books the price, the club lives) or refuse (his tenure ends as a dismissal does). */
    public static void answer(SaveGame game, EraProfile era, Message letter, boolean accept, ClubStaffManager staff) {
        if (!canAnswer(game, letter)) {
            return;
        }
        String id = (String) letter.getActionData();
        Offer offer = offerOf(game, era, letter);
        if (offer == null) {
            return;
        }
        LocalDateTime now = game.getGameDate() != null ? game.getGameDate() : LocalDateTime.now();
        if (accept) {
            int pence = offer.pounds().multiply(PENCE_A_POUND).setScale(0, RoundingMode.CEILING).intValue();
            Shortlists.book(offer.club(), pence, now);
            game.getWorld().put(KEY + id, RESCUED);
        } else {
            refuse(game, offer.club(), now, staff);
        }
        letter.setIsRead(true);
    }

    private static void refuse(SaveGame game, Club club, LocalDateTime now, ClubStaffManager staff) {
        game.getWorld().put(KEY + club.getDataId(), REFUSED);
        CommitteeManager.endTenure(game, club, now, staff); // the sacking's own path (job seeker, record)
    }

    // ------------------------------------------------------------------------------------------------ the fold

    /** The club ends: out of its leagues and fixtures, its men free, the news sent. Once. */
    static void fold(SaveGame game, EraProfile.Event e, Club club, LocalDate today, MessageManager messages) {
        game.getWorld().put(KEY + club.getDataId(), FOLDED);
        for (League league : new ArrayList<>(Leagues.all(game))) {
            if (Leagues.lists(league, club)) {
                Leagues.leave(league, club);
            }
            if (league.getEditions() != null) {
                league.getEditions().forEach(ed -> {
                    if (ed.getFinalStandings().isEmpty() && ed.getParticipantClubsIds().remove(club.getId())) {
                        ed.setParticipantClubs(ed.getParticipantClubsIds().size());
                    }
                });
            }
        }
        club.setCurrentLeague(null);
        LocalDateTime now = today.atStartOfDay();
        for (Player p : new ArrayList<>(club.getPlayers())) {
            Long pid = ContractManager.idOf(p);
            PlayerContract c = pid == null ? null : club.getContractForPlayer(pid);
            ContractManager.leave(game, club, p, c);
        }
        dropFixtures(game, club, now);
        vacateStaff(game, club);
        if (messages != null) {
            Message m = new Message();
            m.setCategory(MessageCategory.AUTHORITY);
            m.setMessageType(MSG_DISSOLVED);
            m.setPriority(MessagePriority.NORMAL);
            m.setActionData(club.getDataId());
            m.setTitle(text(e, TITLE));
            m.setPlainTextMessage(text(e, BODY));
            m.setMessageTime(now);
            m.setIsRead(false);
            m.setIsDeleted(false);
            messages.deliverMessage(m);
        }
    }

    /**
     * The dead club's secretary/manager and staff leave their posts (the way a departure does: post vacant, man out
     * of work and free for other clubs) and its open adverts lapse. The player is never touched here (a dismissal
     * already ended his tenure).
     */
    private static void vacateStaff(SaveGame game, Club club) {
        com.rndmodgames.futtoboru.data.Person owner = game.getOwner();
        for (Long professionId : new ArrayList<>(club.getStaff().keySet())) {
            Long holderId = club.getStaffId(professionId);
            if (holderId == null || owner != null && holderId.equals(owner.getId())) {
                continue;
            }
            club.setStaffId(professionId, null);
            for (com.rndmodgames.futtoboru.data.Person p : game.getAllPersons()) {
                if (p != null && holderId.equals(p.getId()) && club.getId() != null
                        && club.getId().equals(p.getCurrentClubId())) {
                    p.setCurrentClubId(null);
                }
            }
        }
        for (com.rndmodgames.futtoboru.data.jobs.JobOpening job : game.getActiveJobOpenings()) {
            if (job != null && club.getId() != null && club.getId().equals(job.getClubId())
                    && job.getStatus() == com.rndmodgames.futtoboru.data.jobs.JobStatus.OPEN) {
                job.setStatus(com.rndmodgames.futtoboru.data.jobs.JobStatus.EXPIRED);
            }
        }
    }

    /** Every match still to play against the dead club is dropped from both lists (the others play one fewer pair). */
    private static void dropFixtures(SaveGame game, Club club, LocalDateTime now) {
        Long id = club.getId();
        for (Club c : game.getAllClubs()) {
            if (c != null) {
                List<Match> keep = new ArrayList<>(c.getScheduledMatches());
                keep.removeIf(m -> m != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && (id.equals(m.getHomeClubId()) || id.equals(m.getAwayClubId())));
                if (keep.size() != c.getScheduledMatches().size()) {
                    c.setScheduledMatches(keep);
                }
            }
        }
        club.setScheduledMatches(new ArrayList<>());
    }

    /** A season generated after the fold must not seat the dead club again (roll calls may name it from old tables). */
    public static void purge(SaveGame game, League league) {
        if (game == null || league == null || league.getLeagueClubs() == null) {
            return;
        }
        league.getLeagueClubs().removeIf(c -> c != null && dissolved(game, c));
    }
}
