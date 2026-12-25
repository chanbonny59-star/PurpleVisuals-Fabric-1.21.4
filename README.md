# Purple Visuals — Fabric 1.21.4

Purple Visuals is a client-side visual/HUD mod with a dark black-and-purple ClickGUI inspired by the general style of visual clients.

## Requirements
- Minecraft Java Edition 1.21.4
- Fabric Loader 0.16.10+
- Fabric API 0.119.4+1.21.4
- Java 21

## Build locally
Run `gradle build` (or use the included Gradle wrapper once generated). The JAR is written to `build/libs/`.

## In game
- Press **Right Shift** to open or close the ClickGUI.
- Click a category on the left and a module row to toggle it.
- Configuration is saved to `.minecraft/config/purplevisuals.properties`.

## Implemented in this starter version
- Dark/purple category ClickGUI
- Right Shift keybind
- Persistent module toggles
- Fullbright (client gamma)
- HUD: FPS, coordinates, keystrokes, armor durability, potion effects

## Planned module entries
Player ESP, China Hat, custom crosshair, Jump Circles, Trails, Motion Blur, Hands Shader, Better Glow, Hit Color, Damage Particles, Target Render, Hitboxes, Kill Effect, sound effects and ambience are listed in the GUI but their renderers are not implemented yet.

This is an original implementation; it does not include Soup Visuals code or assets.
