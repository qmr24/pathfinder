import AxeBuilder from "@axe-core/playwright";
import { expect } from "@playwright/test";

const viewports = [["phone", 360, 740], ["tablet", 768, 1024], ["desktop", 1280, 800]];

/** No sideways scrolling at three widths, and no serious accessibility violations. */
export async function checkPage(page, label) {
  await page.waitForLoadState("load");
  await expect(page.getByText(/^Loading\b.*…$/)).toHaveCount(0);
  const result = await new AxeBuilder({ page }).analyze();
  const serious = result.violations
    .filter((violation) => ["serious", "critical"].includes(violation.impact))
    .map((violation) => `${violation.id}: ${violation.nodes.slice(0, 3).map((node) => node.target.join(" ")).join(" | ")}`);
  expect.soft(serious, `accessibility of ${label}`).toEqual([]);
  for (const [name, width, height] of viewports) {
    await page.setViewportSize({ width, height });
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
    expect.soft(overflow, `horizontal overflow of ${label} on ${name}`).toBeLessThanOrEqual(0);
  }
  await page.setViewportSize({ width: 1280, height: 800 });
}
