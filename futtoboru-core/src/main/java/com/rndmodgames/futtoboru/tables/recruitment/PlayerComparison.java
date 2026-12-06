package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.morale.SpiritsWords;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.ConditionWords;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-01: what the club may show of one man in a "compare these two". Pure (no widgets): the club's judges' words
 * and stars as they see him (D46; a man of another club is judged from what was seen, our own man exactly), and the
 * things only a man's own club knows (wage, contract end, condition, spirits) as {@code null} = unknown for anyone
 * else's man. The dialog draws a null as "not known to us".
 */
public final class PlayerComparison {

    private PlayerComparison() {
    }

    /**
     * One man as the club may show him. Public facts (name, age, place) are always set; {@code wage}, {@code contract},
     * {@code condition} and {@code spirits} only for our own man; {@code words} and {@code stars} are the judges' view.
     */
    public record Side(Player man, String name, boolean own, String age, String position, String wage,
            String contract, String condition, String spirits, String words, PerceptionStars.Rating stars) {
    }

    /** @param random the game's seeded source (the same forks as the candidate card, so the words agree with it) */
    public static Side side(SaveGame save, RandomSource random, Player p, LocalDateTime today) {
        Person who = p.getPerson();
        boolean own = Perception.isOwn(save, p);
        Perception.Report report = Perception.report(save, p, random);
        boolean keeper = p.getPosition() == Position.GOALKEEPER;
        CandidateOpinions.Opinion opinion = CandidateOpinions.trainer(report, keeper);
        String words = CandidateSourcesText.trainerLine(opinion, report.consensus(), p);
        PerceptionStars.Rating stars = CandidateSourcesText.levelStars(CandidateOpinions.trainerRanges(report), keeper);
        String wage = null;
        String contract = null;
        String condition = null;
        String spirits = null;
        if (own) {
            Club club = save.getCurrentClub();
            PlayerContract k = club != null ? club.getContractForPlayer(p.getId()) : null;
            if (k != null && k.isAmateur()) {
                wage = LanguageModLoader.getValue("signing_kind_amateur");
            } else if (k != null && k.getWeeklyWage() != null) {
                wage = com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(k, k.getWeeklyWage());
            }
            if (k != null && !k.isAmateur() && k.getEndDate() != null) {
                contract = GameFormat.mediumDate(k.getEndDate().toLocalDate());
            }
            condition = LanguageModLoader.getValue(ConditionWords.of(p).key());
            spirits = LanguageModLoader.getValue(SpiritsWords.key(Spirits.of(p)));
        }
        String age = who != null && who.getBirthDate() != null ? PersonDisplay.ageText(who, today) : null;
        String place = LanguageModLoader.getValue(p.getPosition() != null ? p.getPosition().labelKey()
                : "position_unknown");
        return new Side(p, who != null ? CandidateSourcesText.name(who) : "", own, age, place, wage, contract,
                condition, spirits, words, stars);
    }
}
