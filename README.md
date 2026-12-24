# JourneyMap

A client-only Fabric macro recorder, editor and profile key binder for **Minecraft 1.21.11**. The GUI reproduces OneConfig's **PolyGlass Dark** floating-shell proportions, sidebar arrangement, translucent charcoal surface values, blue selection treatment and rounded glass controls. The shell is centered within a 90% viewport envelope and retains visible background margins. My Macros, Profiles and Keybinds are sidebar pages. All widgets are drawn with Minecraft primitives; no GUI library, Kotlin, or Shadow plugin is used.

The Minecraft world or menu panorama is blurred **before** any shell, text, control or popup is drawn. The GUI itself stays sharp; Minecraft's background-blur setting controls whether that backdrop effect is enabled. Poppins typography and the exact OneConfig click/open/close/slider effects are included.

Sound and font licenses and attribution are included in the jar; see [THIRD_PARTY.md](THIRD_PARTY.md). The OneConfig attribution is also visible in the editor and its dialogs. The mod remains independent of OneConfig, with its own playback and editing code.

## Install

Use Java 21, Minecraft **1.21.11**, Fabric Loader **0.20.1 or newer**, and Fabric API **0.141.7+1.21.11**. Put `journeymap-1.21.11-6.0.0+fabric.jar` and Fabric API in that Minecraft installation's `mods` folder. This mod belongs on the client only.

The reproducible build pins Loader **0.20.1**, Fabric API **0.141.7+1.21.11**, Loom **1.14.10** (remapping plugin), Gradle **9.2.1**, and Java **21**. Dependencies were checked against [Fabric Loader metadata](https://meta.fabricmc.net/v2/versions/loader/1.21.11) and [Fabric Maven](https://maven.fabricmc.net/), and resolved by a local wrapper build. Mappings use `loom.officialMojangMappings()` for Minecraft 1.21.11; no Yarn mappings are used. See [Fabric's 1.21.11 guidance](https://fabricmc.net/2025/12/05/12111.html).

The Fabric mod ID is `journeymap`; its icon is the user-supplied `journeymap.png`. This remains the macro mod described here, and cannot be loaded alongside another mod with the same ID. Existing macro data continues to use `config/minecraft-macros/`.

## Controls

| Default | Action |
| --- | --- |
| End | Open editor |
| F8 | Stop recording and return to the editor |
| F9 | Panic: stop all playback and recording |
| Escape | Cancel a dialog, then close the editor |
| Ctrl+S | Save |
| Ctrl+Z / Ctrl+Y | Undo / redo timeline edits |

Change the three mod control keys with **Keybinds → Keys** or the sidebar's **Preferences** entry. Escape cancels key capture. Control keys take priority over macro and profile binds.

The GUI opener and other macro shortcuts are handled directly inside the mod and do not appear in Minecraft's **Options → Controls → Key Binds** menu. Existing configs using the old Right Shift default are migrated to End once; previously customized opener keys are preserved.

## Record and edit

1. Enter a world, open the editor with End, and select **New Macro**.
2. Click **Timing** to choose recorded delays, fixed default delays, or no delays. Click the default delay field to set milliseconds.
3. Click **Record**. The editor closes and records keyboard and mouse button edges during gameplay. Press F8 to stop and return. Recording appends to the current timeline and can be undone.
4. Add **Delay**, **Keyboard Function**, **Mouse Function**, or **Loop** rows from the left panel. Keyboard and mouse additions insert down/up pairs with the default delay between them. New rows go after the selected row, or at the end when no row is selected.
5. Double-click a row or click its `...` to edit its delay, input, or loop count. Right-click an input row to toggle down/up. Click `x` or press Delete to remove a row. Drag a row to reorder; drag near the top/bottom to scroll.
6. Loops insert a start at the insertion point and an end at the timeline end. The default count is two. Loops may nest up to 16 levels. Removing a loop boundary removes its matching boundary while retaining the body. Keep loop markers balanced when dragging; invalid timelines cannot be saved or played.
7. Save. The editor also saves when closing; failed saves are shown and leave the editor open.

The macro dropdown supports search and folder/name sorting in either direction. The `...` menu includes Add, Import, Rename, Duplicate, Export, Delete, and Folder. Set Folder to an existing or new name; blank means the root. Folders are logical groups rather than filesystem directories.

**Import** accepts the full path to an exported macro JSON file, up to 8 MB. It validates input codes, delay bounds, loop structure and step count, and assigns a new macro ID. **Export** writes the chosen plain filename inside `config/minecraft-macros/exports/`. Dialogs support typing, Backspace, Ctrl+V, and Ctrl+A to clear the field.

## Key binds and profiles

Open **Keybinds** in the sidebar, choose a profile, and click **+ Macro bind**. Click its trigger to capture a keyboard key or mouse button (Mouse 4 and 5 included), choose the macro, and choose:

- **Play Once:** one complete run per press.
- **Repeat while held:** repeat until the physical trigger is released.
- **Toggle:** repeat until the same trigger is pressed again.

Profiles contain independent sets of macro binds. Use the profile dropdown, `+`, Rename, Copy and Del to manage them. Switching profiles stops all active macros.

The sidebar's **Profiles** page displays global profile switches. **+ Profile key** creates a switch and opens that page. Set a trigger and its **To** profile. Leave it one-way to always select that profile, or set **Alternate** to a second profile: the key then switches between the two. For example, assign H to PvE, J to AFK, or assign J to alternate PvE/AFK. Profile switching is the fourth action, alongside the three playback modes.

Warnings identify collisions with Minecraft controls, other active-profile macro binds, global profile keys, and reserved mod control keys. Hover or click a warning for its full text. If conflicting triggers are retained, control keys have priority, followed by the first profile switch, followed by the first macro bind in list order. Bound trigger input is consumed by this mod. Different profiles may reuse a trigger.

## Playback behavior and timing

Playback injects keyboard and mouse button edges into Minecraft's raw input callbacks. Each edge is consumed through vanilla's control dispatcher before the next event, so remapped controls are honored and item-use releases happen before later slot changes. It does not call attack, jump, or other gameplay actions directly. Synthetic input bypasses the macro trigger layer, preventing a macro from triggering itself or other macros/profile switches.

Playback requires a loaded world, a player, a focused game window, a captured mouse and **no screen**. Opening inventory, chat, pause or any other screen, losing focus, disconnecting, changing profiles or pressing panic stops playback and releases owned inputs. Playback never resumes automatically. Shared keys remain held until the last macro releases them; a genuinely held physical control retains its physical ownership. An unmatched down edge is released at completion and at repeat-cycle boundaries.

Delays are integer **milliseconds** scheduled with a monotonic nanosecond clock and checked every rendered frame, independently of 50 ms game ticks. Due events are processed in recorded order, including slot 3 → click → slot 1 → click separated by a 1 ms delay. **Dispatch is bounded by client frames and stalls: a 1 ms delay does not promise 1 ms wall-clock precision.** Multiple overdue events can execute during the same frame, but each is consumed separately. Movement, attack cooldowns, item-use cooldowns and server rules still follow Minecraft's normal simulation. Very short movement taps between ticks may not produce movement.

Loops support 1–10,000 repetitions. Timelines permit 100,000 steps and delays up to 86,400,000 ms. A 4,096-operation frame budget prevents zero-delay loops from freezing the client; repeated cycles have a minimum 1 ms scheduling gap. Recordings capture key/button edges, not mouse motion, wheel scroll, text composition, or operating-system input outside Minecraft.

## Storage

All persistent data is UTF-8 JSON at `config/minecraft-macros/macros.json`, including profiles, binds, macros, folders and control keys. Saves use a temporary file and atomic replacement when supported. Invalid existing configs are preserved and reported instead of being overwritten; repair or move the invalid file while Minecraft is closed, then restart.

## Build and tests

PowerShell on this machine:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-21'
$env:GRADLE_USER_HOME = "$PWD/work/gradle-home"
./gradlew.bat build
./gradlew.bat runClientGameTest
```

On Linux/macOS, use a Java 21 `JAVA_HOME` and `./gradlew build`. The distributable is `build/libs/journeymap-1.21.11-6.0.0+fabric.jar`; the `-sources.jar` is for development. `runClient` launches a development client. Integration tests use Fabric's client gametest framework in an isolated generated flat world, and test sources are excluded from the distributable. Test screenshots are generated under `build/run/clientGameTest/`.

Unit tests cover 1 ms ordering, focus-loss cleanup, shared-key ownership, nested loops, bounded zero-delay repeats and invalid loop rejection. See `TESTING.md` for runtime results and manual checks.

## In-game acceptance checks

- **Setup:** launch the exact Minecraft version with Fabric and Fabric API. Open with End.
- **Playback:** bind a slot 3/down/up, left click/down/up, 1 ms delay, slot 1/down/up, left click/down/up sequence. Confirm clicks use the intended held items. Try remapping your Minecraft controls.
- **Editor:** create, rename, duplicate, folder-sort, search, drag, edit, undo/redo, save, export and import a macro. Restart Minecraft and confirm persistence. Record a short keyboard/mouse sequence in each delay mode and stop with F8.
- **Key binds:** check once, held and toggle modes, Mouse 4/5, multiple binds in a profile, H/J profile switches and a two-profile toggle. Confirm conflicts are readable.
- **Safety:** while holding a macro-generated movement key, open chat, inventory, pause, alt-tab, disconnect, switch profiles and press F9. Check that no macro-owned keys remain held, and nothing restarts on return. Make a macro emit its own trigger and confirm there is no recursion.
- **Polish:** try every available GUI scale, narrow/fullscreen windows, long names, folder names and long timelines. Check hover transitions, scroll clipping and click/record/stop sounds under your Minecraft UI sound settings.

Not affiliated with Polyfrost, Razer, or Mojang.
