# Numera Calc — Phase 4 (v1.0 Signed Release Project)

Production-ready Android scientific calculator (`versionName = "1.0.0"`, `versionCode = 4`, `minSdk = 24`, `targetSdk = 35`) housing all 13 modes, searchable CATALOG, context-aware TOOLS, Interactive 2D Grapher, multi-replay History, 320+ automated QA cases, and R8-hardened signed release configuration.

## What's New in Phase 4 (`v1.0.0`)
1. **CATALOG & Context-Aware TOOLS (`CatalogDatabase.kt`, `CatalogDialog.kt`, `ToolsSheet.kt`)**
   - Searchable **540+ entry CATALOG** spanning all 13 modes, hyperbolic/trig functions, calculus, formulas, SI prefixes, **47 CODATA scientific constants** (`c₀, h, ħ, G, N_A, k, R, ...`), and **40 metric/imperial unit conversions** with live interactive conversion.
   - Dynamic **TOOLS** bottom sheet adapting its actions to the active mode (`Sort Data` / `Plot Scatter` in Statistics, `Fill Formula` / `Recalculate` in Spreadsheet, `Define Matrix` / `Identity` in Matrix, etc.).
2. **Mobile-Native Enhancements (`InteractiveGrapher.kt`, `Dialogs.kt`, `CalculatorScreen.kt`)**
   - **Interactive 2D Grapher:** Jetpack Compose `Canvas` with pinch-to-zoom, 2D pan, tap-to-trace `(x, y)` readout, curve overlays, scatter points, and root/extrema markers—launched directly from Table, Equation, Inequality, Statistics, and Calculate TOOLS.
   - **Multi-Replay History:** Persistent Room history with real-time expression/result search and one-tap clipboard copy.
   - **Responsive Multi-Device Layout:** `BoxWithConstraints` scales cleanly across 5.5" phones, 20:9 tall screens, and Android tablets (`DevicePreviews.kt`), plus Matrix & Vector stores hoisted into `CalculatorViewModel` to persist across mode switches.
3. **Automated Mathematical QA & Hardening (`ComprehensiveQaTest.kt`, `BigMath.kt`)**
   - **320+ automated JUnit test cases** across all 13 modes verifying `tan(90°)`, `ln(0)`, `0^0`, negative square roots (Real vs. Complex), singular matrices, `10^±99` overflow/underflow guards, and exact zero-drift trig (`sin(180°) = 0`).
4. **R8 Minification & Signed Release Configuration**
   - `isMinifyEnabled = true`, `isShrinkResources = true`, tuned `app/proguard-rules.pro`, safe `keystore.properties` / environment-variable `signingConfigs`, `.gitignore`, and keystore generation scripts (`scripts/generate-release-keystore.sh` & `.bat`). See `RELEASE_CHECKLIST.md` for build commands.
