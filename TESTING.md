# Verification

Test environment: Windows, Java 21, Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Loom 1.14.10, Gradle wrapper 9.2.1.

`gradlew.bat build` completed successfully. Nine JUnit tests passed with zero failures or errors. Five cover playback scheduling:

- 1 ms slot/key/click event ordering and deadline handling.
- Focus-loss release and cancellation.
- Shared held-key ownership across simultaneous runs.
- Nested loops and bounded zero-delay repeating playback.
- Rejection of unbalanced loop markers.

Four config tests cover the End default, one-time migration from the old Right Shift default with macro preservation, retention of existing custom keys, and retention of later key customizations.

`gradlew.bat runClientGameTest` runs a real Minecraft client and integrated server in a generated flat world under `build/run/clientGameTest`. It passed the following runtime assertions:

- End opens the editor through Minecraft's actual input callback.
- Fabric loads the mod as `journeymap` and resolves its user-supplied icon from `assets/journeymap/icon.png`.
- Right Shift no longer opens the editor on a new install.
- No macro shortcut is registered in Minecraft's Controls key-binding list.
- A slot 3 / left-click / 1 ms / slot 1 / left-click macro calls vanilla's click handler with selected-slot indices `[2, 0]`, preserving the requested order.
- Remapping slot 3 to Z makes a raw Z macro select slot 3.
- Held-mode trigger release releases W and stops playback.
- Toggle mode survives trigger release and stops on the next press.
- Once mode survives trigger release, finishes, and releases its held key.
- Window focus loss stops all playback and releases W.
- Opening chat stops all playback and releases W.
- Panic stops all playback and releases W, including physical/macro input overlap.
- A shared profile switch key alternates Default and AFK.
- Mouse 4 and Mouse 5 start and stop held playback.
- A synthetic trigger does not recursively start another macro.
- JSON reload preserves macros, key binds and profile switch bindings.
- Recorded, fixed and no-delay recording modes capture down/up edges. Fixed delays equal the configured 40 ms and no-delay mode omits delay steps. F8 returns to the editor.
- A mouse click mapped through the glass GUI's scaled coordinates adds a Delay row, and Undo/Redo restores the expected timeline states.

Screenshots of the empty/populated editor, Keybinds, Profiles and profile chooser were generated and visually inspected at 854×480 and 1280×720. GUI scales 1 and 2 were exercised with the same floating-window proportions. Fullscreen testing of every available scale remains a manual check.

The floating PolyGlass Dark redesign generates editor, Keybinds, Profiles and profile-chooser screenshots. Its 696×350 logical shell is centered within 90% of the viewport, with a 132-unit sidebar. Runtime assertions verify visible margins on all four sides and click coordinates that account for both translation and scaling. Blur is submitted once before all GUI draw strata; screenshots check that the background is blurred while text and controls remain sharp. Poppins and the OneConfig click/open/close/slider assets load through Minecraft resources; the four effect files' Git blob hashes match upstream exactly. Required OneConfig attribution is drawn after overlays so it remains visible in dialogs. License texts are packaged in `licenses/`, with details in `THIRD_PARTY.md`. Sound audibility under the user's device/volume settings remains a manual check.

A separate development client reached the main menu without mod or mixin errors. Development clients report expected offline-session/Realms authentication messages; the tests use local singleplayer only.

## Remaining manual acceptance checks

Use the checklist in `README.md`. In particular, physically test alt-tab, inventory, pause, disconnect and multiplayer behavior; drag/reorder and all menu operations; long timelines/names/folders; every available fullscreen GUI scale; and sound audibility under your own Minecraft settings. Chat and focus-loss state transitions are automated, but no claim is made that physical alt-tab or every possible Minecraft screen has been manually exercised.

Millisecond storage and event ordering are verified. Wall-clock 1 ms dispatch precision is not guaranteed: dispatch runs on Minecraft's main thread once per rendered frame, and server simulation, cooldowns and client stalls retain their normal effects.
