# Ticket 05: Obsidian Copper Theme, RK4 Spring Physics & Snell Refractive Glass

- **Status**: `ready-for-agent`
- **Triage Label**: `ui-craft`
- **Blocked by**: `Phase 0`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/theme/**`
- `src/main/java/com/agrelius/placementeval/ui/physics/**`
- `src/main/java/com/agrelius/placementeval/ui/shader/**`
- `src/main/resources/styles/**`
- `src/test/java/com/agrelius/placementeval/ui/**`

## Java Rubric Coverage
- **Unit 1 & 4**: 1D `int[]` / `float[]` arrays in `PixelBuffer<IntBuffer>` refraction LUTs, `TimerUrgencyState` enum colors.
- **JavaFX GUI (6/6)**: Custom CSS styling, bundled typography (`Fraunces`, `Manrope`, `JetBrains Mono`), `SVGPath` vector iconography, `AnimationTimer` physics loop.

## Acceptance Criteria
1. Implement `ObsidianCopperTokens` (exact palette `#070709`, `#0E0E12`, `#15151B`, `#1D1C24`, `#D98A4E`, `#F0B07B`, `#8E5327`, `#F4EFE6`, `#A8A095`, `#3DD68C`, `#F2B84B`, `#FF5D73`), `FontRegistry` loading all bundled SIL-OFL TTFs, `ConcentricRadius` (`Math.max(0.0, outer - padding)`), and `obsidian-copper.css`.
2. Implement `VectorIcons` providing crisp `SVGPath` icons (zero Unicode emojis, zero external icon files).
3. Implement `SpringPhysicsEngine` with `SPRING_BOUNCY`, `SPRING_SNAPPY`, `SPRING_GENTLE`, and `SPRING_GOOEY` presets using fixed-substep RK4 integration (zero NaN/divergence under extreme `dt`).
4. Implement `AmbientObsidianBackdrop` and `RefractiveGlassPane` using reusable `PixelBuffer<IntBuffer>`, aspect-corrected rounded-box SDF bevel normal LUT, 3-tap Snell RGB dispersion (`nR=1.012, nG=1.018, nB=1.024`), convex lens magnification, pointer-reactive Copper/Ivory Fresnel rim, and clean reduced-motion/headless fallback.
5. Write unit tests verifying RK4 convergence/stability, `ConcentricRadius` invariants, and SDF bevel normal & dispersion math.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.ui.*"
```
