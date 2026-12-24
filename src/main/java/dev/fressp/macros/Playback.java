package dev.fressp.macros;

import java.util.*;
import java.util.function.BooleanSupplier;
import static dev.fressp.macros.Model.*;

/** Main-thread monotonic scheduler. Called every rendered frame, never from a worker. */
public final class Playback {
    public record Input(boolean mouse, int code) { }
    public interface Sink { void send(Input input, boolean down); }
    private static final class Loop {
        final int start; int left;
        Loop(int start, int left) { this.start = start; this.left = left; }
    }
    private static final class Run {
        final String id; final Macro macro; final boolean repeat;
        final Set<Input> held = new HashSet<>();
        final Deque<Loop> loops = new ArrayDeque<>();
        int index; long due;
        Run(String id, Macro macro, boolean repeat, long now) { this.id = id; this.macro = Store.copy(macro); this.repeat = repeat; due = now; }
    }
    private final List<Run> runs = new ArrayList<>();
    private final Sink sink;
    private final BooleanSupplier allowed;
    public Playback(Sink sink, BooleanSupplier allowed) { this.sink = sink; this.allowed = allowed; }
    public boolean running(String id) { return runs.stream().anyMatch(r -> r.id.equals(id)); }
    public int size() { return runs.size(); }
    public boolean held(Input input) { return runs.stream().anyMatch(r -> r.held.contains(input)); }
    public void start(String id, Macro macro, boolean repeat, long now) {
        if (!allowed.getAsBoolean() || macro == null || macro.steps.isEmpty()) return;
        Store.validateMacro(macro);
        stop(id);
        runs.add(new Run(id, macro, repeat, now));
    }
    public void stop(String id) { for (Run r : new ArrayList<>(runs)) if (r.id.equals(id)) finish(r); }
    public void stopAll() { for (Run r : new ArrayList<>(runs)) finish(r); }
    private void finish(Run r) {
        if (!runs.remove(r)) return;
        for (Input input : new HashSet<>(r.held)) {
            r.held.remove(input);
            if (!held(input)) sink.send(input, false);
        }
    }
    public void pump(long now) {
        if (!allowed.getAsBoolean()) { stopAll(); return; }
        // Earliest deadline first across all macros. Budget prevents zero-delay loops freezing the client.
        for (int budget = 0; budget < 4096 && !runs.isEmpty(); budget++) {
            if (!allowed.getAsBoolean()) { stopAll(); return; }
            Run r = runs.stream().min(Comparator.comparingLong(v -> v.due)).orElseThrow();
            if (r.due > now) return;
            if (r.index >= r.macro.steps.size()) {
                if (!r.repeat) { finish(r); continue; }
                // Release at cycle boundaries, including macros with unpaired presses.
                for (Input input : new HashSet<>(r.held)) {
                    r.held.remove(input); if (!held(input)) sink.send(input, false);
                }
                r.index = 0; r.loops.clear();
                r.due = Math.max(r.due, now + 1_000_000L);
                continue;
            }
            Step s = r.macro.steps.get(r.index++);
            switch (s.type) {
                case DELAY -> r.due += s.ms * 1_000_000L;
                case LOOP_START -> r.loops.push(new Loop(r.index, s.count));
                case LOOP_END -> {
                    Loop loop = r.loops.peek();
                    if (loop == null) { finish(r); continue; }
                    if (--loop.left > 0) r.index = loop.start; else r.loops.pop();
                }
                case KEY, MOUSE -> {
                    Input input = new Input(s.type == Type.MOUSE, s.code);
                    if (s.down) { r.held.add(input); sink.send(input, true); }
                    else { r.held.remove(input); if (!held(input)) sink.send(input, false); }
                }
            }
        }
    }
}
