package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.club.TopPost;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAFF-ANCHOR (modelled on TRF-16's {@code HistoricalAnchors}): {@code staff/anchors.json} (spec {@code staff_anchor})
 * holds dated real changes in a club's staff post (a manager or trainer who left, the man who took over). In a
 * <b>Historical</b> career, on its day, at an AI club: if the outgoing man still holds the post he leaves, and the
 * incoming man takes it (from his person record, or out of work). A post that is vacant, or held by a man the game made
 * (no data id, or a pack filler marked generated), is filled too; a post held by another sourced man is left alone (skipped with a log line), and so is an
 * incoming man who works elsewhere. <b>Living</b> and Sandbox careers ignore anchors. The player's own top post is never
 * touched; for another post of the player's club he gets a letter proposing the change, nothing is forced. An anchor
 * fires on its own day only.
 */
public final class StaffAnchors {

    public static final String MSG_TYPE = "STAFF_ANCHOR";

    /** One dated change: club, post (profession data id), the man who goes (data id, may be null), the man who comes. */
    public record Anchor(String id, LocalDate date, String club, String role, String outgoing, String incoming,
            String incomingName) {
    }

    /** Posts that are the club's committee president rather than a staff profession (the role names a data file may use). */
    private static final java.util.Set<String> CHAIRMAN_ROLES = java.util.Set.of("chairman", "president");

    private StaffAnchors() {
    }

    /** @return true when the post is the club's chairman/president (the committee's president, not a staff profession) */
    public static boolean isChairmanRole(String role) {
        return role != null && CHAIRMAN_ROLES.contains(role);
    }

    /** @return true when an anchor naming this post does something: a chairman post, or a known profession */
    public static boolean handles(String role) {
        if (isChairmanRole(role)) {
            return true;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Profession p = role == null || db == null ? null : db.getProfessionByDataId(role);
        return p != null;
    }

    /** The day's anchors, before the day's matches (a Historical career only). */
    public static void daily(SaveGame game, LocalDateTime now) {
        if (WorldOptions.worldMode(game) != WorldMode.HISTORICAL) {
            return;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            apply(game, read(data), now);
        }
    }

    /** {@link #daily} over a given list: Historical makes the day's anchors, Living and Sandbox drop them. */
    static void daily(SaveGame game, LocalDateTime now, List<Anchor> anchors, Function<String, Person> people) {
        if (WorldOptions.worldMode(game) == WorldMode.HISTORICAL) {
            apply(game, anchors, now, people);
        }
    }

    /** @return the anchors of the loaded data */
    public static List<Anchor> read(GameData data) {
        List<Anchor> out = new ArrayList<>();
        for (DataRecord r : data.records("staff_anchor", null)) {
            out.add(new Anchor(r.id(), LocalDate.parse(r.str("date")), r.str("club"), r.str("role"), r.str("outgoing"),
                    r.str("incoming"), r.str("incomingName")));
        }
        return out;
    }

    /** Makes each of {@code anchors} that falls on today's date (the mode is the caller's to check). */
    static void apply(SaveGame game, List<Anchor> anchors, LocalDateTime now) {
        apply(game, anchors, now, id -> DatabaseLoader.getInstance().getPersonByDataId(id));
    }

    static void apply(SaveGame game, List<Anchor> anchors, LocalDateTime now, Function<String, Person> people) {
        LocalDate today = now.toLocalDate();
        DatabaseLoader db = DatabaseLoader.getInstance();
        for (Anchor a : anchors) {
            if (!today.equals(a.date())) {
                continue;
            }
            Club club = club(game, a.club());
            if (isChairmanRole(a.role())) {
                chairman(game, club, a, people, now);
                continue;
            }
            Profession post = db.getProfessionByDataId(a.role());
            Person in = a.incoming() == null ? null : people.apply(a.incoming());
            String why = club == null ? "the club is not in this save"
                    : post == null || post.getId() == null ? "the post is unknown"
                    : in == null || in.getId() == null ? "the incoming man is not in the data" : null;
            if (why == null && club == game.getCurrentClub()) {
                if (!RoleTitles.isTopPost(post)) {
                    letter(game, club, a, in, now);
                }
                why = "the player's club is never forced";
            }
            Person holder = why == null ? holder(game, club, post) : null;
            if (why == null) {
                why = in.getId().equals(holder == null ? null : holder.getId()) ? "the man already holds the post"
                        : holder != null && !isOutgoing(holder, a) && !madeUp(holder)
                                ? "the post is held by another man"
                        : in.getCurrentClubId() != null && !club.getId().equals(in.getCurrentClubId())
                                && game.getAllPersons().contains(in) ? "the incoming man works elsewhere"
                        : null;
            }
            if (why != null) {
                Log.info(Log.ENGINE_JOBS, "StaffAnchors", "anchor " + a.id() + " skipped: " + why);
                continue;
            }
            if (holder != null) {
                club.setStaffId(post.getId(), null);
                if (club.getId().equals(holder.getCurrentClubId())) {
                    holder.setCurrentClubId(null);
                }
            }
            if (!game.getAllPersons().contains(in)) {
                game.getAllPersons().add(in);
            }
            in.setPrimaryProfession(post);
            in.setCurrentClubId(club.getId());
            in.setCurrentCountry(club.getCountry() != null ? club.getCountry() : in.getCurrentCountry());
            club.setStaffId(post.getId(), in.getId());
            TopPost.engaged(game, club, post, in);
            Log.info(Log.ENGINE_JOBS, "StaffAnchors", "anchor " + a.id() + ": " + club.getName() + " " + a.role() + " "
                    + (holder != null ? name(holder) : "(vacant)") + " to " + name(in));
            news(game, now, post, club, holder, in);
        }
    }

    /**
     * A chairman/president anchor: on its day the club's committee president becomes the incoming man (his person
     * record when the data has it, else the name on the anchor). The player's club too: a board changes its chairman
     * without the manager's say. Nothing else about the committee changes.
     */
    private static void chairman(SaveGame game, Club club, Anchor a, Function<String, Person> people, LocalDateTime now) {
        CommitteeMember president = club == null || club.getCommittee() == null ? null
                : club.getCommittee().member(CommitteeMember.PRESIDENT);
        Person in = a.incoming() == null ? null : people.apply(a.incoming());
        String first = in != null ? in.getName() : null;
        String last = in != null ? in.getLastname() : null;
        if (last == null && a.incomingName() != null) {
            String n = a.incomingName().trim();
            int cut = n.lastIndexOf(' ');
            first = cut < 0 ? null : n.substring(0, cut);
            last = cut < 0 ? n : n.substring(cut + 1);
        }
        String why = club == null ? "the club is not in this save"
                : president == null ? "the club has no committee president" : last == null ? "no incoming name" : null;
        if (why != null) {
            Log.info(Log.ENGINE_JOBS, "StaffAnchors", "anchor " + a.id() + " skipped: " + why);
            return;
        }
        String before = president.getFullName();
        president.setName(first);
        president.setLastname(last);
        if (in != null && in.getBirthDate() != null) {
            president.setBirthYear(in.getBirthDate().getYear());
        }
        Log.info(Log.ENGINE_JOBS, "StaffAnchors", "anchor " + a.id() + ": " + club.getName() + " " + a.role() + " "
                + before + " to " + president.getFullName());
        if (game.getCurrentClub() != null && club != game.getCurrentClub()) {
            add(game, now, LanguageModLoader.getValue("staff_anchor_title"), LanguageModLoader.format(
                    "staff_anchor_changed", club.getName(), LanguageModLoader.getValue("committee_role_president"),
                    before, president.getFullName()));
        }
    }

    private static boolean isOutgoing(Person holder, Anchor a) {
        return a.outgoing() != null && a.outgoing().equals(holder.getDataId());
    }

    /** a man the game made: no data id, or a pack record marked {@code generated} (a filler, not a real man) */
    private static boolean madeUp(Person p) {
        if (p.getDataId() == null) {
            return true;
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        DataRecord r = data == null ? null : data.get("person", p.getDataId());
        return r != null && Boolean.TRUE.equals(r.bool("generated", false));
    }

    private static Person holder(SaveGame game, Club club, Profession post) {
        Long id = club.getStaffId(post.getId());
        if (id == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static String name(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }

    /** A line in the player's inbox when a rival changes its post (no reply wanted). */
    private static void news(SaveGame game, LocalDateTime now, Profession post, Club club, Person out, Person in) {
        if (game.getCurrentClub() == null) {
            return;
        }
        String title = LanguageModLoader.getValue("staff_anchor_title");
        String body = out != null
                ? LanguageModLoader.format("staff_anchor_changed", club.getName(), post.getName(), name(out), name(in))
                : LanguageModLoader.format("staff_anchor_filled", club.getName(), post.getName(), name(in));
        add(game, now, title, body);
    }

    /** The player's club, a post that is not his own: a letter proposing the change; nothing is done to his books. */
    private static void letter(SaveGame game, Club club, Anchor a, Person in, LocalDateTime now) {
        Profession post = DatabaseLoader.getInstance().getProfessionByDataId(a.role());
        String who = in != null ? name(in) : a.incomingName() != null ? a.incomingName() : "";
        add(game, now, LanguageModLoader.getValue("staff_anchor_letter_title"),
                LanguageModLoader.format("staff_anchor_letter_body", club.getName(), post != null ? post.getName() : a.role(),
                        who, GameFormat.mediumDate(a.date())));
    }

    private static void add(SaveGame game, LocalDateTime now, String title, String body) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG_TYPE);
        m.setPriority(MessagePriority.LOW);
        m.setMessageTime(now);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }
}
