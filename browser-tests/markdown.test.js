// markdown.js in a stand-in for the Markdown preview that updates the page with the preview's
// own Incremental DOM build, as MarkdownJCEFHtmlPanel does (see fixtures/markdown-preview.html).
import assert from 'node:assert/strict';
import { join } from 'node:path';
import { test } from 'node:test';
import { fixtures, usePage } from './browser.js';

const open = usePage();

const FLOW = 'flowchart LR\n  A[Edit] --> B[Preview]\n';

async function preview(blocks) {
  const page = await open(join(fixtures, 'markdown-preview.html'));
  if (blocks) await show(page, blocks);
  return page;
}

function show(page, blocks) {
  return page.evaluate((b) => showMarkdown(b), blocks);
}

/** What a reader sees for each fence, in order: a diagram (its labels, any error) or the code. */
function fences(page) {
  return page.evaluate(() =>
    [...document.querySelectorAll('pre.code-fence')].map((pre) => {
      const svg = [...pre.querySelectorAll('svg')].find((s) => s.checkVisibility() && !s.closest('button'));
      const error = [...pre.querySelectorAll('.pele-error')].find((e) => e.checkVisibility());
      const code = pre.querySelector('code');
      if (!svg && !error) return { code: code.checkVisibility() ? code.textContent : null };
      return {
        labels: svg ? [...svg.querySelectorAll('text, foreignObject')].map((t) => t.textContent.trim()).filter(Boolean) : [],
        error: error ? error.textContent : null,
        codeVisible: code.checkVisibility(),
      };
    }),
  );
}

/** The drawn <svg> elements, to tell a kept drawing from a redrawn one. */
function drawings(page) {
  return page.evaluateHandle(() => [...document.querySelectorAll('pre.code-fence svg')]);
}

async function same(page, before) {
  return page.evaluate((old) => {
    const now = [...document.querySelectorAll('pre.code-fence svg')];
    return now.length === old.length && now.every((svg, i) => svg === old[i]);
  }, before);
}

test('a mermaid fence shows as a diagram instead of its code', async () => {
  const page = await preview([{ text: 'Intro' }, { fence: { lang: 'mermaid', source: FLOW } }]);

  assert.deepEqual(await fences(page), [{ labels: ['Edit', 'Preview'], error: null, codeVisible: false }]);
  page.assertNoErrors();
});

test('other fences stay code', async () => {
  const page = await preview([{ fence: { lang: 'js', source: 'let x = 1;\n' } }]);

  assert.deepEqual(await fences(page), [{ code: 'let x = 1;\n' }]);
  page.assertNoErrors();
});

test('the diagram is drawn from the fence text as written', async () => {
  const page = await preview([{ fence: { lang: 'mermaid', source: 'flowchart LR\n  A[Café ☕] --> B["x &amp; y"]\n' } }]);

  const [fence] = await fences(page);
  assert.deepEqual(fence.labels, ['Café ☕', 'x & y']);
  page.assertNoErrors();
});

test('an edit elsewhere in the document does not redraw the diagram', async () => {
  const page = await preview([{ text: 'First' }, { fence: { lang: 'mermaid', source: FLOW } }]);
  const before = await drawings(page);

  await show(page, [{ text: 'First, edited' }, { fence: { lang: 'mermaid', source: FLOW } }]);

  assert.equal(await same(page, before), true);
  assert.deepEqual(await fences(page), [{ labels: ['Edit', 'Preview'], error: null, codeVisible: false }]);
  page.assertNoErrors();
});

test('a fence edited into an error keeps its last diagram and shows why', async () => {
  const page = await preview([{ fence: { lang: 'mermaid', source: FLOW } }]);

  await show(page, [{ fence: { lang: 'mermaid', source: 'flowchart LR\n  A[Edit] -->\n' } }]);

  const [fence] = await fences(page);
  assert.deepEqual(fence.labels, ['Edit', 'Preview']);
  assert.match(fence.error, /line 2/);
  page.assertNoErrors();
});

test('fences drawn by the bundled Mermaid plugin show the Pele diagram instead', async () => {
  const page = await preview([{ fence: { lang: 'mermaid', source: FLOW, bundledMermaid: true } }]);

  const [fence] = await fences(page);
  assert.deepEqual(fence.labels, ['Edit', 'Preview']);
  assert.equal(await page.evaluate(() => document.querySelector('.mermaid').checkVisibility()), false);
  page.assertNoErrors();
});

// --- Layout direction: the plugin's setting arrives as window.peleLayout, from a script the
// preview loads before markdown.js. -----------------------------------------------------------

const CHAIN = 'flowchart LR\n  A[First step] --> B[Second step] --> C[Third step] --> D[Fourth step] --> E[Fifth step]\n';

async function narrowFence(layout) {
  const init = layout && { fn: (l) => { window.peleLayout = l; }, arg: layout };
  const page = await open(join(fixtures, 'markdown-preview.html'), { init, viewport: { width: 360, height: 700 } });
  await show(page, [{ fence: { lang: 'mermaid', source: CHAIN } }]);
  return page;
}

function fenceDirection(page) {
  return page.evaluate(() => {
    const svg = [...document.querySelectorAll('pre.code-fence svg')].find((s) => s.checkVisibility() && !s.closest('button'));
    const box = svg.getBoundingClientRect();
    return box.width > box.height ? 'across' : 'down';
  });
}

test('in a narrow preview a wide diagram runs down, by default', async () => {
  const page = await narrowFence();

  assert.equal(await fenceDirection(page), 'down');
  page.assertNoErrors();
});

test('with switching off, a narrow preview keeps the written direction', async () => {
  const page = await narrowFence({ autoDirection: false, directionBreakpoint: 640 });

  assert.equal(await fenceDirection(page), 'across');
  page.assertNoErrors();
});
