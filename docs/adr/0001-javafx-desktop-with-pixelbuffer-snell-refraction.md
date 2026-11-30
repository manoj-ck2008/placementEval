# ADR 0001: JavaFX 21 Desktop Shell with PixelBuffer Snell Refraction and RK4 Springs

## Status
Accepted

## Context
Meridian Placement Eval is a standalone Java 21 desktop application requiring high-craft interactive UX (Obsidian Copper Atelier palette, fluid spring transitions, gooey liquid navigation indicator, and optical refractive glass chrome) while avoiding fragile third-party Gradle plugins on Gradle 9.4.1 or native JNI shader dependencies that complicate cross-platform Windows/macOS/Linux execution.

## Decision
1. **Standard Gradle Plugins + OpenJFX 21**: Use Gradle's built-in `java` and `application` plugins with explicit Maven Central `org.openjfx:javafx-*` dependencies resolved by host OS classifier (`win`, `mac`, `mac-aarch64`, `linux`) and passed via `--module-path` on `run` and `test`.
2. **Pure Java PixelBuffer Snell Refraction**: Implement `RefractiveGlassPane` using JavaFX `WritableImage` backed by a reusable `PixelBuffer<IntBuffer>` (zero per-frame heap allocations). Precompute an aspect-corrected rounded-box SDF and inward surface normal LUT on resize, and evaluate convex lens magnification, 3-tap Snell RGB chromatic dispersion (`nR = 1.012`, `nG = 1.018`, `nB = 1.024`), and pointer-reactive Burnished Copper / Warm Ivory Fresnel rims. Provide a clean translucent fallback when reduced-motion or headless rendering is active.
3. **RK4 Damped Harmonic Springs**: Drive all interactive movement (`GooeyNavRail`, `GooeyTabStrip`, modal scale entrances, countdown state color transitions) through `SpringPhysicsEngine` using fixed-substep RK4 integration inside JavaFX `AnimationTimer`, rather than linear or logarithmic timelines.
4. **Anti-Slop Craft**: Bundle SIL-OFL `Fraunces`, `Manrope`, and `JetBrains Mono` locally in `src/main/resources/fonts/`, enforce concentric corner radii (`ConcentricRadius`), and author all icons via `SVGPath` vector geometry (`VectorIcons`).

## Consequences
- Zero external shader DLLs, WebView wrappers, or third-party JavaFX Gradle plugin incompatibilities on Gradle 9.4.1.
- Physics and SDF refraction math are 100% deterministic and unit-testable in pure JUnit 5 without requiring a live GPU window.
