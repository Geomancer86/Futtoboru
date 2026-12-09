package com.rndmodgames.futtoboru.engine.report;

import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-05a: a club's results per shape (formation) and per captain's book: W-D-L and goals, and the same since the
 * shape / the book was last changed. Kept for every club (the AI side reads it: {@link #losing}), packed in
 * {@link SaveGame#getShapeRecords()} (optional in saves: an old save simply starts counting). Data only: no draw.
 *
 * <p>Packed: {@code SR1;cs=shape;cb=bookKey;ss=w.d.l.gf.ga;sb=w.d.l.gf.ga;h:<shape>=w.d.l.gf.ga;b:<key>=label.w.d.l.gf.ga}
 * ({@code ;} apart; the book key is "-" for no book written).
 */
public final class ShapeRecords {

    public static final String NO_BOOK = "-";
    /** placeholder (D30): matches in a shape before an AI manager judges its record */
    public static final int MIN_JUDGED = 6;
    /** placeholder (D30): points share (win 1, draw half) under which a judged shape is "clearly losing" */
    public static final double LOSING_SHARE = 0.30;

    /** W, D, L, goals for, goals against */
    public static final int W = 0, D = 1, L = 2, GF = 3, GA = 4;
    /**
     * TAC66-18: a step's entry ({@code t:<setting>:<step>=w.d.l.gf.ga.n.m}, packed beside the shapes and books, optional)
     * adds {@code n}, the count over the ECS matches that counted it ({@link StepCounts}), and {@code m}, how many
     * those were; an instant match adds none.
     */
    public static final int COUNT = 5, COUNTED = 6;

    /** One club's records, parsed. */
    public static final class Record {
        public String curShape = "";
        public String curBook = NO_BOOK;
        public long[] sinceShape = new long[5];
        public long[] sinceBook = new long[5];
        public final Map<String, long[]> shapes = new LinkedHashMap<>();
        public final Map<String, long[]> books = new LinkedHashMap<>();
        public final Map<String, String> bookLabels = new LinkedHashMap<>();
        /** TAC66-18: by {@code setting:step}, 7 numbers (W D L GF GA count countedMatches) */
        public final Map<String, long[]> steps = new LinkedHashMap<>();

        public static int played(long[] r) {
            return (int) (r[W] + r[D] + r[L]);
        }

        /** "3-1-2" */
        public static String wdl(long[] r) {
            return r[W] + "-" + r[D] + "-" + r[L];
        }

        public static double share(long[] r) {
            int n = played(r);
            return n == 0 ? 0.5 : (r[W] + r[D] / 2.0) / n;
        }

        String pack() {
            StringBuilder sb = new StringBuilder("SR1;cs=").append(curShape).append(";cb=").append(curBook)
                    .append(";ss=").append(nums(sinceShape)).append(";sb=").append(nums(sinceBook));
            shapes.forEach((k, v) -> sb.append(";h:").append(k).append('=').append(nums(v)));
            books.forEach((k, v) -> sb.append(";b:").append(k).append('=').append(bookLabels.getOrDefault(k, k))
                    .append('.').append(nums(v)));
            steps.forEach((k, v) -> sb.append(";t:").append(k).append('=').append(nums(v)));
            return sb.toString();
        }

        static Record unpack(String s) {
            Record r = new Record();
            if (s == null || !s.startsWith("SR1")) {
                return r;
            }
            try {
                for (String part : s.split(";")) {
                    int eq = part.indexOf('=');
                    if (eq < 0) {
                        continue;
                    }
                    String k = part.substring(0, eq);
                    String v = part.substring(eq + 1);
                    if (k.equals("cs")) {
                        r.curShape = v;
                    } else if (k.equals("cb")) {
                        r.curBook = v;
                    } else if (k.equals("ss")) {
                        r.sinceShape = parse(v);
                    } else if (k.equals("sb")) {
                        r.sinceBook = parse(v);
                    } else if (k.startsWith("h:")) {
                        r.shapes.put(k.substring(2), parse(v));
                    } else if (k.startsWith("t:")) {
                        r.steps.put(k.substring(2), parse(v, 7));
                    } else if (k.startsWith("b:")) {
                        int dot = v.indexOf('.');
                        r.bookLabels.put(k.substring(2), v.substring(0, dot));
                        r.books.put(k.substring(2), parse(v.substring(dot + 1)));
                    }
                }
            } catch (RuntimeException e) {
                return new Record();
            }
            return r;
        }

        private static String nums(long[] a) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length; i++) {
                sb.append(i == 0 ? "" : ".").append(a[i]);
            }
            return sb.toString();
        }

        private static long[] parse(String v) {
            return parse(v, 5);
        }

        private static long[] parse(String v, int n) {
            String[] p = v.split("\\.");
            long[] a = new long[n];
            for (int i = 0; i < n && i < p.length; i++) {
                a[i] = Long.parseLong(p[i]);
            }
            return a;
        }
    }

    private ShapeRecords() {
    }

    /** The club's records (a fresh empty one when none yet; changes to it are not stored). */
    public static Record of(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return new Record();
        }
        return Record.unpack(game.getShapeRecords().get(String.valueOf(club.getId())));
    }

    /** The key of the book a sheet carries: {@link #NO_BOOK} when none is written or it is empty. */
    public static String bookKey(TeamSheet sheet) {
        if (sheet == null || !sheet.hasCaptainsBook()) {
            return NO_BOOK;
        }
        CaptainsBook b = sheet.getCaptainsBook();
        return b == null || b.isEmpty() ? NO_BOOK : "k" + Integer.toHexString(b.hashCode());
    }

    /** Takes a played match into both clubs' records (data only, no draw). */
    public static void afterMatch(SaveGame game, Match match) {
        if (game == null || match == null || !Boolean.TRUE.equals(match.getIsPlayed()) || match.getHomeGoals() == null
                || match.getAwayGoals() == null) {
            return;
        }
        com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log = MatchEvents.of(match);
        boolean ecs = log != null && log.size() > 0;
        record(game, game.getClubById(match.getHomeClubId()), match.getHomeSheet(), match.getHomeGoals(),
                match.getAwayGoals(), StepCounts.of(match, log, true), ecs);
        record(game, game.getClubById(match.getAwayClubId()), match.getAwaySheet(), match.getAwayGoals(),
                match.getHomeGoals(), StepCounts.of(match, log, false), ecs);
    }

    /** TAC66-18: the club's record with {@code setting:step} (zeros when it never played it). */
    public static long[] stepOf(SaveGame game, Club club, String ref) {
        long[] r = of(game, club).steps.get(ref);
        return r == null ? new long[7] : r;
    }

    private static void record(SaveGame game, Club club, TeamSheet sheet, int gf, int ga, Map<String, Integer> counts,
            boolean ecs) {
        if (club == null || club.getId() == null || sheet == null || sheet.getShape() == null) {
            return;
        }
        Record r = of(game, club);
        String shape = sheet.getShape().label();
        String book = bookKey(sheet);
        if (!shape.equals(r.curShape)) {
            r.curShape = shape;
            r.sinceShape = new long[5];
        }
        if (!book.equals(r.curBook)) {
            r.curBook = book;
            r.sinceBook = new long[5];
        }
        add(r.sinceShape, gf, ga);
        add(r.sinceBook, gf, ga);
        add(r.shapes.computeIfAbsent(shape, k -> new long[5]), gf, ga);
        if (!r.bookLabels.containsKey(book)) {
            r.bookLabels.put(book, book.equals(NO_BOOK) ? "0" : "B" + r.bookLabels.size());
        }
        add(r.books.computeIfAbsent(book, k -> new long[5]), gf, ga);
        if (sheet.getTactic() != null) { // TAC66-18: each instruction the sheet carried
            for (Map.Entry<String, String> e : sheet.getTactic().getSettings().entrySet()) {
                if ("shape".equals(e.getKey())) {
                    continue;
                }
                String ref = e.getKey() + ":" + e.getValue();
                long[] st = r.steps.computeIfAbsent(ref, k -> new long[7]);
                add(st, gf, ga);
                Integer n = counts.get(ref);
                if (ecs && n != null) {
                    st[COUNT] += n;
                    st[COUNTED]++;
                }
            }
        }
        game.getShapeRecords().put(String.valueOf(club.getId()), r.pack());
    }

    private static void add(long[] a, int gf, int ga) {
        a[gf > ga ? W : gf == ga ? D : L]++;
        a[GF] += gf;
        a[GA] += ga;
    }

    /** True when the club has played {@code shape} at least {@link #MIN_JUDGED} times at a clearly losing share. */
    public static boolean losing(SaveGame game, Club club, TeamShape shape) {
        if (shape == null) {
            return false;
        }
        long[] r = of(game, club).shapes.get(shape.label());
        return r != null && Record.played(r) >= MIN_JUDGED && Record.share(r) < LOSING_SHARE;
    }
}
