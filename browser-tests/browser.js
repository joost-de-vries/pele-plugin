// Headless Chrome for the tests: the installed Google Chrome, or the one CHROME points to.
import { after, before } from 'node:test';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { chromium } from 'playwright-core';

// The scripts as built, with Pele: run `./gradlew processResources` first (`./gradlew check` does).
export const resources = fileURLToPath(new URL('../build/resources/main/pele/', import.meta.url));
export const fixtures = fileURLToPath(new URL('./fixtures/', import.meta.url));

/** A fresh page per test, from one browser per test file. Fails the test on page errors. */
export function usePage() {
  let browser;
  before(async () => {
    browser = await chromium.launch(process.env.CHROME ? { executablePath: process.env.CHROME } : { channel: 'chrome' });
  });
  after(async () => {
    await browser?.close();
  });

  /** Opens [path]; [init] runs before the page's own scripts, [viewport] sets its size. */
  return async function open(path, { init, viewport = { width: 900, height: 700 } } = {}) {
    const page = await browser.newPage({ viewport });
    if (init) await page.addInitScript(init.fn, init.arg);
    const errors = [];
    page.on('pageerror', (error) => errors.push(error));
    page.on('console', (message) => {
      if (message.type() === 'error') errors.push(new Error(message.text()));
    });
    await page.goto(pathToFileURL(path).href);
    page.assertNoErrors = () => {
      if (errors.length) throw new AggregateError(errors, `page errors: ${errors.map((e) => e.message).join('; ')}`);
    };
    return page;
  };
}
