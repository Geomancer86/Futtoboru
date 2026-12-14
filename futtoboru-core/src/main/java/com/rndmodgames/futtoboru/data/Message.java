package com.rndmodgames.futtoboru.data;

import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Message v1
 * 
 *  - Are messages always for the player? if that is the way we don't need the recipient
 * 
 * @author Geomancer86
 */
public class Message implements Serializable {

    //
    private static final long serialVersionUID = 4266690590638322700L;

    private Long id;
    private Person remitent;
    private LocalDateTime messageTime;
    
    // Basic Text Message
    private String title;
    private String plainTextMessage;

    // 
    private Boolean isRead;
    private Boolean isDeleted;
    
    // Enhanced fields (v2.0)
    private MessageCategory category;
    private String messageType;  // Specific type within category (e.g., "LEAGUE_CREATION", "FIXTURE_RELEASE")
    private MessagePriority priority;
    private LocalDateTime scheduledDate;  // For scheduled messages (when to deliver)
    private Integer actionScreen;  // GameScreenId number to link to (saves store the number)
    private Serializable actionData;  // Data to pass to action screen (e.g., league ID)
    private LocalDateTime expirationDate;  // When message expires (optional)
    private String sender;  // Authority id when the message is an official circular or press item (e.g. "ifab"); null otherwise
    private Boolean isMandatory;  // If true, blocks time advancement until viewed/actioned (e.g., draw screen)
    private Boolean needsReply;  // BUG-01: asks for an answer (its own mark; the priority is not touched)
    private LocalDateTime replyBy;  // BUG-01: the answer is due by this day
    private Boolean isFiled;  // QOL-14: filed away out of the tray (null on old saves: in the tray)
    // DELEG-01: who answered a delegated letter and how (optional; null = the player answered, or unanswered)
    private Long handledByPersonId;  // the delegate who answered (null = the player, or unanswered)
    private String handledByRole;    // "trainer"/"committee" when the delegate was a role, for the label
    private String handledChoiceKey; // the chosen option's bundle key, for the "why" line
    private String handledWhy;       // DEL-01a: the delegate's one-line reason (a WhyLine spec), null when none
    private LocalDateTime handledOn; // DEL-01c: the day the delegate answered (the undo window), null when none
    private List<String> handledWeighed; // DEL-01c: the options he weighed (InboxDelegate.Weighed), null when none
    private Boolean delegationTakenBack; // DEL-01c: the secretary took the answer back (no policy answers it again)
    private List<Long> handledMen;   // DEL-01d: the men his answer settled (recruitment) or engaged (trainer), null when none
    private Integer handledMark;     // DEL-01d: the fact his answer is later judged against (supporters' mood), null when none
    private String handledVerdict;   // DEL-01d: how his answer turned out (DelegateTrust outcome code), null until judged
    private Boolean handledByPolicy; // CAREER-04a: answered under a standing desk policy (not handed over by hand), null otherwise
    private String craftNote;        // CAREER-04a: what the secretary learned of it: null not yet, "done", or "await:<practice>"
    private Boolean isPushing;  // GP-10: the week's digest carries the trainer's pushing-for-a-place lines
    private String answeredChoice;  // POL-26: the reply button the secretary pressed (its words), null when none recorded
    private String heldBack;  // WK-02: why it is held out of the asking queue ("kind" or "cap"), null: it asks / not held
    private Long foldedInto;  // NP-03: the id of the week's digest letter this notice was folded into (null: not folded)
    private List<String> textLinks;  // LINK-ALL-01: spans of the body the builder marked as names, "start:end:kind:id" (LetterTokens); null = plain text
    private List<String> mentions;  // POL-25: the men and clubs the letter names, as "P:<id>" / "C:<id>" / "N:<id>" (see Mentions); null = none

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Person getRemitent() {
        return remitent;
    }

    public void setRemitent(Person remitent) {
        this.remitent = remitent;
    }

    public LocalDateTime getMessageTime() {
        return messageTime;
    }

    public void setMessageTime(LocalDateTime messageTime) {
        this.messageTime = messageTime;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPlainTextMessage() {
        return plainTextMessage;
    }

    public void setPlainTextMessage(String plainTextMessage) {
        this.plainTextMessage = plainTextMessage;
    }

    public Boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(Boolean isRead) {
        this.isRead = isRead;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }

    // Enhanced getters and setters (v2.0)
    
    public MessageCategory getCategory() {
        return category;
    }

    public void setCategory(MessageCategory category) {
        this.category = category;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public MessagePriority getPriority() {
        return priority;
    }

    public void setPriority(MessagePriority priority) {
        this.priority = priority;
    }

    public LocalDateTime getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDateTime scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    /** @return the screen the message links to, or null (RF-01: saves keep its number, {@link GameScreenId#id()}) */
    public GameScreenId getActionScreen() {
        return actionScreen == null ? null : GameScreenId.fromId(actionScreen);
    }

    public void setActionScreen(GameScreenId actionScreen) {
        this.actionScreen = actionScreen == null ? null : actionScreen.id();
    }

    public Serializable getActionData() {
        return actionData;
    }

    public void setActionData(Serializable actionData) {
        this.actionData = actionData;
    }

    public LocalDateTime getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDateTime expirationDate) {
        this.expirationDate = expirationDate;
    }
    
    /**
     * Check if message is scheduled (not yet delivered)
     */
    public boolean isScheduled() {
        return scheduledDate != null && (messageTime == null || scheduledDate.isAfter(messageTime));
    }
    
    /**
     * Check if message has expired
     */
    public boolean isExpired(LocalDateTime currentDate) {
        return expirationDate != null && currentDate.isAfter(expirationDate);
    }
    
    /** POL-25: the people and clubs the letter names, as {@code kind:id} references; null when it names none */
    public List<String> getMentions() {
        return mentions;
    }

    public void setMentions(List<String> mentions) {
        this.mentions = mentions;
    }

    /** LINK-ALL-01: the names the letter builder marked in the body ({@code start:end:kind:id}); null: the text is plain */
    public List<String> getTextLinks() {
        return textLinks;
    }

    public void setTextLinks(List<String> textLinks) {
        this.textLinks = textLinks;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public Boolean getIsMandatory() {
        return isMandatory;
    }
    
    public void setIsMandatory(Boolean isMandatory) {
        this.isMandatory = isMandatory;
    }

    /** BUG-01: true when the letter asks the secretary for an answer; null on letters never looked at (old saves). */
    public Boolean getNeedsReply() {
        return needsReply;
    }

    public void setNeedsReply(Boolean needsReply) {
        this.needsReply = needsReply;
    }

    /** BUG-01: the last day an answer counts (the letter lapses after it); null: no date. */
    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    /** QOL-14: true when the secretary filed the letter away (out of the tray, in the Filed view); null: in the tray. */
    public Boolean getIsFiled() {
        return isFiled;
    }

    public void setIsFiled(Boolean isFiled) {
        this.isFiled = isFiled;
    }

    /** DELEG-01: the delegate who answered this letter, or null (the player answered, or it is unanswered). */
    public Long getHandledByPersonId() {
        return handledByPersonId;
    }

    public void setHandledByPersonId(Long handledByPersonId) {
        this.handledByPersonId = handledByPersonId;
    }

    /** DELEG-01: "trainer"/"committee" when the delegate was a role, for the stamped thread line; null otherwise. */
    public String getHandledByRole() {
        return handledByRole;
    }

    public void setHandledByRole(String handledByRole) {
        this.handledByRole = handledByRole;
    }

    /** DELEG-01: the bundle key of the option the delegate took, for the "why" line; null when not delegated. */
    public String getHandledChoiceKey() {
        return handledChoiceKey;
    }

    public void setHandledChoiceKey(String handledChoiceKey) {
        this.handledChoiceKey = handledChoiceKey;
    }

    /**
     * DEL-01a: the delegate's one-line reason, stored as a language-free spec ({@code engine.inbox.WhyLine}: a bundle
     * key and its arguments) so it reads in the player's language; null when none was given.
     */
    public String getHandledWhy() {
        return handledWhy;
    }

    public void setHandledWhy(String handledWhy) {
        this.handledWhy = handledWhy;
    }

    /** DEL-01c: the day the delegate answered this letter (its undo window runs to the next day step); null if none. */
    public LocalDateTime getHandledOn() {
        return handledOn;
    }

    public void setHandledOn(LocalDateTime handledOn) {
        this.handledOn = handledOn;
    }

    /**
     * DEL-01c: the options the delegate weighed, each a language-free {@code engine.inbox.InboxDelegate.Weighed}
     * (words + stars, and whether he took it), for the "Why he chose" expander; null when none was stored.
     */
    public List<String> getHandledWeighed() {
        return handledWeighed;
    }

    public void setHandledWeighed(List<String> handledWeighed) {
        this.handledWeighed = handledWeighed;
    }

    /** DEL-01c: true when the secretary took a delegated answer back (a standing policy leaves the letter to him). */
    public Boolean getDelegationTakenBack() {
        return delegationTakenBack;
    }

    public void setDelegationTakenBack(Boolean delegationTakenBack) {
        this.delegationTakenBack = delegationTakenBack;
    }

    /** DEL-01d: the men the delegate's answer settled (a recruitment letter) or engaged (trainer applicants). */
    public List<Long> getHandledMen() {
        return handledMen;
    }

    public void setHandledMen(List<Long> handledMen) {
        this.handledMen = handledMen;
    }

    /** DEL-01d: the fact the answer is later judged against (the supporters' mood when he answered), or null. */
    public Integer getHandledMark() {
        return handledMark;
    }

    public void setHandledMark(Integer handledMark) {
        this.handledMark = handledMark;
    }

    /** DEL-01d: how the delegate's answer turned out (an outcome code of {@code DelegateTrust}), null until judged. */
    public String getHandledVerdict() {
        return handledVerdict;
    }

    public void setHandledVerdict(String handledVerdict) {
        this.handledVerdict = handledVerdict;
    }

    /** DELEG-01: true when a delegate (not the player) answered this letter. */
    public boolean wasDelegated() {
        return handledByPersonId != null || handledByRole != null;
    }

    /** GP-10: the trainer's "pushing for a place" lines are in this digest (null: not yet) */
    public Boolean getIsPushing() {
        return isPushing;
    }

    public void setIsPushing(Boolean isPushing) {
        this.isPushing = isPushing;
    }

    public String getHeldBack() {
        return heldBack;
    }

    public void setHeldBack(String heldBack) {
        this.heldBack = heldBack;
    }

    public Long getFoldedInto() {
        return foldedInto;
    }

    public void setFoldedInto(Long foldedInto) {
        this.foldedInto = foldedInto;
    }

    /** CAREER-04a: true when a standing desk policy answered it (the secretary learns less than by handing it over) */
    public boolean wasByPolicy() {
        return Boolean.TRUE.equals(handledByPolicy);
    }

    public Boolean getHandledByPolicy() {
        return handledByPolicy;
    }

    public void setHandledByPolicy(Boolean handledByPolicy) {
        this.handledByPolicy = handledByPolicy;
    }

    public String getCraftNote() {
        return craftNote;
    }

    public void setCraftNote(String craftNote) {
        this.craftNote = craftNote;
    }

    /** POL-26: the words of the reply button the secretary pressed, shown in place of the buttons; null when none. */
    public String getAnsweredChoice() {
        return answeredChoice;
    }

    public void setAnsweredChoice(String answeredChoice) {
        this.answeredChoice = answeredChoice;
    }
}
