package dev.fressp.macros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;
import dev.fressp.macros.mixin.*;
import java.util.*;
import static dev.fressp.macros.Model.*;

public final class MacrosClient implements ClientModInitializer {
    public static MacrosClient INSTANCE;
    public Store store;
    public Playback playback;
    private final Set<Playback.Input> physical = new HashSet<>();
    private final Set<Playback.Input> recordedHeld = new HashSet<>();
    public boolean synthetic;
    public Macro recording;
    public int delayMode;
    private long lastRecord;
    private boolean reopen;
    private MacroScreen recordingScreen;
    public String notice = "";
    private Minecraft mc() { return Minecraft.getInstance(); }
    @Override public void onInitializeClient() {
        // Raw input hooks keep these shortcuts out of Minecraft's Controls menu.
        INSTANCE = this;
        store = new Store(FabricLoader.getInstance().getConfigDir().resolve("minecraft-macros"));
        playback = new Playback(this::send, this::allowed);
    }
    public boolean allowed() {
        Minecraft m = mc();
        return m.level != null && m.player != null && m.screen == null && m.isWindowActive() && m.mouseHandler.isMouseGrabbed();
    }
    private void send(Playback.Input input, boolean down) {
        // Keep a physically held control down when a macro releases its ownership.
        if (!down && physical.contains(input) && allowed()) return;
        boolean previousSynthetic = synthetic;
        synthetic = true;
        try {
            int action = down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE;
            long window = mc().getWindow().handle();
            if (input.mouse()) ((MouseAccess) mc().mouseHandler).macros$button(window, new MouseButtonInfo(input.code(), modifiers()), action);
            else ((KeyboardAccess) mc().keyboardHandler).macros$key(window, action, new KeyEvent(input.code(), GLFW.glfwGetKeyScancode(input.code()), modifiers()));
            // Consume each raw edge through vanilla before a later event can change the slot.
            if (allowed()) ((MinecraftAccess) mc()).macros$consumeInput();
        } finally { synthetic = previousSynthetic; }
    }
    private int modifiers() {
        int mods = 0;
        if (held(340) || held(344)) mods |= GLFW.GLFW_MOD_SHIFT;
        if (held(341) || held(345)) mods |= GLFW.GLFW_MOD_CONTROL;
        if (held(342) || held(346)) mods |= GLFW.GLFW_MOD_ALT;
        if (held(343) || held(347)) mods |= GLFW.GLFW_MOD_SUPER;
        return mods;
    }
    private boolean held(int code) {
        Playback.Input input = new Playback.Input(false, code);
        return physical.contains(input) || playback.held(input);
    }
    public void frame() {
        if (playback == null) return;
        if (!allowed()) interrupt();
        playback.pump(System.nanoTime());
        if (reopen && mc().isWindowActive()) { reopen = false; openEditor(); }
    }
    public void interrupt() {
        if (playback == null) return;
        physical.clear();
        playback.stopAll();
        if (recording != null) stopRecording(false);
    }
    public boolean input(boolean mouse, int code, int action) {
        if (synthetic || playback == null || code < 0) return false;
        Playback.Input input = new Playback.Input(mouse, code);
        boolean down = action == GLFW.GLFW_PRESS;
        boolean fresh = down && physical.add(input);
        if (action == GLFW.GLFW_RELEASE) physical.remove(input);
        if (!mouse && code == store.config.panicKey) {
            if (fresh) { interrupt(); notice = "All macros stopped"; sound(0.6f); }
            return true;
        }
        if (!mouse && code == store.config.stopRecordKey && recording != null) {
            if (fresh) stopRecording(true);
            return true;
        }
        if (!mouse && code == store.config.editorKey) {
            if (fresh) { interrupt(); openEditor(); }
            return true;
        }
        if (recording != null && allowed() && action != GLFW.GLFW_REPEAT) {
            long now = System.nanoTime();
            if (delayMode != 2 && !recording.steps.isEmpty()) recording.steps.add(new Step(Type.DELAY, 0, false,
                delayMode == 1 ? recording.defaultDelay : Math.max(0, (now - lastRecord) / 1_000_000L)));
            recording.steps.add(new Step(mouse ? Type.MOUSE : Type.KEY, code, down, 0));
            if (down) recordedHeld.add(input); else recordedHeld.remove(input);
            lastRecord = now;
            if (recording.steps.size() >= 99000) stopRecording(true);
            return false;
        }
        if (action == GLFW.GLFW_RELEASE && playback.held(input)) {
            // A physical release must not cancel another macro's ownership.
            return onBinding(input, false, true) || playback.held(input);
        }
        if (recording == null && allowed()) return onBinding(input, fresh, action == GLFW.GLFW_RELEASE);
        return false;
    }
    private boolean onBinding(Playback.Input input, boolean press, boolean release) {
        if (press) {
            for (Switch s : store.config.switches) {
                if (s.code == input.code() && s.mouse == input.mouse()) {
                    String next = store.config.activeProfile.equals(s.first) && !s.second.isBlank() ? s.second : s.first;
                    switchProfile(next); return true;
                }
            }
        }
        for (Bind b : store.active().binds) {
            if (b.code != input.code() || b.mouse != input.mouse()) continue;
            if (release && b.mode == Mode.HELD) playback.stop(b.id);
            if (press) {
                if (b.mode == Mode.TOGGLE && playback.running(b.id)) playback.stop(b.id);
                else {
                    try { playback.start(b.id, store.macro(b.macroId), b.mode != Mode.ONCE, System.nanoTime()); }
                    catch (IllegalArgumentException e) { notice = "Cannot play macro: " + e.getMessage(); }
                }
            }
            return true;
        }
        return false;
    }
    public void switchProfile(String id) {
        if (store.config.profiles.stream().noneMatch(p -> p.id.equals(id))) return;
        playback.stopAll(); store.config.activeProfile = id; store.save();
        notice = "Profile: " + store.active().name;
        if (mc().player != null) mc().player.displayClientMessage(net.minecraft.network.chat.Component.literal(notice), true);
        sound(1.1f);
    }
    public void startRecording(Macro macro, int mode) {
        if (mc().level == null || !mc().isWindowActive()) { notice = "Enter a world to record"; return; }
        playback.stopAll(); delayMode = mode;
        recordingScreen = mc().screen instanceof MacroScreen screen ? screen : null;
        mc().setScreen(null);
        recording = macro; lastRecord = System.nanoTime(); recordedHeld.clear(); sound(1.4f);
    }
    public void stopRecording(boolean open) {
        if (recording == null) return;
        for (Playback.Input input : recordedHeld) recording.steps.add(new Step(input.mouse() ? Type.MOUSE : Type.KEY, input.code(), false, 0));
        recordedHeld.clear(); recording = null; store.save(); sound(0.7f); reopen = open;
        notice = "Recording saved";
    }
    public void openEditor() {
        MacroScreen screen = recordingScreen;
        recordingScreen = null;
        mc().setScreen(screen == null ? new MacroScreen(this) : screen);
    }
    public void sound(float pitch) { mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch)); }
}
