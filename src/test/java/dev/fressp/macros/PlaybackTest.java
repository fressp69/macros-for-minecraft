package dev.fressp.macros;

import org.junit.jupiter.api.Test;
import java.util.*;
import static dev.fressp.macros.Model.*;
import static org.junit.jupiter.api.Assertions.*;

class PlaybackTest {
    private Macro sequence() {
        Macro m = new Macro();
        m.steps.add(new Step(Type.KEY, 51, true, 0));
        m.steps.add(new Step(Type.KEY, 51, false, 0));
        m.steps.add(new Step(Type.MOUSE, 0, true, 0));
        m.steps.add(new Step(Type.MOUSE, 0, false, 0));
        m.steps.add(new Step(Type.DELAY, 0, false, 1));
        m.steps.add(new Step(Type.KEY, 49, true, 0));
        m.steps.add(new Step(Type.KEY, 49, false, 0));
        m.steps.add(new Step(Type.MOUSE, 0, true, 0));
        m.steps.add(new Step(Type.MOUSE, 0, false, 0));
        return m;
    }
    @Test void preservesSlotClickOrderAtOneMillisecond() {
        List<String> events = new ArrayList<>();
        Playback p = new Playback((i, d) -> events.add(i.code()+":"+d), () -> true);
        p.start("a", sequence(), false, 0); p.pump(0);
        assertEquals(List.of("51:true", "51:false", "0:true", "0:false"), events);
        p.pump(999999); assertEquals(4, events.size());
        p.pump(1000000);
        assertEquals(List.of("51:true", "51:false", "0:true", "0:false", "49:true", "49:false", "0:true", "0:false"), events);
        assertEquals(0, p.size());
    }
    @Test void focusLossReleasesAllOwnership() {
        boolean[] allowed = {true}; List<Boolean> events = new ArrayList<>();
        Playback p = new Playback((i, d) -> events.add(d), () -> allowed[0]);
        Macro m = new Macro(); m.steps.add(new Step(Type.KEY, 87, true, 0)); m.steps.add(new Step(Type.DELAY, 0, false, 1000));
        p.start("a", m, true, 0); p.pump(0); allowed[0] = false; p.pump(1);
        assertEquals(List.of(true, false), events); assertEquals(0, p.size());
    }
    @Test void nestedLoopsAndZeroDelayRepeatAreBounded() {
        List<Boolean> events = new ArrayList<>();
        Playback p = new Playback((i, d) -> events.add(d), () -> true);
        Macro m = new Macro(); m.steps.add(new Step(Type.LOOP_START, 0, false, 0));
        m.steps.add(new Step(Type.LOOP_START, 0, false, 0));
        m.steps.add(new Step(Type.KEY, 65, true, 0)); m.steps.add(new Step(Type.KEY, 65, false, 0));
        m.steps.add(new Step(Type.LOOP_END, 0, false, 0)); m.steps.add(new Step(Type.LOOP_END, 0, false, 0));
        p.start("a", m, true, 0); p.pump(0);
        assertEquals(8, events.size()); assertEquals(1, p.size());
        p.pump(1); assertEquals(8, events.size()); p.stopAll();
    }
    @Test void sharedKeyReleasesAfterLastOwner() {
        List<Boolean> events = new ArrayList<>();
        Playback p = new Playback((i,d) -> events.add(d), () -> true);
        Macro m = new Macro(); m.steps.add(new Step(Type.KEY, 87, true, 0)); m.steps.add(new Step(Type.DELAY, 0, false, 1000));
        p.start("a", m, false, 0); p.start("b", m, false, 0); p.pump(0);
        p.stop("a"); assertEquals(List.of(true, true), events);
        p.stop("b"); assertEquals(List.of(true, true, false), events);
    }
    @Test void rejectsBrokenLoops() {
        Macro m = new Macro(); m.steps.add(new Step(Type.LOOP_END, 0, false, 0));
        assertThrows(IllegalArgumentException.class, () -> Store.validateMacro(m));
    }
}
