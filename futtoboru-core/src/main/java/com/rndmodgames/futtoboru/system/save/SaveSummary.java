package com.rndmodgames.futtoboru.system.save;

import java.io.File;
import java.time.LocalDateTime;

/**
 * One row of the load list: the file and the summary fields written at the top of a save (P2-5). A file that is
 * not a loadable v1 save still gets a row ({@link #isLoadable()} false) so the player sees why.
 */
public class SaveSummary {

    private final File file;
    private final Integer saveVersion;
    private final String name;
    private final String manager;
    private final String club;
    private final LocalDateTime gameDate;
    private final LocalDateTime savedAt;
    private final LoadResult.Status status;
    private final String clubDataId;
    private final Long managerId;
    private final String managerDataId;
    private final Integer position;
    private final Integer leagueSize;
    private final String season;
    /** U-20c: the version of the game that wrote it ("gameVersion" in the save), null when unknown */
    private final String gameVersion;
    /** POLISH-01: the world seed and whether it was typed ({@link #withSeed}; optional, null in old saves) */
    private Long seed;
    private boolean seedTyped;
    private Integer played;
    /** DIFF-03: the difficulty id ({@code easy}, {@code hard}, {@code custom}; null = Normal) and whether it was lowered */
    private String difficulty;
    private boolean madeEasier;
    /** W-11: "Sandbox: the penalty kick from 1888" when the career is a Sandbox one, else null */
    private String sandboxTag;
    private boolean finished;
    /** UXP-25: the player's post in the era's words ("Secretary", "Manager"); null in a save written before it */
    private String role;

    /** UXP-25: the role the header names (optional; an older save has none and shows none). */
    public SaveSummary withRole(String role) {
        this.role = role == null || role.isBlank() ? null : role;
        return this;
    }

    /** @return the player's post in the era's words, or null when the save does not say */
    public String getRole() {
        return role;
    }

    /** SUCC-09: the career was ended by the player: the Load screen lists the save as finished */
    public SaveSummary withFinished(boolean finished) {
        this.finished = finished;
        return this;
    }

    public boolean isFinished() {
        return finished;
    }

    /** W-11: the Sandbox label of the save, from its world options (null outside Sandbox). */
    public SaveSummary withSandboxTag(String tag) {
        this.sandboxTag = tag;
        return this;
    }

    public String getSandboxTag() {
        return sandboxTag;
    }

    /** DIFF-03: the difficulty of the save from its world options (null id = Normal). */
    public SaveSummary withDifficulty(String difficulty, boolean madeEasier) {
        this.difficulty = difficulty;
        this.madeEasier = madeEasier;
        return this;
    }

    /** DIFF-04: the game-aid pick entries (comma separated) of a Custom save, null for none */
    private String rpgPicks;

    public SaveSummary withRpgPicks(String rpgPicks) {
        this.rpgPicks = rpgPicks == null || rpgPicks.isBlank() ? null : rpgPicks;
        return this;
    }

    public String getRpgPicks() {
        return rpgPicks;
    }

    /** DIFF-03: the difficulty id kept in the save, or null for Normal (and every older save) */
    public String getDifficulty() {
        return difficulty;
    }

    /** DIFF-03: true when the career began on a harder level and was lowered since */
    public boolean isMadeEasier() {
        return madeEasier;
    }

    public SaveSummary(File file, Integer saveVersion, String name, String manager, String club,
            LocalDateTime gameDate, LocalDateTime savedAt, LoadResult.Status status) {
        this(file, saveVersion, name, manager, club, gameDate, savedAt, status, null, null, null, null, null, null);
    }

    /** F-22: with the header fields (all optional; null in saves written before them). */
    public SaveSummary(File file, Integer saveVersion, String name, String manager, String club,
            LocalDateTime gameDate, LocalDateTime savedAt, LoadResult.Status status, Long managerId,
            String managerDataId, String clubDataId, Integer position, Integer leagueSize, String season) {
        this(file, saveVersion, name, manager, club, gameDate, savedAt, status, managerId, managerDataId, clubDataId,
                position, leagueSize, season, null);
    }

    /** F-22 header fields plus U-20c's game version (all optional). The one constructor the save list reads with. */
    public SaveSummary(File file, Integer saveVersion, String name, String manager, String club,
            LocalDateTime gameDate, LocalDateTime savedAt, LoadResult.Status status, Long managerId,
            String managerDataId, String clubDataId, Integer position, Integer leagueSize, String season,
            String gameVersion) {
        this.gameVersion = gameVersion;
        this.managerId = managerId;
        this.clubDataId = clubDataId;
        this.managerDataId = managerDataId;
        this.position = position;
        this.leagueSize = leagueSize;
        this.season = season;
        this.file = file;
        this.saveVersion = saveVersion;
        this.name = name;
        this.manager = manager;
        this.club = club;
        this.gameDate = gameDate;
        this.savedAt = savedAt;
        this.status = status;
    }

    public File getFile() {
        return file;
    }

    /** @return the save's format version, or null for a v0.4 save (no version) */
    public Integer getSaveVersion() {
        return saveVersion;
    }

    /** @return the name the player gave the save (the file name for old saves) */
    public String getName() {
        return name;
    }

    public String getManager() {
        return manager;
    }

    public String getClub() {
        return club;
    }

    public LocalDateTime getGameDate() {
        return gameDate;
    }

    /** @return when it was saved (the file's time for old saves) */
    public LocalDateTime getSavedAt() {
        return savedAt;
    }

    /** @return the manager's person id (portrait seed), or null when the save has no header for it */
    public Long getManagerId() {
        return managerId;
    }

    public String getManagerDataId() {
        return managerDataId;
    }

    /** @return the club's league position on the save day, or null */
    public Integer getPosition() {
        return position;
    }

    public Integer getLeagueSize() {
        return leagueSize;
    }

    /** @return the season label such as "1888-89", or null */
    public String getSeason() {
        return season;
    }

    /** @return the club's data id (kit lookup), or null */
    public String getClubDataId() {
        return clubDataId;
    }

    /** @return {@code OK} when it can be loaded, else why not */
    public LoadResult.Status getStatus() {
        return status;
    }

    /** @return the version of the game that wrote the save, or null (an old save, a damaged file) */
    public String getGameVersion() {
        return gameVersion;
    }

    /** POLISH-01: the world seed ({@code null} when the header has none) and whether it was typed at New Career. */
    /** QOL2-U3: the League matches the club had played on the save day (null in older saves). */
    public SaveSummary withPlayed(Integer played) {
        this.played = played;
        return this;
    }

    /** QOL2-U3: the League matches played on the save day, or null when the save does not say */
    public Integer getPlayed() {
        return played;
    }

    public SaveSummary withSeed(Long seed, boolean typed) {
        this.seed = seed;
        this.seedTyped = seed != null && typed;
        return this;
    }

    /** @return the world seed, or null (old or damaged save) */
    public Long getSeed() {
        return seed;
    }

    /** @return true when the world seed was typed by hand at New Career */
    public boolean isSeedTyped() {
        return seedTyped;
    }

    public boolean isLoadable() {
        return status == LoadResult.Status.OK;
    }

    /** @return true for the rotating autosave slot (U-06; its name is the localized "Autosave" label) */
    public boolean isAutosave() {
        return com.rndmodgames.futtoboru.system.SaveLoadSystem.isAutosave(file);
    }

    @Override
    public String toString() {
        return name + " (" + file.getName() + ")";
    }
}
