# Numera Calc v1.0 — Signed Release APK & QA Checklist

## 1. Run Full Automated Mathematical QA Suite (320+ Cases)
```bash
./gradlew testDebugUnitTest testReleaseUnitTest
```
Executes:
- `MathEngineTest.kt` (Exact radicals, fractions, FORMAT cycling, AST cursor, `f(x)/g(x)`)
- `Phase2EnginesTest.kt` (Gauss-Kronrod, Central Diff, Linear/Poly/Numeric solvers, Inequalities, Complex, Base-N)
- `Phase3EnginesTest.kt` (Matrix, Vector, 1-Var/2-Var Statistics, Distributions, Spreadsheet DAG, Ratio, Math Box)
- `ComprehensiveQaTest.kt` (320+ cases across all 13 modes, 540+ CATALOG items, 47 CODATA constants, 40 unit conversions, `tan(90°)`, `ln(0)`, `0^0`, negative square roots, `10^±99` overflow/underflow, zero floating-point drift)

## 2. Generate Your Private Release Keystore (Never Commit to Git)
**macOS / Linux:**
```bash
chmod +x scripts/generate-release-keystore.sh
./scripts/generate-release-keystore.sh numera-release.jks numera-release
```
**Windows:**
```bat
scripts\generate-release-keystore.bat
```
Then copy `keystore.properties.template` to `keystore.properties` (already ignored in `.gitignore`) and enter your passwords.

## 3. Build R8-Minified Signed Release Binary
```bash
./gradlew assembleRelease   # Outputs app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease     # Outputs app/build/outputs/bundle/release/app-release.aab
```

## 4. Physical Device Clean-Install Verification
Install `app-release.apk` cleanly on at least two physical Android devices (e.g., compact 5.5" screen + tall 20:9 phone) and verify:
- [ ] Cold launch & 2D textbook rendering under R8 minification (zero crashes).
- [ ] `CATALOG` search finds 540+ entries, 47 CODATA constants, and 40 unit conversions.
- [ ] `TOOLS` bottom sheet adapts across Calculate, Statistics, Spreadsheet, Matrix, and Table.
- [ ] Interactive 2D Grapher pinch-to-zoom, pan, and tap-to-trace from Table, Equation, and Statistics.
- [ ] Multi-replay History search and tap-to-copy work after app restart (Room + DataStore intact under R8).
