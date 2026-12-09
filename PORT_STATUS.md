# Saturn Client 1.21.11 port status (work in progress)

Branch: mc-1.21.11. The mod now COMPILES against Minecraft 1.21.11 (0 errors).
It has NOT been launched yet; no module has been runtime-tested.

## What was done
- Build retargeted: Loom 1.14, Mojang mappings, loader 0.18.1, Fabric API 0.141.3+1.21.11, Java 21.
- Input layer ported from SDL (26.x) to GLFW: dev/saturnclient/compat/Mouse.java, keybind polling via InputConstants.isKeyDown(window, key).
- Renderer rewritten as approximations on GuiGraphics (Renderer2D, SdfPipeline, TextRenderer, TexturePipeline, BlurRenderer):
  - rounded shapes are scanline fills, no anti-aliasing
  - text uses the vanilla font scaled (no Inter MSDF atlas)
  - blur/glass is a translucent tint fill, no real blur
  - shadows are no-ops
- Compat helpers in dev/saturnclient/compat/Compat.java (attack/swing packets, drag constants, view-projection matrix).
- Dozens of API renames (packets, components, Gui vs Hud, Screen.render*, EditBox ctor, interpolation, motion packets, BlocksAttacks, BedRule, swing animation...).

## Removed (26.x-only tech, in docs/port-removed/ for reference)
World-render features that used the 26.x level-render-state / post-effect pipeline:
ESP (all modes), TotemPopChams, HitEffects, Waypoints + ChatWaypoints, Fog, AnimeSky, Ambience, WetFloor,
Place, BlockHighlight, HandShaders, Cape (+cloth physics), Cinematic/Observatory menu, MenuText, MenuBackdrop,
MenuAudioManager, StreamProof mixins, nametag mixins, first-person view mixins, Hud mixins (crosshair/effects/streamproof),
GuiRenderer/GuiGraphicsExtractor/LevelRenderer/GameRenderer mixins, GlowSettings/ShaderKernels/PostEffectUtils/FogPass.

Some of these may be re-implementable on 1.21.11 (Fabric world-render events, Gui hooks); ESP and trajectory are the top candidates.

## Approximated (works but visually degraded)
ClickGUI and HUD rendering, text, icons, glass panels (see above).

## Not yet verified
- Mixin targets only resolve at runtime; several may be wrong for 1.21.11.
- Nothing has been launched: no game-load test, no module toggles, no visual check (no GPU here).
