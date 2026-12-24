package dev.fressp.macros;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Unmodified OneConfig interaction effects; see bundled licenses and THIRD_PARTY.md. */
public final class UiSounds {
    private static void play(String name, float pitch, float volume) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("minecraft_macros", "ui." + name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
    public static void click() { play("click", 1f, .55f); }
    public static void open() { play("open", 1f, .4f); }
    public static void close() { play("close", 1f, .4f); }
    public static void tick() { play("slider", 1f, .4f); }
    public static void record() { play("click", 1.15f, .6f); }
    public static void stop() { play("click", .85f, .6f); }
    private UiSounds() { }
}
