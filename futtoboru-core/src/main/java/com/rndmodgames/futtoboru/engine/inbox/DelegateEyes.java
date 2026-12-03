package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DEL-01a (docs/design/INBOX_DELEGATION.md §5 "Confidence = the delegate's own precision"): how <b>one</b> delegate
 * sees a man of his own club and the club's eleven, through his own {@code StaffJudgement}. Each attribute is read with
 * {@link Perception#perceive} on the existing per-observer forks ({@code perceive:<observer>:<man>:<attr>}): no new
 * stream, no new draw (D46). A shrewd man's error is small, a poor one's large, so a poor delegate can misjudge a man
 * and pick the wrong answer. The truth beside it ({@link #trueQuality}) is what the game itself knows, for the AI
 * clubs' answers and for tests.
 */
public final class DelegateEyes {

    /** men counted in a side's strength (the eleven) */
    static final int ELEVEN = 11;

    private DelegateEyes() {
    }

    /**
     * @param ownMinutes the least a man of the club itself is seen by anyone of its office (he is at the ground every
     *                   week; placeholder minutes from {@code inbox/delegation.json})
     * @return the delegate's range on the man's ability (the mean bounds of the ability attributes), unseen when he
     *         has never seen him
     */
    public static Range manQuality(SaveGame game, Club club, Observer delegate, Player p, RandomSource root,
            ClubJudges judges, float ownMinutes) {
        if (p == null || delegate == null || delegate.judgement() == null || root == null) {
            return Perception.UNSEEN;
        }
        float minutes = judges != null ? judges.minutes(delegate, p) : 0f;
        if (isOwn(club, p)) {
            minutes = Math.max(minutes, ownMinutes);
        }
        Person person = p.getPerson();
        boolean scot = person != null && person.getCountry() != null
                && Perception.SCOTLAND.equals(person.getCountry().getDataId());
        String region = game != null ? Perception.regionOfPlayer(game, p) : null;
        List<String> network = delegate.judgement().getNetwork();
        boolean local = region != null && network != null && !network.isEmpty() && region.equals(network.get(0));
        List<String> ids = Perception.isKeeper(p) ? ClubJudges.KEEPER : ClubJudges.OUTFIELD;
        double lo = 0;
        double hi = 0;
        double centre = 0;
        int n = 0;
        for (Attr a : Perception.ATTRIBUTES) {
            if (!ids.contains(a.id())) {
                continue;
            }
            Range r = Perception.perceive(root, delegate, p, a, minutes, local, scot);
            if (r != null && r.seen()) {
                lo += r.lo();
                hi += r.hi();
                centre += r.centre();
                n++;
            }
        }
        if (n == 0) {
            return Perception.UNSEEN;
        }
        float l = (float) (lo / n);
        float h = (float) (hi / n);
        return Perception.seen(l, h, (float) (centre / n));
    }

    /** @return the man's true ability on the attribute scale (the mean of his ability attributes), what the game knows */
    public static float trueQuality(Player p) {
        if (p == null) {
            return Perception.MIN;
        }
        List<String> ids = Perception.isKeeper(p) ? ClubJudges.KEEPER : ClubJudges.OUTFIELD;
        double sum = 0;
        int n = 0;
        for (Attr a : Perception.ATTRIBUTES) {
            Float v = ids.contains(a.id()) ? a.of(p) : null;
            if (v != null) {
                sum += v;
                n++;
            }
        }
        return n == 0 ? Perception.MIN : (float) (sum / n);
    }

    /** @return the club's true squad mean quality (all its men), the yardstick of "a first-team man" */
    public static float squadMean(Club club) {
        if (club == null || club.getPlayers() == null || club.getPlayers().isEmpty()) {
            return (Perception.MIN + Perception.MAX) / 2f;
        }
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                sum += trueQuality(p);
                n++;
            }
        }
        return n == 0 ? (Perception.MIN + Perception.MAX) / 2f : (float) (sum / n);
    }

    /** @return the club's best eleven by true quality (the side the supporters judge), best first */
    public static List<Player> eleven(Club club) {
        List<Player> men = new ArrayList<>();
        if (club == null || club.getPlayers() == null) {
            return men;
        }
        for (Player p : club.getPlayers()) {
            if (p != null) {
                men.add(p);
            }
        }
        men.sort(Comparator.comparingDouble((Player p) -> -trueQuality(p))
                .thenComparing(p -> p.getId() == null ? Long.MAX_VALUE : p.getId()));
        return men.size() > ELEVEN ? new ArrayList<>(men.subList(0, ELEVEN)) : men;
    }

    /** @return the true strength of the club's eleven (mean quality) */
    public static float trueSideStrength(Club club) {
        List<Player> xi = eleven(club);
        if (xi.isEmpty()) {
            return (Perception.MIN + Perception.MAX) / 2f;
        }
        double sum = 0;
        for (Player p : xi) {
            sum += trueQuality(p);
        }
        return (float) (sum / xi.size());
    }

    /** @return the mean true strength of every club's eleven (the League's yardstick; public knowledge, the table) */
    public static float leagueStrength(SaveGame game) {
        double sum = 0;
        int n = 0;
        if (game != null && game.getAllClubs() != null) {
            for (Club c : ContractManager.uniqueClubs(game)) {
                if (c != null && c.getPlayers() != null && c.getPlayers().size() >= ELEVEN) {
                    sum += trueSideStrength(c);
                    n++;
                }
            }
        }
        return n == 0 ? (Perception.MIN + Perception.MAX) / 2f : (float) (sum / n);
    }

    /**
     * @return the delegate's range on his club's eleven: the mean of his ranges on the same eleven men; the men he has
     *         never seen count at the middle of the scale with the whole scale as doubt
     */
    public static Range sideStrength(SaveGame game, Club club, Observer delegate, RandomSource root,
            ClubJudges judges, float ownMinutes) {
        List<Player> xi = eleven(club);
        if (xi.isEmpty()) {
            return Perception.UNSEEN;
        }
        double lo = 0;
        double hi = 0;
        double centre = 0;
        for (Player p : xi) {
            Range r = manQuality(game, club, delegate, p, root, judges, ownMinutes);
            if (r == null || !r.seen()) {
                r = Perception.UNSEEN;
            }
            lo += r.lo();
            hi += r.hi();
            centre += r.centre();
        }
        int n = xi.size();
        float l = (float) (lo / n);
        float h = (float) (hi / n);
        return Perception.seen(l, h, (float) (centre / n));
    }

    /**
     * DEL-01b: the delegate's range on an applicant trainer's craft (the trainer's skill, {@code truth} on the 3..23
     * judgement scale), read from his letter and an interview of {@code minutes}: his physical eye judges it
     * ({@link Perception#sigma}), his fixed error on that man from its own fork
     * ({@code perceive-staff:<observer>:<person>}, a new stream that moves no other draw).
     */
    public static Range trainerSkill(RandomSource root, Observer delegate, Person man, float truth, float minutes) {
        if (man == null || man.getId() == null || delegate == null || delegate.judgement() == null || root == null) {
            return Perception.UNSEEN;
        }
        double sigma = Perception.sigma(delegate.judgement().getPhysical(), Perception.Group.PHYSICAL, false, minutes);
        RandomSource r = root.fork("perceive-staff:" + delegate.key() + ":" + man.getId());
        double z = (r.nextDouble() + r.nextDouble() + r.nextDouble() - 1.5) / 1.5;
        return Perception.range(truth, sigma, z, 0);
    }

    private static boolean isOwn(Club club, Player p) {
        if (club == null || club.getPlayers() == null) {
            return false;
        }
        for (Player q : club.getPlayers()) {
            if (q == p || (q != null && q.getId() != null && q.getId().equals(p.getId()))) {
                return true;
            }
        }
        return false;
    }
}
