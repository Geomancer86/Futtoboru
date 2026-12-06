package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.RungHandover;
import com.rndmodgames.futtoboru.engine.inbox.DelegationCatalog;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-07 (D73, docs/design/MANAGER_CAREER.md §6.1-2): the handover letter. When a club's latched rung
 * ({@link TopPost#latch}) rises above the rung its top post last held ({@link RungHandover}), the committee writes to
 * the player at his own club offering the new post, its powers in words and a reply-by day:
 * <ul>
 * <li><b>Accept</b> (the default; an unanswered letter is taken as accepted at its reply-by day): he takes the new
 * title ({@link Person#getContractTitle}); its powers are the rung's ({@link ClubPowers}). On the {@code manager} rung
 * the club engages a secretary (an AI man) who keeps the paperwork desks ({@link #PAPER_DESKS}): standing desk
 * policies name him, so those letters leave the player's desk.</li>
 * <li><b>Refuse</b>: he keeps his title; the club appoints a man to the new post over him, and the desks of the powers
 * he declined ({@link #FOOTBALL_DESKS}) move to that man. MGR-07b: that man holds the club's {@code manager} post, so
 * he is the club's top post ({@link StaffRoles#topPostOf}) and every power of the post is his (the team sheet, the
 * retained list, the staff), not the player's. A later step at the club is that man's.</li>
 * </ul>
 * An AI club's top post steps the same way (D31) by a seeded answer of its own fork: accepting takes the title (and a
 * secretary beside him on the {@code manager} rung); refusing, a new man takes the post and the old one stays beside
 * him. No letter where nothing changes: the record starts at the rung a club holds on its first day, so a 1888 club
 * below its rung date writes nothing and no seeded stream moves until a club crosses a rung (the forks are of a fresh
 * root of the game's seed).
 */
public final class Handover {

    /** the letter's message type */
    public static final String MSG_LETTER = "RUNG_HANDOVER";

    public static final String NONE = "none";
    public static final String PENDING = "pending";
    public static final String ACCEPT = "accept";
    public static final String REFUSE = "refuse";

    /** placeholder (D30): days the player has to answer the letter */
    public static final int REPLY_DAYS = 14;
    /** placeholder (D30): the chance an AI club's top post accepts the new post */
    static final double AI_ACCEPT_CHANCE = 0.85;

    /** the paperwork desks (registrations, fixtures, travel) a manager's secretary keeps (delegation rule ids) */
    public static final List<String> PAPER_DESKS = Collections.unmodifiableList(
            List.of("friendly-invitation", "fa-council", "committee-question", "tabled-motion"));
    /** the football desks that move to the man appointed over a secretary who refused (delegation rule ids) */
    public static final List<String> FOOTBALL_DESKS = Collections.unmodifiableList(
            List.of("recruitment", "contracts", "discipline", "player-unrest", "trainer-applicants"));

    /** the prefix of a power's words (MGR-05's "Who decides" keys) */
    private static final String POWER_KEY = "who_power_";

    private Handover() {
    }

    /**
     * The day step, after the latch (StaffRoles' daily posts): a club seen for the first time records its rung; a club
     * whose rung rose writes its letter (the player's club) or steps (an AI club); a letter past its reply-by day is
     * taken as accepted.
     *
     * @return how many clubs stepped or were written to today
     */
    public static int step(SaveGame game) {
        if (game == null || game.getAllClubs() == null || game.getGameDate() == null) {
            return 0;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        int stepped = 0;
        for (Club club : new ArrayList<>(game.getAllClubs())) {
            if (club == null || club.getId() == null || club.getRung() == null) {
                continue;
            }
            RungHandover h = club.getHandover();
            if (h == null) {
                club.setHandover(new RungHandover(club.getRung(), NONE));
                continue;
            }
            seatOver(game, club, h);
            if (PENDING.equals(h.getAnswer()) && h.getReplyBy() != null && today.toEpochDay() > h.getReplyBy()) {
                settle(game, club, true); // the default: accept
            }
            if (TopPost.rank(club.getRung()) > TopPost.rank(h.getRung())) {
                crossed(game, club, club.getRung());
                stepped++;
            }
        }
        return stepped;
    }

    /**
     * MGR-07b: a save made by MGR-07 kept the man appointed over a player who refused on the record alone: he takes the
     * club's manager post (when empty), as a refusal now gives it, so the top post and its powers are his.
     */
    static void seatOver(SaveGame game, Club club, RungHandover h) {
        if (!REFUSE.equals(h.getAnswer()) || h.getAppointedId() == null || club != game.getCurrentClub()) {
            return;
        }
        Profession manager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
        Person over = personById(game, h.getAppointedId());
        if (manager == null || manager.getId() == null || over == null || club.getStaffId(manager.getId()) != null
                || over == game.getOwner() || !club.getId().equals(over.getCurrentClubId())
                || over.getPrimaryProfession() == null || !over.getPrimaryProfession().is(Profession.MANAGER)) {
            return;
        }
        club.setStaffId(manager.getId(), over.getId());
    }

    /** The club's top post is offered the rung it has reached. */
    static void crossed(SaveGame game, Club club, String rung) {
        RungHandover h = club.getHandover();
        if (PENDING.equals(h.getAnswer())) {
            settle(game, club, true); // a second step before the answer: the first is taken as accepted
        }
        boolean mine = club == game.getCurrentClub() && game.getOwner() != null;
        // MGR-07b: once the man appointed over him has gone, the next step is offered to the player again
        if (mine && (!REFUSE.equals(h.getAnswer()) || StaffRoles.appointedOver(game, club) == null)) {
            write(game, club, h, rung);
            return;
        }
        if (mine) {
            // he refused before: the man appointed over him steps up, the player stays as he is
            Person over = personById(game, h.getAppointedId());
            if (over != null) {
                over.setContractTitle(rung);
            }
            h.setRung(rung);
            return;
        }
        aiStep(game, club, h, rung);
    }

    /** The committee's letter to the player. */
    private static void write(SaveGame game, Club club, RungHandover h, String rung) {
        LocalDateTime now = game.getGameDate();
        LocalDate replyBy = now.toLocalDate().plusDays(REPLY_DAYS);
        String post = RoleTitles.shown(game, club);
        String current = titleOf(h.getRung());
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG_LETTER);
        m.setPriority(MessagePriority.URGENT);
        m.setActionData(club.getId());
        m.setMessageTime(now);
        m.setTitle(LanguageModLoader.format("handover_letter_title", club.getName(), post));
        String extra = ClubRoles.isManager(rung) ? "\n\n" + LanguageModLoader.getValue("handover_letter_secretary")
                : "";
        m.setPlainTextMessage(LanguageModLoader.format("handover_letter_body", club.getName(), post,
                powersInWords(game, club), current, FriendlyArranger.formatDate(replyBy.atStartOfDay())) + extra);
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, replyBy);
        game.getAllMessages().add(m);
        h.setRung(rung);
        h.setAnswer(PENDING);
        h.setLetterId(m.getId());
        h.setReplyBy(replyBy.toEpochDay());
        Log.info(Log.ENGINE_JOBS, "Handover", club.getName() + " offers the player the post of " + rung);
    }

    /**
     * The player answers the letter.
     *
     * @return true when the answer was taken (the letter was waiting)
     */
    public static boolean answer(SaveGame game, Message letter, boolean accept) {
        Club club = clubOf(game, letter);
        if (club == null || !canAnswer(game, letter)) {
            return false;
        }
        settle(game, club, accept);
        letter.setIsRead(true);
        return true;
    }

    /** Settles the club's pending step at the player's club. */
    static void settle(SaveGame game, Club club, boolean accept) {
        RungHandover h = club.getHandover();
        if (h == null || !PENDING.equals(h.getAnswer())) {
            return;
        }
        String rung = h.getRung();
        Person owner = game.getOwner();
        if (accept) {
            h.setAnswer(ACCEPT);
            if (owner != null) {
                owner.setContractTitle(rung);
            }
            if (ClubRoles.isManager(rung)) {
                Person secretary = appoint(game, club, rung, "secretary", null);
                h.setAppointedId(secretary.getId());
                moveDesks(game, club, secretary, PAPER_DESKS);
            }
        } else {
            h.setAnswer(REFUSE);
            Person over = appoint(game, club, rung, "over", rung);
            Profession manager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
            if (manager != null) {
                over.setPrimaryProfession(manager);
                if (manager.getId() != null) {
                    // MGR-07b: he holds the club's manager post, so the top post (and its powers) is his
                    club.setStaffId(manager.getId(), over.getId());
                }
            }
            h.setAppointedId(over.getId());
            moveDesks(game, club, over, FOOTBALL_DESKS);
        }
        Log.info(Log.ENGINE_JOBS, "Handover", club.getName() + ": the player " + h.getAnswer() + "s the " + rung);
    }

    /** An AI club's top post steps (D31): a seeded answer of its own fork. */
    static void aiStep(SaveGame game, Club club, RungHandover h, String rung) {
        Person top = StaffRoles.topPostOf(game, club);
        h.setRung(rung);
        if (top == null) {
            h.setAnswer(ACCEPT);
            return; // the empty post is filled by StaffRoles, its man takes the club's rung as his title
        }
        boolean accept = root(game).fork("mgr:handover:" + ClubRoles.key(club) + ":" + rung)
                .nextDouble() < AI_ACCEPT_CHANCE;
        if (accept) {
            h.setAnswer(ACCEPT);
            top.setContractTitle(rung);
            if (ClubRoles.isManager(rung) && personById(game, h.getAppointedId()) == null) {
                h.setAppointedId(appoint(game, club, rung, "secretary", null).getId());
            }
            return;
        }
        h.setAnswer(REFUSE);
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Person over = appoint(game, club, rung, "over", rung);
        if (secretary != null && secretary.getId() != null) {
            club.setStaffId(secretary.getId(), over.getId()); // the new man holds the top post; the old stays beside
        }
        h.setAppointedId(top.getId());
    }

    /** A man the club engages at the step, drawn from his own stream of a fresh root of the game's seed. */
    private static Person appoint(SaveGame game, Club club, String rung, String kind, String title) {
        Profession post = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Person man = StaffRoles.generate(game, club, post, game.getGameDate(), root(game),
                "staff:handover:" + kind + ":" + ClubRoles.key(club) + ":" + rung);
        man.setCurrentClubId(club.getId());
        man.setContractTitle(title);
        return man;
    }

    /** Standing desk policies of the club name the man for each desk (each replacing the desk's policy). */
    static void moveDesks(SaveGame game, Club club, Person man, List<String> desks) {
        Observers.Observer o = observerOf(man);
        if (o == null) {
            return;
        }
        for (String id : desks) {
            for (DataRecord rule : DelegationCatalog.rules()) {
                if (id.equals(DelegationCatalog.idOf(rule))) {
                    InboxDelegate.setPolicy(game, club, rule.str("scope"), rule.str("key"), o, game.getGameDate());
                }
            }
        }
    }

    /**
     * @return the man appointed at the club's last step as a desk delegate (a committee-side hand for the delegation
     *         catalog's roles), or null
     */
    public static Observers.Observer deskMan(SaveGame game, Club club) {
        RungHandover h = club != null ? club.getHandover() : null;
        if (h == null || h.getAppointedId() == null) {
            return null;
        }
        Person man = personById(game, h.getAppointedId());
        if (man == null || club.getId() == null || !club.getId().equals(man.getCurrentClubId())) {
            return null; // he has left the club: the policy falls back to its role
        }
        return observerOf(man);
    }

    private static Observers.Observer observerOf(Person man) {
        if (man == null || man.getId() == null || man.getJudgement() == null) {
            return null;
        }
        String name = ((man.getName() == null ? "" : man.getName()) + " "
                + (man.getLastname() == null ? "" : man.getLastname())).trim();
        return new Observers.Observer(Observers.personKey(man), Observers.COMMITTEE, name, man.getJudgement());
    }

    /** @return true while the letter is the club's waiting one */
    public static boolean canAnswer(SaveGame game, Message letter) {
        Club club = clubOf(game, letter);
        RungHandover h = club != null ? club.getHandover() : null;
        return h != null && PENDING.equals(h.getAnswer()) && letter.getId() != null
                && letter.getId().equals(h.getLetterId());
    }

    /** @return the answer to this letter ({@link #ACCEPT}/{@link #REFUSE}), or null while waiting or unknown */
    public static String answerOf(SaveGame game, Message letter) {
        Club club = clubOf(game, letter);
        RungHandover h = club != null ? club.getHandover() : null;
        if (h == null || letter.getId() == null || !letter.getId().equals(h.getLetterId())
                || PENDING.equals(h.getAnswer())) {
            return null;
        }
        return h.getAnswer();
    }

    /** @return true once the letter is answered (or no longer the club's waiting one) */
    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /** @return the club of a handover letter, or null for any other letter */
    public static Club clubOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_LETTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Long)) {
            return null;
        }
        return game.getClubById((Long) letter.getActionData());
    }

    /** @return the man appointed at the club's last step, or null */
    public static Person appointedOf(SaveGame game, Club club) {
        RungHandover h = club != null ? club.getHandover() : null;
        return h == null ? null : personById(game, h.getAppointedId());
    }

    /** @return the powers the top post holds at the club today, in words ("Picking the side; Tactics ...") */
    static String powersInWords(SaveGame game, Club club) {
        LocalDate today = game.getGameDate().toLocalDate();
        ClubRoles roles = RoleTitles.roles(game);
        StringBuilder sb = new StringBuilder();
        for (String power : ClubPowers.SHOWN) {
            if (ClubPowers.TOP_POST.equals(roles.holderOf(club, power, today))) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(LanguageModLoader.getValue(POWER_KEY + ClubPowers.keyPart(power)));
            }
        }
        return sb.length() == 0 ? LanguageModLoader.getValue("handover_powers_none") : sb.toString();
    }

    /** @return the post the top post held before the step, in words ("Secretary") */
    private static String titleOf(String held) {
        String rung = held != null ? held : ClubRoles.BASE;
        String generic = RoleTitles.ladder().rung(rung) != null ? RoleTitles.ladder().rung(rung).name() : null;
        return generic != null ? generic : LanguageModLoader.getValue("role_secretary_display");
    }

    private static RandomSource root(SaveGame game) {
        return RandomSource.seeded(game.getSeed() != null ? game.getSeed() : 0L);
    }

    private static Person personById(SaveGame game, Long id) {
        if (id == null || game.getAllPersons() == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
