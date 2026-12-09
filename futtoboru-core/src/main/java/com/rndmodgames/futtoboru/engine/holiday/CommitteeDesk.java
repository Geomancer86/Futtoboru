package com.rndmodgames.futtoboru.engine.holiday;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.AiRetainedList;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdvice;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.GroundCalls;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * S2-HOLIDAY: the committee at the secretary's desk while he is away. Each letter is answered by the rule the AI
 * clubs' secretaries use (the advice functions of each system, no levers, no new draws beyond the systems' own), and
 * the club is run by the AI paths: the sheet by the auto-pick ({@link TeamSheets#autoPick}), the week's training by
 * the AI template ({@link Training#aiTemplate}), the retained list by the voice the committee trusts
 * ({@link AiRetainedList#followsTrainer}), friendly offers by {@link FixtureOffers#aiAccepts}. The per-type answers
 * follow the test PlayerBot's inbox, without its seeded "levers".
 */
public final class CommitteeDesk {

    private final Futtoboru app;
    private final RandomSource dice;
    private final Set<Long> handled = new HashSet<>();
    private LocalDate lastTraining;

    public CommitteeDesk(Futtoboru app, RandomSource dice) {
        this.app = app;
        this.dice = dice;
    }

    private SaveGame game() {
        return app.getCurrentGame();
    }

    private FuttoboruGameEngine engine() {
        return app.getGameEngine();
    }

    private LocalDate today() {
        return game().getGameDate().toLocalDate();
    }

    private RandomSource dice(String what) {
        return dice.fork(what + ":" + today());
    }

    // ------------------------------------------------------------------------------------------------ letters

    /** The day's letters: each new one read and answered the way an AI secretary answers it. */
    public void answerLetters() {
        SaveGame g = game();
        com.rndmodgames.futtoboru.engine.messages.ReplyMarks.markRecruitmentLetters(g);
        for (Message m : new ArrayList<>(g.getAllMessages())) {
            if (m == null || m.getId() == null || Boolean.TRUE.equals(m.getIsDeleted())) {
                continue;
            }
            if (isDraw(m) && Boolean.TRUE.equals(m.getIsMandatory())) {
                continue; // openDraws clears it
            }
            if (!handled.add(m.getId())) {
                continue;
            }
            m.setIsRead(true);
            try {
                answer(g, m);
            } catch (RuntimeException e) {
                com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_GAME,
                        "CommitteeDesk", "letter " + m.getMessageType() + " not answered", e);
            }
        }
    }

    /** Marks the letters present now as seen (the ones before the holiday stay as the secretary left them). */
    public void skipExisting() {
        SaveGame g = game();
        if (g.getAllMessages() == null) {
            return;
        }
        for (Message m : g.getAllMessages()) {
            if (m != null && m.getId() != null && !com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(g, m,
                    today())) {
                handled.add(m.getId());
            }
        }
    }

    private void answer(SaveGame g, Message m) {
        Club club = g.getCurrentClub();
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        boolean awaiting = com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(g, m, today());
        if (type.equals(InjuryManager.MSG_INJURY)) {
            if (awaiting) {
                treat(g, m);
            }
            if (club != null) {
                pick(club);
            }
        } else if (type.equals(InjuryManager.MSG_FIT_AGAIN)) {
            if (club != null) {
                pick(club);
            }
        } else if (!awaiting) {
            return; // asks for nothing (or answered already): read
        } else if (type.equals(GroundCalls.MSG_CALL)) {
            // the AI clubs leave the ground to the referee: "ask the referee" is their call
            GroundCalls.answer(g, GroundCalls.ofLetter(g, m), GroundCalls.Answer.INSPECT, Futtoboru.randomOf(app),
                    g.getGameDate(), engine().getMessageManager()::deliverMessage);
        } else if (type.equals(com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.MSG_PETITION)) {
            Club of = com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.ofLetter(g, m);
            if (of != null && !com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.answered(g, m)) {
                com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.answer(g, of,
                        com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.advise(g, of), g.getGameDate(),
                        engine().getMessageManager());
            }
        } else if (type.equals(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_APPLICANTS)) {
            engageTrainer(g);
        } else if (type.equals(com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_CANVASS) && club != null) {
            com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.choose(g, club,
                    com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.TRAVEL, g.getGameDate());
            com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.choose(g, club,
                    com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.WRITE, g.getGameDate());
        } else if (type.equals(com.rndmodgames.futtoboru.engine.season.AnnualMeeting.MSG_MEETING)) {
            var record = com.rndmodgames.futtoboru.engine.season.AnnualMeeting.latestOf(g, club);
            if (record != null && !record.isDecided()) {
                com.rndmodgames.futtoboru.engine.season.AnnualMeeting.settle(app, record, List.of(1, 1, 1),
                        record.isReengaged());
            }
        } else if (type.equals(com.rndmodgames.futtoboru.engine.season.AllianceFounding.MSG_INVITATION)) {
            com.rndmodgames.futtoboru.engine.season.AllianceFounding.answer(g,
                    com.rndmodgames.futtoboru.data.LeagueFounding.JOIN);
        } else if (type.equals(com.rndmodgames.futtoboru.engine.recruitment.Poaching.MSG_APPROACH)) {
            answerApproach(g, m);
        } else if (type.equals(ContractManager.MESSAGE_SIGNING_PROPOSAL) && club != null) {
            // the committee signs the men it proposed that the club can afford (the contract delegate's rule)
            engine().getContractManager().answerProposal(
                    ContractManager.unaffordable(g, club, g.getProposedSignings(), today()), false);
        } else if (type.equals(com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.MSG_CASE)) {
            var c = com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.ofLetter(g, m);
            if (c != null && c.isOpen()) {
                com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.answer(g, c,
                        com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.advise(g, c, dice("discipline")),
                        g.getGameDate(), engine().getMessageManager());
            }
        } else if (type.equals(com.rndmodgames.futtoboru.engine.morale.UnrestRequests.MSG_REQUEST)) {
            var r = com.rndmodgames.futtoboru.engine.morale.UnrestRequests.ofLetter(g, m);
            if (r != null && r.isOpen()) {
                com.rndmodgames.futtoboru.engine.morale.UnrestRequests.settle(g, r, dice("unrest"), g.getGameDate(),
                        engine().getMessageManager());
            }
        } else if (type.equals(com.rndmodgames.futtoboru.engine.committee.TabledMotions.MSG_TABLED)) {
            // QOL-DESK: the committee sides with the room on its own motion (the AI secretaries' stance)
            Club of = com.rndmodgames.futtoboru.engine.committee.TabledMotions.ofLetter(g, m);
            var open = of != null && of.getCommittee() != null ? of.getCommittee().getTabledOpen() : null;
            if (open != null && !com.rndmodgames.futtoboru.engine.committee.TabledMotions.answered(g, m)) {
                com.rndmodgames.futtoboru.engine.committee.TabledMotions.resolve(g, of,
                        com.rndmodgames.futtoboru.engine.committee.TabledMotions.aiStance(of, open.getKind()),
                        g.getGameDate(), engine().getMessageManager());
            }
        } else if (type.equals(com.rndmodgames.futtoboru.engine.messages.PressLetters.MSG_REPORTER)) {
            // QOL-DESK: nobody speaks for the secretary to the paper: comment refused
            Club of = com.rndmodgames.futtoboru.engine.messages.PressLetters.ofLetter(g, m);
            com.rndmodgames.futtoboru.engine.messages.PressLetters.refuseComment(g, of, g.getGameDate(),
                    com.rndmodgames.futtoboru.engine.messages.PressRules.current(),
                    com.rndmodgames.futtoboru.engine.messages.PressRules.currentPress());
        } else if (type.equals(com.rndmodgames.futtoboru.engine.era.Committee.MSG_QUESTION)) {
            // QOL-DESK: the League committee's question gets the middle answer
            var asked = com.rndmodgames.futtoboru.engine.era.Committee.ofLetter(g, m);
            var mid = asked != null ? com.rndmodgames.futtoboru.engine.era.Committee.middle(asked.question()) : null;
            if (mid != null) {
                com.rndmodgames.futtoboru.engine.era.Committee.answer(g, asked.season(), asked.question().id(),
                        mid.id());
            }
        } else if (type.equals(FriendlyArranger.MESSAGE_INVITATION) && m.getActionData() instanceof Number) {
            answerFixtureOffer(g, club, ((Number) m.getActionData()).longValue());
        }
        // anything else (recruitment offers, news) is left to lapse: the committee signs nobody off a letter
    }

    private void treat(SaveGame g, Message m) {
        for (com.rndmodgames.futtoboru.data.Treatment t : Treatments.ofLetter(g, m)) {
            if (t != null && t.isOpen()) {
                Treatments.choose(g, t, Treatments.advise(g, t, today()).option(), g.getGameDate(), true,
                        engine().getMessageManager());
            }
        }
    }

    private void engageTrainer(SaveGame g) {
        Club club = g.getCurrentClub();
        var s = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.searchOf(g, club);
        if (s == null || !s.isApplicantsIn() || s.getEngaged() != null) {
            return;
        }
        for (Long id : new ArrayList<>(s.getApplicants())) {
            var out = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.engage(g, club, id, g.getGameDate());
            if (out.result() == com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.Result.ENGAGED) {
                return;
            }
        }
    }

    /** A man in the standing side is countered once, any other let go. */
    private void answerApproach(SaveGame g, Message m) {
        Club club = g.getCurrentClub();
        var a = com.rndmodgames.futtoboru.engine.recruitment.Poaching.ofLetter(g, m.getId());
        if (club == null || a == null || !a.isOpen()) {
            return;
        }
        if (TeamSheets.standing(club).isSelected(a.getPlayer()) && a.getCounterPence() == null) {
            com.rndmodgames.futtoboru.engine.recruitment.Poaching.counter(g, a, a.getOfferedPence() + 2 * 12,
                    g.getGameDate());
        } else {
            com.rndmodgames.futtoboru.engine.recruitment.Poaching.letGo(a);
        }
    }

    private void answerFixtureOffer(SaveGame g, Club club, long matchId) {
        FriendlyArranger arranger = new FriendlyArranger(app);
        if (!arranger.isOpenInvitation(matchId) || FixtureOffers.counterPending(g, matchId)) {
            return;
        }
        Match match = null;
        if (club != null) {
            for (Match p : club.getProposedMatches()) {
                if (p != null && p.getId() != null && p.getId() == matchId) {
                    match = p;
                }
            }
        }
        arranger.answerInvitation(matchId, club == null || match == null || FixtureOffers.aiAccepts(club, match));
    }

    static boolean isDraw(Message m) {
        String t = m.getMessageType();
        return "LEAGUE_DRAW".equals(t) || "CUP_DRAW".equals(t) || "FIXTURE_DRAW".equals(t);
    }

    /** The top bar's draw button and the draw screen's Continue: every mandatory draw delivered and read. */
    public void openDraws() {
        SaveGame g = game();
        for (Message m : new ArrayList<>(g.getScheduledMessages())) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m)) {
                engine().getMessageManager().deliverMessage(m);
            }
        }
        for (Message m : g.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m)) {
                m.setIsRead(true);
                m.setIsMandatory(false);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the club

    /** The club's day: training, the retained list and the sheet. */
    public void manageClub() {
        Club club = game().getCurrentClub();
        if (club == null) {
            return;
        }
        train(club);
        retainedList(club);
        pick(club);
    }

    /** The AI clubs' week of training, set on Mondays (and on the first day when none is chosen). */
    void train(Club club) {
        LocalDate today = today();
        if (today.equals(lastTraining)) {
            return;
        }
        boolean chosen = Training.of(club).isChosen();
        if (chosen && today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        lastTraining = today;
        TrainingRules rules = engine().trainingContext().rules();
        String id = Training.aiTemplate(club, today, rules);
        if (id != null) {
            Training.applyTemplate(club, id, rules);
        }
    }

    /** The retained list as an AI club settles it: the voice the committee trusts, terms sent, a "no" met once or twice. */
    void retainedList(Club club) {
        ContractManager cm = engine().getContractManager();
        if (cm == null || !cm.isRetainedListOpen()) {
            return;
        }
        List<PlayerContract> ending = cm.endingContracts(club);
        if (ending.isEmpty()) {
            return;
        }
        boolean undecided = false;
        for (PlayerContract c : ending) {
            undecided |= FollowAdvice.undecided(c);
        }
        if (undecided) {
            cm.followAdvice(club, AiRetainedList.followsTrainer(club.getCommittee()));
        }
        for (PlayerContract c : ending) {
            if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == PlayerContract.Answer.DECLINED
                    && c.getOffers() < 3) {
                if (cm.meetHisTerms(club, c) <= 0) {
                    cm.changeOfferedWage(club, c, 2);
                }
            }
        }
        cm.sendTerms(club);
    }

    /** The standing sheet: auto-picked when a man on it is out or a place is empty; a captain named. */
    public void pick(Club club) {
        TeamSheet sheet = TeamSheets.standing(club);
        boolean unfit = false;
        for (Long id : sheet.selectedIds()) {
            Player p = TeamSheets.squadById(club).get(id);
            if (p == null || !TeamSheets.isAvailable(p)) {
                unfit = true;
            }
        }
        TeamSheets.Check check = TeamSheets.check(sheet, club);
        if (unfit || check.hasEmptyPlaces()) {
            TeamSheets.autoPick(club);
            sheet = TeamSheets.standing(club);
            check = TeamSheets.check(sheet, club);
        }
        if (check.noCaptain() && !sheet.selectedIds().isEmpty()) {
            Long best = null;
            float lead = -1;
            for (Long id : sheet.selectedIds()) {
                Player p = TeamSheets.squadById(club).get(id);
                float l = p != null && p.getLeadership() != null ? p.getLeadership() : 0;
                if (l > lead) {
                    lead = l;
                    best = id;
                }
            }
            sheet.setCaptainId(best);
        }
    }

    /** Match day: the sheet checked and the dressing-room word the AI clubs say. */
    public void prepareMatch() {
        Club club = game().getCurrentClub();
        if (club == null) {
            return;
        }
        pick(club);
        for (Match m : club.getScheduledMatches()) {
            if (m.getMatchDateTime() == null || !m.getMatchDateTime().toLocalDate().equals(today())
                    || Boolean.TRUE.equals(m.getIsPlayed())
                    || com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.wordOf(m, club) != null) {
                continue;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.choose(m, club,
                    com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.aiChoice(club, home));
        }
    }
}
