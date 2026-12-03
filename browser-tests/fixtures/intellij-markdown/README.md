# Markdown preview scripts from IntelliJ

`incremental-dom.min.js` and `incremental-dom-additions.js` are copied unchanged from
[intellij-community](https://github.com/JetBrains/intellij-community) at commit
9e1dbc2a80270d201893a1b5b5ea217316923ad7, `plugins/markdown/jcef/resources/com/intellij/markdown/jcef/preview/`.
Incremental DOM is Apache 2.0 licensed (see the file header), as is intellij-community.

`../markdown-preview.html` uses them to update the page the way the Markdown preview does
(`MarkdownJCEFHtmlPanel.updateDom`), so `markdown.js` is tested against the real patching.
