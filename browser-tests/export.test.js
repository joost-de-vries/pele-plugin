// SVG export from the .mmd preview page: peleExportSvg(theme) returns the SVG the plugin saves
// or copies. Each test opens that SVG on its own, as a viewer or design tool would.
import assert from 'node:assert/strict';
import { join } from 'node:path';
import { test } from 'node:test';
import { resources, usePage } from './browser.js';

const open = usePage();

const FLOW = 'flowchart LR\n  A[Start] --> B[End]';

/** The preview page showing [source], as the editor leaves it. */
async function preview(source = FLOW) {
  const page = await open(join(resources, 'preview.html'));
  await page.evaluate((s) => peleSetSource(s), source);
  return page;
}

function exportSvg(page, theme) {
  return page.evaluate((t) => JSON.parse(peleExportSvg(t)), theme);
}

/** Opens [svg] as a file of its own and reports what it shows. */
async function standalone(page, svg) {
  await page.goto('data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg));
  return page.evaluate(() => {
    const root = document.documentElement;
    const label = (text) => [...root.querySelectorAll('text')].find((t) => t.textContent.trim() === text);
    const node = (text) => label(text)?.closest('g')?.querySelector('rect');
    return {
      root: root.localName,
      labels: [...root.querySelectorAll('text')].map((t) => t.textContent.trim()).filter(Boolean),
      labelFill: getComputedStyle(label('Start')).fill,
      nodeFill: getComputedStyle(node('Start')).fill,
      nodeStroke: getComputedStyle(node('Start')).stroke,
    };
  });
}

test('a light export is a standalone SVG in Pele\'s light colors', async () => {
  const page = await preview();
  // A dark preview, to show the light export does not follow it.
  await page.evaluate(() => peleSetTheme(':root { --pele-bg: #101010; --pele-fg: #eeeeee; --pele-surface: #333333; --pele-border: #777777 }'));

  const { svg } = await exportSvg(page, 'light');
  page.assertNoErrors();

  assert.deepEqual(await standalone(page, svg), {
    root: 'svg',
    labels: ['Start', 'End'],
    labelFill: 'rgb(31, 31, 31)',
    nodeFill: 'rgb(243, 243, 243)',
    nodeStroke: 'rgb(138, 138, 138)',
  });
});

const SUBGRAPHS = 'flowchart TB\n  subgraph one\n    a1 --> a2\n  end\n  subgraph two\n    b1 --> b2\n  end\n  one --> two';

test('an export needs no CSS variables or color-mix(), for tools without them', async () => {
  for (const theme of ['light', 'current']) {
    const page = await preview(SUBGRAPHS);

    const { svg } = await exportSvg(page, theme);

    assert.doesNotMatch(svg, /var\(|color-mix\(/, `${theme} export`);
  }
});

test('rounded corners are attributes, for tools that ignore CSS rx', async () => {
  const page = await preview();

  const { svg } = await exportSvg(page, 'light');

  await page.goto('data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg));
  const corners = await page.evaluate(() => [...document.querySelectorAll('rect')].map((r) => r.getAttribute('rx')));
  assert.deepEqual(corners, ['4', '4']);
});

const DARK = ':root { --pele-bg: #101418; --pele-fg: #eeeeee; --pele-surface: #333333; --pele-border: #777777 }';

test('a current-theme export uses the preview colors on the editor background', async () => {
  const page = await preview();
  await page.evaluate((css) => peleSetTheme(css), DARK);

  const { svg } = await exportSvg(page, 'current');
  const shown = await standalone(page, svg);
  const corner = await page.evaluate(() => getComputedStyle(document.elementFromPoint(1, 1)).fill);

  assert.deepEqual(
    { label: shown.labelFill, node: shown.nodeFill, border: shown.nodeStroke, background: corner },
    { label: 'rgb(238, 238, 238)', node: 'rgb(51, 51, 51)', border: 'rgb(119, 119, 119)', background: 'rgb(16, 20, 24)' },
  );
});

test('a light export has no background', async () => {
  const page = await preview();
  await page.evaluate((css) => peleSetTheme(css), DARK);

  const { svg } = await exportSvg(page, 'light');
  await page.goto('data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg));

  assert.equal(await page.evaluate(() => document.elementFromPoint(1, 1) === document.documentElement), true);
});

test('an export keeps the written direction and natural size, whatever the pane width', async () => {
  const page = await open(join(resources, 'preview.html'));
  await page.setViewportSize({ width: 360, height: 700 });
  const chain = 'flowchart LR\n  A[First step] --> B[Second step] --> C[Third step] --> D[Fourth step] --> E[Fifth step]';
  await page.evaluate((s) => peleSetSource(s), chain);
  const previewSize = await page.evaluate(() => {
    const box = document.querySelector('#diagram svg').getBoundingClientRect();
    return { width: box.width, height: box.height };
  });
  assert.ok(previewSize.height > previewSize.width, 'the narrow preview runs top to bottom');

  const { svg } = await exportSvg(page, 'light');
  await page.setViewportSize({ width: 2000, height: 700 });
  await page.goto('data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg));
  const size = await page.evaluate(() => {
    const root = document.documentElement;
    return { width: root.getAttribute('width'), height: root.getAttribute('height'), box: root.getBoundingClientRect() };
  });

  assert.match(size.width, /^\d+(\.\d+)?$/, 'a pixel width');
  assert.ok(Number(size.width) > 640 && Number(size.width) > 4 * Number(size.height), `left to right: ${size.width}×${size.height}`);
  assert.equal(Math.round(size.box.width), Math.round(Number(size.width)), 'shown at that size');
});

test('text that cannot be drawn gives the reason instead of an SVG', async () => {
  const page = await preview();
  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] -->'));

  const result = await exportSvg(page, 'light');

  assert.equal(result.svg, undefined);
  assert.match(result.error, /line 2/);
});
