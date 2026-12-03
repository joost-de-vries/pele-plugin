// The .mmd preview page, driven the way MermaidPreviewEditor drives it in JCEF:
// peleSetSource(text) on every edit and peleSetTheme(css) on a color scheme change.
import assert from 'node:assert/strict';
import { join } from 'node:path';
import { test } from 'node:test';
import { resources, usePage } from './browser.js';

const open = usePage();

async function preview() {
  return open(join(resources, 'preview.html'));
}

/** What the preview shows: the diagram's label text and the error message, if any. */
function shown(page) {
  return page.evaluate(() => {
    const diagram = document.getElementById('diagram');
    const svg = diagram.querySelector('svg');
    const error = diagram.querySelector('.pele-error');
    return {
      labels: svg ? [...svg.querySelectorAll('text, foreignObject')].map((e) => e.textContent.trim()).filter(Boolean) : [],
      error: error ? error.textContent : null,
    };
  });
}

test('draws the source as a diagram', async () => {
  const page = await preview();

  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] --> B[End]'));

  assert.deepEqual(await shown(page), { labels: ['Start', 'End'], error: null });
  page.assertNoErrors();
});

test('an edit that cannot be drawn keeps the last diagram and shows why', async () => {
  const page = await preview();
  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] --> B[End]'));

  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] -->'));

  const { labels, error } = await shown(page);
  assert.deepEqual(labels, ['Start', 'End']);
  assert.match(error, /line 2/);
  page.assertNoErrors();
});

test('fixing the text draws the new diagram and clears the error', async () => {
  const page = await preview();
  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] -->'));

  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] --> C[Fixed]'));

  assert.deepEqual(await shown(page), { labels: ['Start', 'Fixed'], error: null });
  page.assertNoErrors();
});

test('a theme change recolors the page and the diagram', async () => {
  const page = await preview();
  await page.evaluate(() => peleSetSource('flowchart LR\n  A[Start] --> B[End]'));

  await page.evaluate(() => peleSetTheme(':root { --pele-bg: #102030; --pele-fg: #f0e0d0; --pele-surface: #203040 }'));

  const colors = await page.evaluate(() => {
    const label = [...document.querySelectorAll('#diagram svg text')].find((t) => t.textContent.trim() === 'Start');
    return { page: getComputedStyle(document.body).backgroundColor, label: getComputedStyle(label).fill };
  });
  assert.deepEqual(colors, { page: 'rgb(16, 32, 48)', label: 'rgb(240, 224, 208)' });
  page.assertNoErrors();
});
