# Pele Mermaid Preview

An IntelliJ Platform plugin that renders [Mermaid](https://mermaid.js.org) diagrams with
[Pele](https://pele.run) in an embedded browser (JCEF).

- `.mmd` / `.mermaid` files open in a split editor: text on the left, a live Pele preview on the right.
- ```` ```mermaid ```` fences render with Pele in the Markdown preview.
- Builds on JetBrains' bundled Mermaid plugin: its highlighting and completion stay, and Pele
  replaces only its previews.
- Colors and fonts follow the IDE's editor color scheme, and change with it.
- Layout (Settings → Tools → Pele Mermaid): in a narrow pane Pele runs a wide diagram top to
  bottom. Turn that off to keep the written direction, or set the width below which it happens
  (default 640 px). Applies to both previews; an open Markdown preview picks it up when reopened.
- Export (toolbar of the `.mmd` editor): Save as SVG or Copy as SVG, in Pele's light colors or
  the current theme (with the editor background). Exports are standalone: colors, fonts and
  corner radii are resolved, so no CSS variables or `color-mix()`. They also keep the written
  layout direction at their natural size, however narrow the preview pane is.

Targets IntelliJ Platform 2026.2+ (build 262).

## Develop

```sh
./gradlew runIde        # start a sandbox IDE with the plugin; open samples/
./gradlew buildPlugin   # build/distributions/pele-mermaid-<version>.zip
./gradlew check         # IDE tests and browser tests
./gradlew verifyPlugin  # Plugin Verifier against IntelliJ IDEA 2026.3
```

## Tests

- `src/test/kotlin/`: IDE tests (IntelliJ test framework, JCEF off): how Mermaid files open,
  the theme the preview gets, the page it loads, the export actions, the layout setting.
- `browser-tests/`: the bundled scripts in headless Chrome (Node 20+, Google Chrome installed or
  `CHROME=/path/to/chrome`). `preview.test.js` drives `preview.html` as the editor does;
  `markdown.test.js` runs `markdown.js` against the Markdown preview's own DOM patching;
  `export.test.js` opens exported SVGs on their own, as a viewer would. They load the scripts
  from `build/resources/main/`, so run `./gradlew processResources` before `npm test` in
  `browser-tests/`; `./gradlew check` does both.

## Layout

- `src/main/kotlin/pele/mermaid/`: split editor, JCEF preview, IDE → Pele theme.
- `src/main/kotlin/pele/mermaid/settings/`: the layout setting and its settings page; previews get it as `window.peleLayout`.
- `src/main/kotlin/pele/mermaid/export/`: Save / Copy as SVG actions; the preview page draws the SVG (`peleExportSvg` in `preview.js`).
- `src/main/kotlin/pele/mermaid/markdown/`: Markdown preview extension (optional dependency). It only adds scripts; `markdown.js` finds ```` ```mermaid ```` fences in the preview's own HTML.
- `src/main/resources/pele/`: `preview.html` + `preview.js`, `markdown.js`.

## Pele

Pele (MIT) is a build dependency, not a copy in the repo: `org.mvnpm:pele`, npm's `pele`
republished to Maven Central by [mvnpm](https://mvnpm.org). Its version is `pele` in
`gradle/libs.versions.toml`. The build takes `dist/pele.global.js` and `LICENSE` from the jar
and bundles them as `pele/pele.global.js` and `pele/LICENSE-pele.txt`.

Dependabot (`.github/dependabot.yml`) opens a pull request when a new version reaches Maven
Central, usually within a day of the npm release; the `check` workflow runs the IDE and browser
tests on it. To update by hand, change the version in `gradle/libs.versions.toml`.
