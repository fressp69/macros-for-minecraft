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

They are stored at `assets/minecraft_macros/sounds/ui/` inside this jar and at `src/main/resources/assets/minecraft_macros/sounds/ui/` in this project's [source repository](https://github.com/fressp69/macros-for-minecraft). They retain the upstream license: GNU Lesser General Public License version 3, with the Additional Terms Applicable to OneConfig version 1.1. The complete upstream license, including the GNU GPL supplement and Additional Terms, is included at `licenses/OneConfig-LICENSE.txt` in the jar and the same relative resource path in source.

The editor displays the required attribution on its screens, including dialogs. The original sound files are available in this repository without modification. Minecraft resource packs can replace the four `minecraft_macros:ui.*` events or their Ogg files. These asset license terms do not restrict modification or reverse engineering for debugging asset changes.

The original open/close/click/slider samples are unchanged. Playback gain is adjusted by the mod, and record/stop cues use the click effect at different playback pitches. No upstream music, ambient tracks, branding, icons or background artwork are included.

## Poppins

Copyright 2020 The Poppins Project Authors (https://github.com/itfoundry/Poppins).

`assets/minecraft_macros/font/poppins_regular.ttf` is the unmodified Poppins Regular font, obtained from [OneLauncher](https://github.com/Polyfrost/OneLauncher/tree/55ce4f8dc608076c14af052632876d8e7bb13f59/packages/oneclient_app/assets/fonts/Poppins) revision `55ce4f8dc608076c14af052632876d8e7bb13f59`. Poppins is licensed under the SIL Open Font License version 1.1, included at `licenses/Poppins-OFL.txt`. The font license applies to the font, independently of this mod's code.

## Visual reference

The blue/slate palette and rounded treatment reference OneLauncher's [PolyGlass Dark theme](https://github.com/Polyfrost/OneLauncher/blob/55ce4f8dc608076c14af052632876d8e7bb13f59/packages/oneclient_app/assets/themes/dark.json) and OneClient's in-game interface. The Java widgets, layout, shapes, line icons, gradients and animations are independently implemented for this mod with Minecraft drawing primitives.
