# Third-party assets and visual references

The macro editor is implemented with Minecraft drawing/input APIs. No OneConfig or OneLauncher GUI library is linked or bundled. Polyfrost has not endorsed this project; its names are used for asset attribution and to identify the visual references.

## OneConfig UI interaction sounds

Powered by OneConfig - get OneConfig from the original creators at https://polyfrost.org/oneconfig

Copyright (C) 2021-2026 Polyfrost Inc. and contributors.

The following **unmodified nonmusical sound-effect files** are redistributed from [Polyfrost/OneConfig](https://github.com/Polyfrost/OneConfig/tree/a1af6e628552bf50ff400eb7ad1dc69de4e502bc/minecraft/src/main/resources/assets/oneconfig/sounds/ui), revision `a1af6e628552bf50ff400eb7ad1dc69de4e502bc`:

- `click.ogg`
- `open.ogg`
- `close.ogg`
- `slider.ogg`

They are stored at `assets/journeymap/sounds/ui/` inside this jar and at `src/main/resources/assets/journeymap/sounds/ui/` in this project's [source repository](https://github.com/fressp69/macros-for-minecraft). They retain the upstream license: GNU Lesser General Public License version 3, with the Additional Terms Applicable to OneConfig version 1.1. The complete upstream license, including the GNU GPL supplement and Additional Terms, is included at `licenses/OneConfig-LICENSE.txt` in the jar and the same relative resource path in source.

The editor displays the required attribution on its screens, including dialogs. The original sound files are available in this repository without modification. Minecraft resource packs can replace the four `journeymap:ui.*` events or their Ogg files. These asset license terms do not restrict modification or reverse engineering for debugging asset changes.

The original open/close/click/slider samples are unchanged. Playback gain is adjusted by the mod, and record/stop cues use the click effect at different playback pitches. No upstream music, ambient tracks, branding, icons or background artwork are included.

## Poppins

Copyright 2020 The Poppins Project Authors (https://github.com/itfoundry/Poppins).

`assets/journeymap/font/poppins_regular.ttf` and `poppins_semibold.ttf` are the unmodified Poppins Regular and SemiBold fonts, obtained from [OneLauncher](https://github.com/Polyfrost/OneLauncher/tree/55ce4f8dc608076c14af052632876d8e7bb13f59/packages/oneclient_app/assets/fonts/Poppins) revision `55ce4f8dc608076c14af052632876d8e7bb13f59`. Poppins is licensed under the SIL Open Font License version 1.1, included at `licenses/Poppins-OFL.txt`. The font license applies to the font, independently of this mod's code.

## Visual reference

The floating window follows OneConfig's [Shell](https://github.com/Polyfrost/OneConfig/blob/a1af6e628552bf50ff400eb7ad1dc69de4e502bc/modules/internal/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/shell/Shell.kt) and [Sidebar](https://github.com/Polyfrost/OneConfig/blob/a1af6e628552bf50ff400eb7ad1dc69de4e502bc/modules/internal/src/main/kotlin/org/polyfrost/oneconfig/internal/ui/components/Sidebar.kt) arrangement. Numerical design values were read from Polyfrost's published `org.polyfrost.design:design-ui:0.1.1` source archive, including the PolyGlass Dark preset in `internal/themes/Impls.kt` and the 1391×700 shell / 0.9 edge-margin values in `internal/themes/Provider.kt`. Layout units are halved in this Java renderer (696×350 shell, 132 sidebar) and uniformly scaled to the viewport. The preset uses page `#8C16181D`, sidebar `#99121419`, controls `#7322252C`, border `#14FFFFFF`, white text and a blue accent. Java widgets and input handling remain implemented with Minecraft drawing primitives; no Compose or design-ui binaries are bundled.
