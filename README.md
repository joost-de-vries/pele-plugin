# Pele Mermaid Preview

An IntelliJ Platform plugin that renders [Mermaid](https://mermaid.js.org) diagrams with
[Pele](https://pele.run) in an embedded browser (JCEF).

- `.mmd` / `.mermaid` files open in a split editor: text on the left, a live preview on the right.
- ```` ```mermaid ```` fences render in the Markdown preview.
- Colors and fonts follow the IDE's editor color scheme, and change with it.

Targets IntelliJ Platform 2026.2+ (build 262).

## Develop

```sh
./gradlew runIde        # start a sandbox IDE with the plugin; open samples/
./gradlew buildPlugin   # build/distributions/pele-mermaid-<version>.zip
./gradlew verifyPlugin  # Plugin Verifier against recommended IDEs (downloads them)
```

## Layout

- `src/main/kotlin/pele/mermaid/`: file type, split editor, JCEF preview, IDE → Pele theme.
- `src/main/kotlin/pele/mermaid/markdown/`: Markdown preview extension (optional dependency). It only adds scripts; `markdown.js` finds ```` ```mermaid ```` fences in the preview's own HTML.
- `src/main/resources/pele/`: bundled `pele.global.js` (Pele 1.13.0, MIT), `preview.js`, `markdown.js`.

To update Pele, replace `src/main/resources/pele/pele.global.js` with the `dist/pele.global.js` of a newer release.
