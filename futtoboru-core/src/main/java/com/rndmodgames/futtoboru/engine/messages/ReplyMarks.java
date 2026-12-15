package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.preseason.Preseason;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * BUG-01: the "needs a reply" mark of a letter and its reply-by date. The mark is its own field on {@link Message}
 * (the priority is not touched). A letter is awaiting a reply while it is marked, not deleted, not answered and its
 * reply-by day has not passed; "Continue to next event" stops on a new one (FuttoboruGameEngine.autoAdvanceStopReason).
 * The senders mark their letters ({@link #mark}); the recruitment letters (approaches, candidates, agents) are marked
 * by {@link #markRecruitmentLetters} once a day, as their senders post them straight into the inbox.
 */
public final class ReplyMarks {

    /** Days a candidate's or an agent's letter waits for Add / Ignore before it lapses (D30: placeholder). */
    public static final int CANDIDATE_REPLY_DAYS = 14;

    private ReplyMarks() {
    }

    /** Marks {@code m} as needing a reply by the end of {@code replyBy} (null: no date). */
    public static Message mark(Message m, LocalDate replyBy) {
        m.setNeedsReply(true);
        m.setReplyBy(replyBy == null ? null : replyBy.atTime(23, 59, 59));
        return m;
    }

    /** True when the reply-by day of {@code m} is before {@code today}. */
    public static boolean lapsed(Message m, LocalDate today) {
        return m.getReplyBy() != null && today.isAfter(m.getReplyBy().toLocalDate());
    }

    /** True when {@code m} is marked, not deleted, not lapsed and not answered. */
    public static boolean awaiting(SaveGame game, Message m, LocalDate today) {
        return m != null && m.getHeldBack() == null && wouldAsk(game, m, today); // WK-02: held ones sit in Also this week
    }

    /** WK-02: {@link #awaiting} without the hold: the letter asks by its own state (marked, open, not lapsed). */
    public static boolean wouldAsk(SaveGame game, Message m, LocalDate today) {
        return m != null && Boolean.TRUE.equals(m.getNeedsReply()) && !Boolean.TRUE.equals(m.getIsDeleted())
                && !lapsed(m, today) && !quietUntilLapse(game, m, today) && !answered(game, m);
    }

    /**
     * GP-06: an AI club's bid for the player's man ({@code Approach.isOffer}) does not stop "Continue" while it waits:
     * it is on the Home card, and its letter needs an answer on its last day only (the day it lapses).
     */
    static boolean quietUntilLapse(SaveGame game, Message m, LocalDate today) {
        if (!Poaching.MSG_APPROACH.equals(m.getMessageType()) || m.getReplyBy() == null) {
            return false;
        }
        Approach a = approachOf(game, m);
        return a != null && a.isOffer() && m.getReplyBy().toLocalDate().isAfter(today);
    }

    /**
     * True when what the letter asks is done: the invitation accepted or declined, the approach closed, every man of
     * a candidate letter added or ignored, the pre-season item cleared; any other marked letter once it is read.
     */
    public static boolean answered(SaveGame game, Message m) {
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        if (FriendlyArranger.MESSAGE_INVITATION.equals(type)) {
            return !stillProposed(game, m.getActionData()) || counterPending(game, m.getActionData()); // FC-01b: a counter is a reply for now
        }
        if (com.rndmodgames.futtoboru.engine.cup.CharityCups.MSG_INVITATION.equals(type)) {
            return com.rndmodgames.futtoboru.engine.cup.CharityCups.answered(game, m); // CHARITY-01: accept / decline
        }
        if (com.rndmodgames.futtoboru.engine.cup.CupOptIn.MSG_LETTER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.cup.CupOptIn.answered(game, m); // START65-12: enter / decline
        }
        if (com.rndmodgames.futtoboru.engine.committee.PresidentChoice.MSG.equals(type)) {
            return com.rndmodgames.futtoboru.engine.committee.PresidentChoice.answered(game, m); // ASM-08c: stay / hand over
        }
        if (com.rndmodgames.futtoboru.engine.recruitment.TrialMatches.MSG_OFFER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.recruitment.TrialMatches.answered(game, m); // TS-02a: hold / decline
        }
        if (com.rndmodgames.futtoboru.engine.recruitment.BriefDesk.MSG_SHORTLIST.equals(type)) {
            return com.rndmodgames.futtoboru.engine.recruitment.BriefDesk.answered(game, m); // UXP-13: approve one / none
        }
        if (Poaching.MSG_APPROACH.equals(type)) {
            for (Approach a : game.getApproaches()) {
                if (m.getId() != null && m.getId().equals(a.getLetter())) {
                    return !a.isOpen();
                }
            }
            return true;
        }
        if (isCandidateLetter(type)) {
            for (ShortlistEntry e : Shortlists.ofLetter(game, m.getId())) {
                if (ShortlistEntry.OFFERED.equals(e.getStatus()) || ShortlistEntry.UNPAID.equals(e.getStatus())) {
                    return false;
                }
            }
            return true;
        }
        if (com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_SIGNING_PROPOSAL.equals(type)) {
            return game.getProposedSignings() == null; // BUG-12: answered once the men are signed or struck
        }
        if (com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.MSG_CASE.equals(type)) {
            com.rndmodgames.futtoboru.data.DisciplineCase c =
                    com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.ofLetter(game, m);
            return c == null || !c.isOpen(); // DIS-01: answered once the secretary chose
        }
        if (com.rndmodgames.futtoboru.engine.discipline.DrinkRumours.MSG_RUMOUR.equals(type)) {
            com.rndmodgames.futtoboru.data.DrinkRumour r =
                    com.rndmodgames.futtoboru.engine.discipline.DrinkRumours.ofLetter(game, m);
            return r == null || !r.isOpen(); // VH-6a: answered once the secretary chose
        }
        if (com.rndmodgames.futtoboru.engine.injuries.InjuryManager.MSG_INJURY.equals(type)
                &&!com.rndmodgames.futtoboru.engine.injuries.Treatments.ofLetter(game, m).isEmpty()) {
            return com.rndmodgames.futtoboru.engine.injuries.Treatments.answered(game, m); // MED-01: every man's treatment chosen
        }
        if (com.rndmodgames.futtoboru.engine.temporal.GroundCalls.MSG_CALL.equals(type)) {
            return com.rndmodgames.futtoboru.engine.temporal.GroundCalls.answered(game, m); // WEATHER-01
        }
        if (com.rndmodgames.futtoboru.engine.morale.UnrestRequests.MSG_REQUEST.equals(type)) {
            com.rndmodgames.futtoboru.data.UnrestRequest r =
                    com.rndmodgames.futtoboru.engine.morale.UnrestRequests.ofLetter(game, m);
            return r == null || !r.isOpen(); // MOR-02: answered once the secretary chose
        }
        if (com.rndmodgames.futtoboru.engine.contracts.WageRush.MSG_CLAIM.equals(type)) {
            return com.rndmodgames.futtoboru.engine.contracts.WageRush.answered(game, m); // TRF-17: accepted / met / refused
        }
        if (com.rndmodgames.futtoboru.engine.finances.WorksProposals.MSG_WORKS.equals(type)) {
            return com.rndmodgames.futtoboru.engine.finances.WorksProposals.answered(game, m); // ECO-ARG-B
        }
        if (com.rndmodgames.futtoboru.engine.committee.TabledMotions.MSG_TABLED.equals(type)) {
            return com.rndmodgames.futtoboru.engine.committee.TabledMotions.answered(game, m); // DEPTH-PRESS
        }
        if (com.rndmodgames.futtoboru.engine.club.BoardAsks.MSG_ASK.equals(type)) {
            return com.rndmodgames.futtoboru.engine.club.BoardAsks.answered(game, m); // GP-09a
        }
        if (com.rndmodgames.futtoboru.engine.internationals.ClubLevers.MSG_ASK.equals(type)) {
            return com.rndmodgames.futtoboru.engine.internationals.ClubLevers.answered(game, m); // NAT-22
        }
        if (PressLetters.MSG_REPORTER.equals(type)) {
            return PressLetters.answered(game, m); // DEPTH-PRESS
        }
        if (com.rndmodgames.futtoboru.engine.finances.DebtRescue.MSG_LETTER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.finances.DebtRescue.answered(game, m); // PAR-RESCUE
        }
        if (com.rndmodgames.futtoboru.engine.finances.DarkGates.MSG_LETTER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.finances.DarkGates.answered(game, m); // POL-DARKGATE
        }
        if (com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.MSG_PETITION.equals(type)) {
            return com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.answered(game, m); // DEL-01a
        }
        if (com.rndmodgames.futtoboru.engine.era.Delegate.MSG_BRIEF.equals(type)) {
            return com.rndmodgames.futtoboru.engine.era.Delegate.answered(game, m); // W-13: every motion answered
        }
        if (com.rndmodgames.futtoboru.engine.era.Committee.MSG_INVITE.equals(type)
                || com.rndmodgames.futtoboru.engine.era.Committee.MSG_QUESTION.equals(type)) {
            return com.rndmodgames.futtoboru.engine.era.Committee.answered(game, m); // GB-2: stood / answered
        }
        if (com.rndmodgames.futtoboru.engine.era.Council.owns(m)) {
            return com.rndmodgames.futtoboru.engine.era.Council.FA.answered(game, m); // GB-3: stood / answered
        }
        if (com.rndmodgames.futtoboru.engine.era.ExecSeat.owns(m)) {
            return com.rndmodgames.futtoboru.engine.era.ExecSeat.answered(game, m); // ASM-09: stood / answered
        }
        if (com.rndmodgames.futtoboru.engine.era.Exposure.owns(m)) {
            return com.rndmodgames.futtoboru.engine.era.Exposure.answered(game, m); // ASM-22: accepted / declined / lapsed
        }
        if (com.rndmodgames.futtoboru.engine.era.CleanTools.owns(m)) {
            return com.rndmodgames.futtoboru.engine.era.CleanTools.answered(game, m); // ASM-24: adopted / declined / lapsed
        }
        if (com.rndmodgames.futtoboru.engine.era.Presidency.owns(m)) {
            return com.rndmodgames.futtoboru.engine.era.Presidency.answered(game, m); // ASM-10: stood / agenda / cast
        }
        if (com.rndmodgames.futtoboru.engine.era.PenaltyVote.MSG_LETTER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.era.PenaltyVote.answered(game); // VOTE-91: a position taken
        }
        if (com.rndmodgames.futtoboru.engine.season.ExpansionCampaign.MSG_CANVASS.equals(type)
                || com.rndmodgames.futtoboru.engine.season.ExpansionCampaign.MSG_BALLOT.equals(type)) {
            return com.rndmodgames.futtoboru.engine.season.ExpansionCampaign.answered(game); // ELECT-92: acted / backed
        }
        if (com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_CANVASS.equals(type)) {
            return com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.answered(game); // RE-01: the canvass is chosen
        }
        if (com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_BALLOT.equals(type)) {
            return com.rndmodgames.futtoboru.engine.season.ReElectionBallot.answered(game, m); // ER66-07: back / leave
        }
        if (com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_APPLY.equals(type)
                || (com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_RESULT.equals(type)
                        && com.rndmodgames.futtoboru.engine.season.ReElectionManager.voteOfLetter(game, m) != null)) {
            return com.rndmodgames.futtoboru.engine.season.ReElectionManager.answered(game, m); // ALL-01d: apply / not
        }
        if (com.rndmodgames.futtoboru.engine.club.Handover.MSG_LETTER.equals(type)) {
            return com.rndmodgames.futtoboru.engine.club.Handover.answered(game, m); // MGR-07: accept / refuse
        }
        if (com.rndmodgames.futtoboru.engine.career.FamilyLife.MSG_SCHOOLING.equals(type)) {
            return com.rndmodgames.futtoboru.engine.career.FamilyLife.schoolingAnswered(game, m); // SUCC-06: the child's path
        }
        if (com.rndmodgames.futtoboru.engine.career.FamilyLife.MSG_MARRIAGE.equals(type)) {
            return com.rndmodgames.futtoboru.engine.career.FamilyLife.answered(game, m); // SUCC-05: marry / not yet / never
        }
        if (com.rndmodgames.futtoboru.engine.season.AllianceFounding.MSG_INVITATION.equals(type)) {
            return com.rndmodgames.futtoboru.engine.season.AllianceFounding.answered(game, m); // ALL-01b: join / decline
        }
        if (com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_APPLICANTS.equals(type)) {
            return com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.answered(game, m); // TRN-01: a trainer is engaged
        }
        if (type.startsWith(Preseason.MSG_PREFIX)) {
            // playtest 4 Dec, bug 5: answered the moment the action is done, not only at the next day's clearing
            // (Continue stops on an unanswered letter, so the day never came)
            return game.getPreseason().getCleared().contains(type.substring(Preseason.MSG_PREFIX.length())
                    .toLowerCase(java.util.Locale.ROOT)) || Preseason.doneNow(game, type);
        }
        return Boolean.TRUE.equals(m.getIsRead());
    }

    /** Marks the approach, candidate and agent letters not looked at yet (needsReply still null). */
    public static void markRecruitmentLetters(SaveGame game) {
        if (game == null || game.getAllMessages() == null) {
            return;
        }
        for (Message m : game.getAllMessages()) {
            if (m == null || m.getNeedsReply() != null) {
                continue;
            }
            String type = m.getMessageType() != null ? m.getMessageType() : "";
            LocalDate sent = m.getMessageTime() != null ? m.getMessageTime().toLocalDate() : null;
            if (Poaching.MSG_APPROACH.equals(type)) {
                Approach a = approachOf(game, m);
                mark(m, a != null && a.getDue() != null ? a.getDue().toLocalDate() : sent);
            } else if (isCandidateLetter(type) && !Shortlists.ofLetter(game, m.getId()).isEmpty()) {
                mark(m, sent != null ? sent.plusDays(CANDIDATE_REPLY_DAYS) : null);
            }
        }
    }

    /** The letters with men to add or ignore (an agent's names are paid for or ignored). */
    /** CAREER-04a: public, the secretary learns from the men he answers in these letters */
    public static boolean isCandidateLetter(String type) {
        return CandidateSources.MSG_LETTER.equals(type) || CandidateSources.MSG_ADVERT.equals(type)
                || CandidateSources.MSG_TIP.equals(type) || CandidateSources.MSG_AGENT.equals(type)
                || CandidateSources.MSG_AGENT_NAMES.equals(type) || CandidateSources.MSG_RELEASED.equals(type);
    }

    private static Approach approachOf(SaveGame game, Message m) {
        for (Approach a : game.getApproaches()) {
            if (m.getId() != null && m.getId().equals(a.getLetter())) {
                return a;
            }
        }
        return null;
    }

    private static boolean counterPending(SaveGame game, Object matchId) {
        return matchId instanceof Number
                && com.rndmodgames.futtoboru.engine.temporal.FixtureOffers.counterPending(game, ((Number) matchId).longValue());
    }

    private static boolean stillProposed(SaveGame game, Object matchId) {
        if (!(matchId instanceof Number) || game.getAllClubs() == null) {
            return false;
        }
        long id = ((Number) matchId).longValue();
        for (Club c : game.getAllClubs()) {
            if (c.getProposedMatches() == null) {
                continue;
            }
            for (Match match : c.getProposedMatches()) {
                if (match != null && match.getId() != null && match.getId() == id) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The reply-by day of an invitation: it lapses {@link FriendlyArranger#MIN_NOTICE_DAYS} before the match. */
    public static LocalDate invitationReplyBy(LocalDateTime matchDay) {
        return matchDay == null ? null : matchDay.toLocalDate().minusDays(FriendlyArranger.MIN_NOTICE_DAYS + 1L);
    }
}
