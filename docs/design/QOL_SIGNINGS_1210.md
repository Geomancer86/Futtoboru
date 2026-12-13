# UI/UX/QoL push and signings (producer 10 Dec)

Producer: the UI is hard to use, gives little help or context, not every club/league/person is clickable (messages
too); nobody has ever signed a player in a playtest, and the offer/contract/signing UI is confusing. Wanted: tell the
board/committee "sign an X for up to Y" with filters and let the club's AI do it. Cards: BOARD "B3 next" (SIGN-, BRIEF-,
LINK-, HELP-, UXP-). VISION pillar: the secretary/manager makes choices with a visible "why", not paperwork.

## 1. Prove signing works (first)
No test plays a signing the way the player does. **SIGN-E2E**: headless flow tests, 1965 England and 1967 Argentina
(and 1888 for the committee route): find a man (search or shortlist) -> approach his club -> fee agreed (or free /
amateur where the era says so) -> personal terms -> registered by the deadline -> he is in the squad and the team sheet,
money moved, inbox letters sent; AI rival bids on the same man. Every break found is fixed in the same lane (D31).

## 2. One clear signing flow (SIGN-UX)
One "Signing" view (not scattered dialogs), a stepper: **Target -> Talks with his club -> Talks with him -> Done**.
- Every step says where it stands in words (D46) and why ("Everton want more: they rate him 4 stars").
- Defaults prefilled from the engine's own fair price (`TransferFees`, `ContractTerms`): "Make a fair offer" is one click;
  the likely-acceptance band shows as words + stars, never a hidden number.
- Era rules shown, not discovered: amateur/registration/deadline/foreign limits from `TransferGates`, greyed with a why.
- Undo-safe: nothing is final until "Done".

## 3. The signing brief (BRIEF): "sign me an X for up to Y"
From the board/committee/chairman (the era decides who: committee years -> the committee; 1965 -> the chairman/board;
later -> a director of football where the era has one), the player files a **brief**:
- Position(s); role (first choice / squad / prospect); age range; nationality or region; minimum level in key
  attributes as words/stars (pace, passing...); fee cap and wage cap (inside `TransferBudget`); deadline (the window).
- The club's recruitment desk works it with the **same logic AI clubs already use** (`AiOffers`, `TransferMarkets`,
  `Signings`): searches, ranks by fit inside the caps, negotiates, and reports by letter.
- Default: the desk sends a shortlist of up to 3 with stars and a why; the player approves one (one click) or lets it
  sign automatically (a brief option). Outcomes go through `DelegateTrust` (judged like other delegated deeds).
- AI parity: AI clubs already recruit this way; the brief only gives the player the same engine with his limits.

## 4. Links and context everywhere (root fixes, not per-label patches)
- **LINK-ALL**: every club, league, competition, person and ground name on any screen is an `EntityLink`; message
  bodies mark entities in their text (tokens from the message builder) and render them as links. A guard test fails
  when a screen shows a known entity name as a plain label (the WrapLabel/UiStage guard pattern).
- **HELP-CTX**: every screen gets a "?" panel (what this screen is for, what you can do, why it matters) from language
  fragments; every column header, gauge and greyed action has a tooltip or a why line (`UiTooltips`).
- **UXP**: a pass per screen, in playtest order: Inbox, Squad, Player, Transfers/Signing, Club, League table,
  Fixtures/Results, Finances, Tactics (TB-R). Each pass: one obvious primary action, empty states that say what to do,
  consistent layout to INTERFACE_GUIDE, a headless layout test (D46).

## Producer decisions (10 Dec, review round on futtoboru-private/ux-review-1210)
Decided; build to these (no more choices pending):
1. The brief goes to the holder of the club's transfer-fees power in that era (ClubPowers/ClubRoles): committee, chairman/board, director.
2. The brief form shows every filter at once (position, role, age, nationality/region, attributes, fee + wage caps, deadline).
3. The desk sends a shortlist of up to 3 (stars + why); approve in one click; "sign automatically" is a per-brief option.
4. It reports by letters plus a "Briefs" panel on the Transfers screen.
5. Signing is a 4-step stepper: Target, talks with his club, talks with him, Done, with a "fair offer" click.
6. One Target entry for every route (free man, man at a home club, man abroad) plus a domestic Market tab.
7. After an agreed fee, a personal-terms step with a fair default (no silent 1.15x wage).
8. Links in letter text come from tokens set by the letter builders, rendered as EntityLinks (no name matching).
9. Help is a "?" panel per screen (what / what you can do / why) plus tooltips on columns, gauges and greyed actions.
10. Per-screen passes go in playtest order, the shared link and help widgets first.
The review page also proposes SIGN-FIX-01..04 (offer form from Candidates, disabled Offer with a why and a way forward, pending-answer line, bid state saved) and MKT-01 (domestic Market tab): take them with SIGN-E2E.

