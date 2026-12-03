// Driven by MermaidPreviewEditor: it calls peleSetTheme and peleSetSource.
(function () {
  var element = document.getElementById('diagram');
  var mounted = null;

  // The plugin's layout setting: set as window.peleLayout before this script runs, and
  // changed through peleSetLayout().
  var layout = window.peleLayout || {};

  function options() {
    var o = { zoom: 'auto' };
    if (typeof layout.autoDirection === 'boolean') o.autoDirection = layout.autoDirection;
    if (typeof layout.directionBreakpoint === 'number') o.directionBreakpoint = layout.directionBreakpoint;
    return o;
  }

  window.peleSetSource = function (text) {
    try {
      if (mounted) mounted.update(text, options());
      else mounted = pele.mount(element, text, options());
    } catch (e) {
      // mount() and update() show the error in the element themselves.
    }
  };

  window.peleSetLayout = function (next) {
    layout = next || {};
    if (mounted) window.peleSetSource(mounted.source);
  };

  window.peleSetTheme = function (css) {
    document.getElementById('pele-theme').textContent = css;
    // Colors follow the variables by themselves; fonts change the layout.
    if (mounted) mounted.refresh();
  };

  // --- Export -------------------------------------------------------------------------------
  // Pele's SVG takes its colors, fonts and corner radius from CSS variables (some through
  // color-mix()), and sets rx as CSS. Many SVG tools support none of these, so an export is
  // drawn in a hidden holder and every such value is replaced with what the browser computed.

  var DYNAMIC = /var\(|color-mix\(/;
  var COLORS = { fill: 'fill-opacity', stroke: 'stroke-opacity', color: null, 'stop-color': 'stop-opacity', 'flood-color': 'flood-opacity', 'lighting-color': null };
  var ATTRIBUTES = { rx: true, ry: true };

  var pixel = document.createElement('canvas');
  pixel.width = pixel.height = 1;
  var ink = pixel.getContext('2d', { willReadFrequently: true });

  // A computed color as #rrggbb and an alpha. Chrome computes color-mix() as color(srgb …).
  function plainColor(value) {
    if (!value || value === 'none' || value.indexOf('url(') === 0 || value === 'currentcolor') return { value: value, alpha: 1 };
    ink.clearRect(0, 0, 1, 1);
    ink.fillStyle = '#000';
    ink.fillStyle = value;
    ink.fillRect(0, 0, 1, 1);
    var d = ink.getImageData(0, 0, 1, 1).data;
    if (d[3] === 0) return { value: 'none', alpha: 1 };
    var hex = '#' + [d[0], d[1], d[2]].map(function (x) { return x.toString(16).padStart(2, '0'); }).join('');
    return { value: hex, alpha: d[3] / 255 };
  }

  function setColor(el, name, computed) {
    var color = plainColor(computed);
    el.setAttribute(name, color.value);
    var opacity = COLORS[name];
    if (opacity && color.alpha < 1) {
      var own = parseFloat(el.getAttribute(opacity) || '1');
      el.setAttribute(opacity, String(Math.round(own * color.alpha * 1000) / 1000));
    }
  }

  function bake(svg) {
    var elements = [svg].concat(Array.prototype.slice.call(svg.querySelectorAll('*')));
    // Read everything first: changing the root would change what its descendants compute.
    var plans = elements.map(function (el) {
      var computed = getComputedStyle(el);
      var attributes = {};
      var style = [];
      for (var i = 0; i < el.attributes.length; i++) {
        var a = el.attributes[i];
        if (a.name !== 'style' && DYNAMIC.test(a.value)) attributes[a.name] = computed.getPropertyValue(a.name);
      }
      for (var j = 0; j < el.style.length; j++) {
        var name = el.style[j];
        if (name.indexOf('--') === 0) continue;
        var raw = el.style.getPropertyValue(name);
        var value = raw === '' || DYNAMIC.test(raw) ? computed.getPropertyValue(name) : raw;
        if (name in COLORS || name in ATTRIBUTES) attributes[name] = value;
        else style.push(name + ':' + value);
      }
      return { el: el, attributes: attributes, style: style };
    });
    plans.forEach(function (plan) {
      Object.keys(plan.attributes).forEach(function (name) {
        var value = plan.attributes[name];
        if (name in COLORS) setColor(plan.el, name, value);
        else if (name in ATTRIBUTES) plan.el.setAttribute(name, String(parseFloat(value)));
        else plan.el.setAttribute(name, value);
      });
      if (plan.el.hasAttribute('style')) {
        if (plan.style.length) plan.el.setAttribute('style', plan.style.join(';'));
        else plan.el.removeAttribute('style');
      }
    });
  }

  // The diagram as a standalone SVG, for saving or copying, in Pele's light colors ('light')
  // or the preview's ('current'). Returns JSON: { svg } or { error }.
  window.peleExportSvg = function (theme) {
    var source = mounted ? mounted.source : '';
    var page = getComputedStyle(document.documentElement);
    var svgText;
    try {
      // Drawn again rather than taken from the preview, which adapts to the pane's width.
      svgText = pele.render(source, {
        idPrefix: 'pele-export-',
        fontFamily: page.getPropertyValue('--pele-font').trim() || undefined,
        fontFamilyMono: page.getPropertyValue('--pele-font-mono').trim() || undefined,
      }).svg;
    } catch (e) {
      return JSON.stringify({ error: e instanceof Error ? e.message : String(e) });
    }

    var holder = document.createElement('div');
    holder.style.cssText = 'position:absolute;left:-100000px;top:0;visibility:hidden';
    if (theme === 'light') {
      // Unset colors fall back to the light defaults Pele writes into every var().
      var names = svgText.match(/var\(--pele-[\w-]+/g) || [];
      names.forEach(function (match) {
        var name = match.slice(4);
        if (!/font|radius|weight/.test(name)) holder.style.setProperty(name, 'initial');
      });
    }
    holder.innerHTML = svgText;
    document.body.appendChild(holder);
    try {
      var svg = holder.querySelector('svg');
      if (theme !== 'light') {
        // The preview's background, so light text on a dark theme stays readable anywhere.
        var box = svg.viewBox.baseVal;
        var background = document.createElementNS('http://www.w3.org/2000/svg', 'rect');
        background.setAttribute('class', 'pele-export-background');
        background.setAttribute('x', String(box.x));
        background.setAttribute('y', String(box.y));
        background.setAttribute('width', String(box.width));
        background.setAttribute('height', String(box.height));
        background.setAttribute('fill', 'var(--pele-bg)');
        svg.insertBefore(background, svg.firstChild);
      }
      bake(svg);
      return JSON.stringify({ svg: new XMLSerializer().serializeToString(svg) });
    } finally {
      holder.remove();
    }
  };
})();
