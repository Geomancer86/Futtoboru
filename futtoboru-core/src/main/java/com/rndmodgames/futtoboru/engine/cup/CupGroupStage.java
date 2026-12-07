package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupStructure.Stage;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SLC-65 (C2-12b, D76 track A): a cup's groups stage in a career, on top of the {@link CupGroups} library. On the
 * cup's first draw day the entrants are drawn into sections (the stage's draw: the Scottish League Cup's by level);
 * every section match is a real cup match ({@link Match#CUP_MATCH}, no round, bracket path {@code G<section>M<n>}) in
 * both clubs' fixtures, dated on the cup's {@code groupDays}, played by the instant result as any match, the player's
 * and the AI clubs' alike. A recorded section match updates its section's table ({@link #record}); it never goes
 * through the knockout's winner path and is never replayed. When every section match is played the section winners
 * ({@link #qualifiers}) are drawn into the knockout the calendar already dates (AuthorityManager), the clubs over the
 * quarter-final places through the bracket's first round (the 1965-66 supplementary round). A cup with no groups stage,
 * and every legacy save, never reach this class.
 */
public final class CupGroupStage {

    private static final Pattern PATH = Pattern.compile("G\\d+M\\d+");

    private CupGroupStage() {
    }

    /** The groups stage of the edition's season, or null (a knockout cup, a legacy save, an edition not opened). */
    public static Stage stageOf(SaveGame game, Competition cup, CompetitionEdition edition) {
        CupStructure s = structureOf(game, cup, edition);
        return s != null ? s.groupsStage() : null;
    }

    /** The edition's structure (a data edition too: its sections are drawn by the rule, not read from the data). */
    static CupStructure structureOf(SaveGame game, Competition cup, CompetitionEdition edition) {
        if (TieRules.legacySave(game) || cup == null || cup.getDataId() == null || edition == null
                || edition.getStartDate() == null) {
            return null;
        }
        return CupStructure.at(NationalCups.seasonOf(cup, edition.getStartDate().toLocalDate()), cup.getDataId());
    }

    /** True for a section match of a groups stage. */
    public static boolean isSectionMatch(Match m) {
        return m != null && m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH && m.getRound() == null
                && m.getBracketPath() != null && PATH.matcher(m.getBracketPath()).matches();
    }

    /**
     * Draws the sections and makes their matches, each in both clubs' fixtures. The section's matchdays go on the
     * calendar's group days in order (a matchday past the last group day: a week after the one before, placeholder).
     *
     * @return the section matches made (empty when the edition has no entrants or is drawn already)
     */
    public static List<Match> drawSections(SaveGame game, Competition cup, CompetitionEdition edition, Stage stage,
            List<LocalDate> groupDays, RandomSource rng) {
        List<Match> made = new ArrayList<>();
        if (stage == null || !edition.getSections().isEmpty() || edition.getParticipantClubsIds().size() < 2) {
            return made;
        }
        CupStructure structure = structureOf(game, cup, edition);
        List<CupSection> sections = CupGroups.draw(stage, edition.getParticipantClubsIds(),
                structure != null ? id -> structure.strength(game, id) : null,
                rng != null ? rng.fork(CupGroups.DRAW_STREAM) : null);
        edition.setSections(sections);
        for (CupSection section : sections) {
            int n = 1;
            List<List<long[]>> days = CupGroups.matchdays(section);
            for (int d = 0; d < days.size(); d++) {
                LocalDate day = dayOf(groupDays, d, edition);
                for (long[] f : days.get(d)) {
                    Match m = new Match();
                    m.setId(game.getIdAllocator().nextId());
                    m.setHomeClubId(f[0]);
                    m.setAwayClubId(f[1]);
                    m.setCompetitionId(cup.getId());
                    m.setCompetitionEditionId(edition.getId());
                    m.setMatchType(Match.CUP_MATCH);
                    m.setBracketPosition(n);
                    m.setBracketPath("G" + section.getNumber() + "M" + n++);
                    m.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
                    m.setIsProposed(false);
                    m.setIsAccepted(true);
                    m.setIsPlayed(false);
                    made.add(m);
                }
            }
        }
        CupClashes.resolve(game, made); // a League day gives way (the League keeps the group days free already)
        for (Match m : made) {
            for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                Club c = game.getClubById(id);
                if (c != null) {
                    if (c.getScheduledMatches() == null) {
                        c.setScheduledMatches(new ArrayList<>());
                    }
                    c.getScheduledMatches().add(m);
                }
            }
        }
        Log.info(Log.ENGINE_CUP, "CupGroupStage", edition.getName() + ": " + sections.size() + " sections, "
                + made.size() + " section matches");
        return made;
    }

    private static LocalDate dayOf(List<LocalDate> groupDays, int d, CompetitionEdition edition) {
        if (groupDays != null && d < groupDays.size()) {
            return groupDays.get(d);
        }
        LocalDate last = groupDays != null && !groupDays.isEmpty() ? groupDays.get(groupDays.size() - 1)
                : edition.getStartDate().toLocalDate();
        return last.plusWeeks(d - (groupDays != null ? groupDays.size() : 0) + 1L);
    }

    /** The section a club is in, or null. */
    public static CupSection sectionOf(CompetitionEdition edition, Long clubId) {
        for (CupSection s : edition.getSections()) {
            if (s.getClubIds().contains(clubId)) {
                return s;
            }
        }
        return null;
    }

    /**
     * A played section match: its section's table again from every played match of the section (points and order of
     * the stage). Recording the same match twice changes nothing.
     */
    public static void record(SaveGame game, Competition cup, CompetitionEdition edition, Match match) {
        CupSection section = edition != null ? sectionOf(edition, match.getHomeClubId()) : null;
        if (section == null) {
            Log.warn(Log.ENGINE_CUP, "CupGroupStage", "No section for the match " + match.getBracketPath());
            return;
        }
        Stage stage = stageOf(game, cup, edition);
        Map<Long, CupGroups.Result> results = new LinkedHashMap<>();
        for (Match m : sectionMatches(game, edition, section)) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                results.put(m.getId(), new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(),
                        m.getAwayGoals()));
            }
        }
        if (Boolean.TRUE.equals(match.getIsPlayed()) && match.getHomeGoals() != null && match.getAwayGoals() != null) {
            results.put(match.getId(), new CupGroups.Result(match.getHomeClubId(), match.getAwayClubId(),
                    match.getHomeGoals(), match.getAwayGoals()));
        }
        int[] points = stage != null ? CupGroups.pointsOf(stage, null) : CupGroups.DEFAULT_POINTS;
        section.setRows(CupGroups.table(section.getClubIds(), new ArrayList<>(results.values()), points,
                stage != null ? CupGroups.orderOf(stage, null) : CupGroups.DEFAULT_ORDER, id -> {
                    Club c = game.getClubById(id);
                    return c != null ? c.getName() : null;
                }));
    }

    /** The section's matches in its clubs' fixtures and results (each once). */
    static List<Match> sectionMatches(SaveGame game, CompetitionEdition edition, CupSection section) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Long id : section.getClubIds()) {
            Club c = game.getClubById(id);
            if (c == null) {
                continue;
            }
            for (List<Match> list : Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null && edition.getId().equals(m.getCompetitionEditionId())
                            && isSectionMatch(m)) {
                        out.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    /** True when the edition has sections and every section match is played (its table counts them all). */
    public static boolean complete(CompetitionEdition edition) {
        if (edition == null || edition.getSections().isEmpty()) {
            return false;
        }
        for (CupSection s : edition.getSections()) {
            int played = 0;
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : s.getRows()) {
                played += r.getPlayed() != null ? r.getPlayed() : 0;
            }
            if (played != 2 * CupGroups.fixtures(s).size()) {
                return false;
            }
        }
        return true;
    }

    /** The clubs that go on: each section's first {@code qualify}, winners in section order first. */
    public static List<Long> qualifiers(CompetitionEdition edition) {
        int qualify = 1;
        for (CupSection s : edition.getSections()) {
            qualify = Math.max(qualify, s.getQualify());
        }
        return CupGroups.qualifiers(edition.getSections(), qualify);
    }
}
