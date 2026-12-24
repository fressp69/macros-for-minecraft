package dev.fressp.macros;

import java.util.*;

public final class Model {
    public enum Type { DELAY, KEY, MOUSE, LOOP_START, LOOP_END }
    public enum Mode { ONCE, HELD, TOGGLE }
    public static final class Step {
        public Type type = Type.DELAY;
        public int code;
        public boolean down;
        public long ms = 40;
        public int count = 2;
        public Step() { }
        public Step(Type type, int code, boolean down, long ms) {
            this.type = type; this.code = code; this.down = down; this.ms = ms;
        }
    }
    public static final class Macro {
        public String id = UUID.randomUUID().toString();
        public String name = "New Macro";
        public String folder = "";
        public long defaultDelay = 40;
        public List<Step> steps = new ArrayList<>();
    }
    public static final class Bind {
        public String id = UUID.randomUUID().toString();
        public boolean mouse;
        public int code = -1;
        public String macroId = "";
        public Mode mode = Mode.ONCE;
    }
    public static final class Profile {
        public String id = UUID.randomUUID().toString();
        public String name = "Default";
        public List<Bind> binds = new ArrayList<>();
    }
    public static final class Switch {
        public boolean mouse;
        public int code = -1;
        public String first = "";
        public String second = "";
    }
    public static final class Config {
        public int schema = 1;
        public List<Macro> macros = new ArrayList<>();
        public List<Profile> profiles = new ArrayList<>();
        public List<Switch> switches = new ArrayList<>();
        public String activeProfile = "";
        public String selectedMacro = "";
        public int keyDefaultsVersion = 1;
        public int editorKey = 269, stopRecordKey = 297, panicKey = 298;
    }
    private Model() { }
}
