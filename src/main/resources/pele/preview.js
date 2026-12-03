// Driven by MermaidPreviewEditor: it calls peleSetTheme and peleSetSource.
(function () {
  var element = document.getElementById('diagram');
  var mounted = null;

  window.peleSetSource = function (text) {
    try {
      if (mounted) mounted.update(text);
      else mounted = pele.mount(element, text, { zoom: 'auto' });
    } catch (e) {
      // mount() and update() show the error in the element themselves.
    }
  };

  window.peleSetTheme = function (css) {
    document.getElementById('pele-theme').textContent = css;
    // Colors follow the variables by themselves; fonts change the layout.
    if (mounted) mounted.refresh();
  };
})();
