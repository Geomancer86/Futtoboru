package com.rndmodgames.futtoboru.system.save;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * SAVE-ENCODE: pretty-prints compact JSON as it streams through, character by character, into another writer. The
 * text is the one libGDX's {@code JsonValue.prettyPrint(OutputType.json, 100)} gives for the same JSON (tab indents,
 * a container holding only plain values on one line when it fits in 100 columns, a numbers-only array always on one
 * line, numbers as Java prints the long or double read), without ever holding the parsed tree: only a container of
 * plain values still undecided (one line or several) is buffered. The input must be compact standard JSON, as
 * {@code Json} writes it with {@code OutputType.json}.
 */
final class PrettyJsonWriter extends Writer {

    /** libGDX's {@code PrettyPrintSettings.singleLineColumns} as {@link SaveCodec} used it. */
    static final int SINGLE_LINE_COLUMNS = 100;

    /** One open object or array. */
    private static final class Frame {
        final boolean object;
        /** The indent of its children's lines; the closing bracket goes one tab less. */
        final int indent;
        /** False while it holds only plain values and may still go on one line. */
        boolean multiLine;
        boolean hasChildren;
        boolean allNumbers = true;
        /** The one-line width so far: "{ " and every child's "name: value, ". */
        int width = 2;
        final List<String> names = new ArrayList<>();
        final List<String> values = new ArrayList<>();

        Frame(boolean object, int indent) {
            this.object = object;
            this.indent = indent;
        }
    }

    private final Writer out;
    private final Deque<Frame> stack = new ArrayDeque<>();
    private final StringBuilder token = new StringBuilder();
    private boolean inString;
    private boolean escaped;
    /** The name read for the next value of an object (null in an array or at the top). */
    private String name;

    PrettyJsonWriter(Writer out) {
        this.out = out;
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        for (int i = off; i < off + len; i++) {
            feed(cbuf[i]);
        }
    }

    @Override
    public void write(String str, int off, int len) throws IOException {
        for (int i = off; i < off + len; i++) {
            feed(str.charAt(i));
        }
    }

    @Override
    public void write(int c) throws IOException {
        feed((char) c);
    }

    private void feed(char c) throws IOException {
        if (inString) {
            token.append(c);
            if (escaped) {
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                inString = false;
            }
            return;
        }
        switch (c) {
            case '"' -> {
                inString = true;
                token.append(c);
            }
            case ':' -> name = take();
            case ',' -> plainValue();
            case '{', '[' -> open(c == '{');
            case '}', ']' -> {
                plainValue();
                closeContainer();
            }
            case ' ', '\t', '\n', '\r' -> { }
            default -> token.append(c);
        }
    }

    private String take() {
        String t = token.toString();
        token.setLength(0);
        return t;
    }

    /** The plain value read so far (a string, number, true, false or null), if any, goes to its container. */
    private void plainValue() throws IOException {
        if (token.length() == 0) {
            return;
        }
        String raw = take();
        boolean string = raw.charAt(0) == '"';
        String value = string ? raw : literal(raw);
        String n = name;
        name = null;
        Frame f = stack.peek();
        if (f == null) {
            out.write(value);
            return;
        }
        boolean number = !string && !"true".equals(value) && !"false".equals(value) && !"null".equals(value);
        if (f.multiLine) {
            child(f, n);
            out.write(value);
            return;
        }
        f.allNumbers &= number;
        f.names.add(n);
        f.values.add(value);
        f.hasChildren = true;
        f.width += (n == null ? 0 : n.length() + 2) + value.length() + 2; // ", " (the last child's comma is taken off)
    }

    /** A number as the parsed tree printed it: a long as {@code Long.toString}, a decimal as {@code Double.toString}. */
    static String literal(String raw) {
        if ("true".equals(raw) || "false".equals(raw) || "null".equals(raw)) {
            return raw;
        }
        boolean decimal = raw.indexOf('.') >= 0 || raw.indexOf('e') >= 0 || raw.indexOf('E') >= 0;
        try {
            if (!decimal) {
                return Long.toString(Long.parseLong(raw));
            }
        } catch (NumberFormatException e) {
            // too long for a long: read as a double, as the reader does
        }
        try {
            double d = Double.parseDouble(raw);
            return Double.toString(d == 0 ? 0.0 : d); // the reader reads -0.0 as 0.0
        } catch (NumberFormatException e) {
            return raw;
        }
    }

    private void open(boolean object) throws IOException {
        String n = name;
        name = null;
        Frame parent = stack.peek();
        if (parent != null) {
            toMultiLine(parent); // a container inside: the parent is not flat
            child(parent, n);
        }
        stack.push(new Frame(object, parent == null ? 0 : parent.indent + 1));
    }

    private void closeContainer() throws IOException {
        Frame f = stack.pop();
        if (!f.hasChildren) {
            out.write(f.object ? "{}" : "[]");
            return;
        }
        if (!f.multiLine) {
            boolean oneLine = (!f.object && f.allNumbers) || f.width - 1 <= SINGLE_LINE_COLUMNS;
            if (oneLine) {
                out.write(f.object ? "{ " : "[ ");
                for (int i = 0; i < f.values.size(); i++) {
                    if (f.object) {
                        out.write(f.names.get(i));
                        out.write(": ");
                    }
                    out.write(f.values.get(i));
                    out.write(i + 1 < f.values.size() ? ", " : " ");
                }
                out.write(f.object ? '}' : ']');
                return;
            }
            toMultiLine(f);
        }
        out.write('\n');
        indent(f.indent - 1);
        out.write(f.object ? '}' : ']');
    }

    /** Writes the frame's opening and the plain values it held, one per line. */
    private void toMultiLine(Frame f) throws IOException {
        if (f.multiLine) {
            return;
        }
        f.multiLine = true;
        boolean had = f.hasChildren;
        f.hasChildren = false;
        out.write(f.object ? "{\n" : "[\n");
        for (int i = 0; i < f.values.size(); i++) {
            child(f, f.names.get(i));
            out.write(f.values.get(i));
        }
        f.hasChildren = had;
        f.names.clear();
        f.values.clear();
    }

    /** In a multi-line frame: the line break after the previous child, the indent and the name of the next one. */
    private void child(Frame f, String n) throws IOException {
        if (f.hasChildren) {
            out.write(",\n");
        }
        f.hasChildren = true;
        indent(f.indent);
        if (n != null) {
            out.write(n);
            out.write(": ");
        }
    }

    private void indent(int count) throws IOException {
        for (int i = 0; i < count; i++) {
            out.write('\t');
        }
    }

    @Override
    public void flush() throws IOException {
        out.flush();
    }

    @Override
    public void close() throws IOException {
        out.close();
    }
}
