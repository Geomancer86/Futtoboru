# R-595: births for the 1925-26 placeholder men (PACK E start state)

Branch `ws/R-R-595`, 2026-12-04. Sonnet lane. Method of R-561 (Wikipedia player articles), R-594 list as the start.

## Scope (by script)
579 staged men with born 1865 in a 1925-26 squad. Per club: QPR 34, Wrexham 21, Barrow 15, Chelsea 13, Rotherham 13, Coventry 12, Rochdale 12, Walsall 12, Southport 12, AS Valentigney 11, Longa 11, Notts County 11, Hartlepools 11, Wigan Borough 11, Bern 10, Newton Heath 10, Bury 10, Forest 10, South Shields 10, Preston 10, Stockport 10, Bradford PA 10, Halifax 10, Durham City 10, Accrington 10, then 9 or fewer (Leeds, Orient, Portsmouth, Crewe, Bolton, Barnsley, Fulham, Wolves, Swansea, Northampton, Ashington, New Brighton, ... down to Celtic, Darlington, Chesterfield 1).

## Method
Category listings (API) were truncated by the fetch tool and most 1925-26 third-division men have no article, so the staged names were looked up as article titles (plain and "(footballer)", redirects followed, lead section read). A man is written only when the article's bold full name equals the staged name, the career box holds the staged club with years covering 1925-26, a birth is printed, and the age is 15-45 in every season of the id (script; `squad_age_check` on a scratch copy with the rows applied: 0 implausible).

## Result
`proposed/staging_corrections.json`: 21 men = 42 rows (born + confidence placeholder -> unverified), source = article URL. Per club: Walsall 2 (Alcock b. 1905 year only, Wait), Notts County 2 (Cope, Kemp), Swansea 2 (Hole, McPherson), Portsmouth 2 (Foxall, McColgan), QPR 1 (Richmond, year only: infobox 8 Feb vs lead 9 Mar 1895), Wrexham 1 (Nock, year 1899), Rotherham 1 (Bailey), South Shields 1 (Hunter, an R-594 two-birth case: article 8 Feb 1898), Forest 1 (Burton), Bradford PA 1 (Schofield), Cardiff 1 (Reed), Halifax 1 (Seabrook), Sheffield Wednesday 1 (Froggatt), Sheffield United 1 (Hoyland), West Ham 1 (Hodgson), Hull 1 (Bleakley), Sunderland 1 (Prior). 558 men remain placeholders.

## Listed, not written (birth printed, article full name longer than the staged name; candidates for a looser rule)
Wrexham: Noel Edwards (Joseph Noel, 26 Nov 1898), Archie Longmuir (Archibald McDonald, 17 Apr 1897), Ted Bennett (Edward Thomas, 10 Aug 1897), Jimmy Lyons (James, 27 Sep 1897), Jack Holland (John, 3 Apr 1897; Wrexham 1925, Crewe 1925-26).
Rotherham: Tom Brelsford (Thomas William, 21 Apr 1894), Jack Lee (John, 8 Nov 1890). Coventry: Jerry Best (Jeremiah, 22 Aug 1897), Jimmy Dougall (James Hendry, 24 Sep 1898), Jack Bellas (John Edward, 16 Sep 1895), Fred Herbert (Frederick, 26 Oct 1897). Rochdale: Billy Bertram (William, 31 Dec 1897), Willie Brown (William John, 13 Nov 1900), Joe Campbell (Joseph; infobox 1904 vs lead 1894 conflict). Walsall: Fred Binks (George Frederick, Jan 1899). Notts County: Joe Daly (Joseph, 28 Dec 1897), Len Barry (Leonard James, 27 Oct 1901), Bill Ashurst (William, 4 May 1894). Hartlepools: Tom Lilley (Thomas, 13 Dec 1899; R-594 two-birth case), Bobby Best (Robert, 12 Sep 1891), Harry Wensley (Henry, 19 Jun 1893). Wigan: Bob Scorer (Robert, 5 Oct 1898), Ernie Salt (Ernest, 10 Feb 1897), Tom Helsby (Thomas, 4 Apr 1904), Pat Nelis (Patrick, 5 Oct 1898). Bury: Arthur Gale (Arthur Reuben, 16 Nov 1904). Forest: Jack Spaven (John Richard, 22 Nov 1891), Percy Barratt (Percy Marriott, 6 Oct 1898). Preston: Jimmy Branston (James Hart; infobox 22 Feb 1894, lead 5 Jul 1879), Willie Russell (William Fraser, 6 Dec 1901), Tom Gillespie (Thomas Bennett, 28 Feb 1901; R-594 two-birth case). South Shields: Laurie Crown (Lawrence, 25 Feb 1898). Stockport: Bill Bocking (William, 11 Jun 1902). Bradford PA: Bert Duffield (Albert, 3 Mar 1894), Billy Poyntz (William Ivor, 18 Mar 1894). Halifax: Ernie Gadsden (Ernest, 22 Dec 1895). Crewe: Wilf Yates (Wilfred James, 5 Nov 1897). Orient: Jack Tonner (John, 20 Feb 1898). Portsmouth: Billy Moffatt (William John, 30 Jun 1897). Brighton: Eddie Edmonds (Alfred John, 16 Oct 1902). Accrington: Walter Gummery (Walter Harry, 1 May 1900), Tommy Wyper (Henry Thomas Hartley, 8 Oct 1900). Durham City: Jackie Stephenson (John, 1 Jun 1899), Jimmy Stokoe (James, 12 Jul 1888). Leicester: Kenny Campbell (Kenneth, 6 Sep 1892), Albert Godderidge (Albert Edward, 29 May 1902). Burnley: Len Hughes (Leonard Chester, 27 Feb 1899), Stephen Spargo (Steve; 29 Dec 1903). Sheffield United: Wally Webster (Walter George, 22 May 1895). Middlesbrough: Sandy Cochrane (Alexander Fraser, 8 Aug 1900; R-594 two-birth case). Chelsea: Albert Thain (Albert Edward, 20 Apr 1900), Bob Turnbull (Robert Hamilton, 22 Jun 1894), Leslie Odell (Leslie Frank, 4 Jan 1903).

Bold name equals the staged name but the article has no career box or no years: Jack Cawthra (Rochdale, 15 Aug 1904), Cecil Halkyard (Rochdale, 17 Apr 1902), John Hillhouse (Rochdale, 14 Jan 1898), Richard Jackson (Rotherham, 4 Jul 1900), Jack Sambrook (Southport, 10 Mar 1899, lead only).
Bold name equal, staged club not covering 1925-26: Harry Salt (QPR 1926-27 only), Walter Picken (Rotherham United 1924-25), Fred Bedford (Lancaster, Tranmere; staged at Barnsley).
Bold name equal, no birth printed: Herbert Emmett (Rotherham 1925-27).

## Possible conflations
- `george-goddard-queens-park-rangers-1865`: the article's QPR years start 1926-27; not written.
- `dick-burgess-queens-park-rangers-1865`: article is Daniel Burgess (QPR 1925-27); not written.
- Common names (John Young, George Harris, John Thompson, Bill Young, Joe Edwards, John Hamilton ...) resolve to disambiguation pages; not matched, never merged on name alone.

## Not reached
Category passes were not possible (the fetch tool truncates the 500-name lists), so the title lookup was the only pass; names that only exist as "(footballer, born YYYY)" titles were missed. Not looked up: the foreign clubs (Valentigney, Longa, Bern, Ferencvaros, Juventus, Bologna, Grasshopper, Sparta, Marseille) and bare-surname staged names.

## Next
1. Decide a looser rule for the ~55 "Listed, not written" men (the staged name is a nickname or short form of a printed full name; each has a printed birth and a career box covering 1925-26).
2. Foreign clubs from their own Wikipedia squad pages.
3. Common names via "(footballer, born YYYY)" titles, year taken from a club squad page.

## Fold (R-595, 2026-12-04)
- `incoming/R-595/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 42 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
