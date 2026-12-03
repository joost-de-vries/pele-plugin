// Renders ```mermaid fences in the Markdown preview with Pele.
//
// The preview emits each fence as
//   <pre class="code-fence"><div class="code-fence-highlighter-copy-button" data-fence-content="(base64)">…</div>
//   <code class="language-mermaid"><span>…</span>…</code></pre>
// The drawing is appended inside that <pre>, after <code>: Incremental DOM never matches a node
// there against new content, only removes it on the next patch, after which it is put back.
// Drawings are kept by source text, so an edit elsewhere in the document does not redraw them.
(function () {
  if (typeof pele === 'undefined' || window.__peleMarkdown) return;
  window.__peleMarkdown = true;

  // Applies only to fences holding a drawing, so a fence stays readable if this script fails.
  var style = document.createElement('style');
  style.textContent =
    'pre.code-fence:has(> div.pele-output) { background: none !important; border: 0 !important;' +
    ' box-shadow: none !important; padding: 0 !important; overflow: visible !important; white-space: normal !important; }' +
    'pre.code-fence:has(> div.pele-output) > :not(div.pele-output) { display: none !important; }' +
    'div.pele-output { margin: 1em 0; font-family: var(--pele-font); }';
  document.head.appendChild(style);

  // Pele's colors and fonts from the preview's own styles.
  function theme() {
    var root = document.documentElement;
    var body = getComputedStyle(document.body);
    var bg = body.backgroundColor;
    if (!bg || bg === 'rgba(0, 0, 0, 0)' || bg === 'transparent') bg = getComputedStyle(root).backgroundColor;
    var fg = body.color;
    var mix = function (amount) { return 'color-mix(in srgb, ' + fg + ' ' + amount + '%, ' + bg + ')'; };
    var vars = {
      '--pele-bg': bg,
      '--pele-fg': fg,
      '--pele-line': mix(85),
      '--pele-muted': mix(60),
      '--pele-surface': mix(6),
      '--pele-surface-alt': mix(12),
      '--pele-border': mix(30),
      '--pele-font': body.fontFamily,
    };
    for (var name in vars) {
      if (root.style.getPropertyValue(name) !== vars[name]) root.style.setProperty(name, vars[name]);
    }
  }

  function isMermaid(code) {
    for (var i = 0; i < code.classList.length; i++) {
      var c = code.classList[i];
      if (c === 'language-mermaid' || c.indexOf('language-mermaid-') === 0) return true;
    }
    return false;
  }

  // The exact fence text, from the copy button; <code> has had HTML entities decoded.
  function sourceOf(pre, code) {
    var copy = pre.querySelector(':scope > .code-fence-highlighter-copy-button[data-fence-content]');
    if (copy) {
      try {
        var binary = atob(copy.getAttribute('data-fence-content'));
        var bytes = new Uint8Array(binary.length);
        for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        return new TextDecoder('utf-8').decode(bytes);
      } catch (e) {
        // Fall back to the visible text.
      }
    }
    return code.textContent;
  }

  // The drawings of the last pass, in document order: { text, output }.
  var drawings = [];

  // The plugin's layout setting, from the script it loads before this one.
  function options() {
    var layout = window.peleLayout || {};
    var o = { zoom: 'auto' };
    if (typeof layout.autoDirection === 'boolean') o.autoDirection = layout.autoDirection;
    if (typeof layout.directionBreakpoint === 'number') o.directionBreakpoint = layout.directionBreakpoint;
    return o;
  }

  function mount(output, text) {
    try {
      if (output.__pele) output.__pele.update(text, options());
      else output.__pele = pele.mount(output, text, options());
    } catch (e) {
      // mount() and update() show the error in the element themselves.
    }
  }

  function renderAll() {
    if (!document.body) return;
    theme();
    var fences = [];
    var codes = document.querySelectorAll('pre.code-fence > code');
    for (var i = 0; i < codes.length; i++) {
      var code = codes[i];
      // JetBrains' bundled Mermaid plugin may have drawn into <code> too: its output is
      // hidden with the code, and the source still comes from the copy button.
      if (!isMermaid(code)) continue;
      fences.push({ pre: code.parentElement, text: sourceOf(code.parentElement, code), output: null });
    }

    // Keep drawings whose text is unchanged, so edits elsewhere redraw nothing.
    var unused = drawings.slice();
    fences.forEach(function (fence) {
      for (var j = 0; j < unused.length; j++) {
        if (unused[j].text === fence.text) {
          fence.output = unused.splice(j, 1)[0].output;
          return;
        }
      }
    });
    // A fence being edited takes over the next leftover drawing, in order. update() keeps the
    // last drawing, dimmed, while the text cannot be drawn.
    var redraw = [];
    fences.forEach(function (fence) {
      if (fence.output) return;
      var reused = unused.shift();
      fence.output = reused ? reused.output : document.createElement('div');
      fence.output.className = 'pele-output';
      redraw.push(fence);
    });
    unused.forEach(function (drawing) {
      if (drawing.output.__pele) drawing.output.__pele.destroy();
      drawing.output.remove();
    });

    fences.forEach(function (fence) {
      if (fence.pre.lastChild !== fence.output) fence.pre.appendChild(fence.output);
    });
    // Drawn once in place, so the first drawing already has the preview's width.
    redraw.forEach(function (fence) { mount(fence.output, fence.text); });
    drawings = fences.map(function (fence) { return { text: fence.text, output: fence.output }; });
  }

  var dom = window.IncrementalDOM;
  if (dom && dom.notifications && dom.notifications.afterPatchListeners) {
    // Runs right after each patch, before the page is painted.
    dom.notifications.afterPatchListeners.push(renderAll);
  } else {
    var queued = false;
    new MutationObserver(function () {
      if (queued) return;
      queued = true;
      requestAnimationFrame(function () {
        queued = false;
        renderAll();
      });
    }).observe(document.documentElement, { childList: true, subtree: true });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', renderAll);
  else renderAll();
})();
