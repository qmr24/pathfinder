/** A CSV cell. A leading =, +, - or @ is defused so a spreadsheet never runs it as a formula. */
const cell = (value: string) => `"${(/^[=+\-@\t\r]/.test(value) ? `'${value}` : value).replaceAll('"', '""')}"`;

export function downloadCsv(name: string, rows: string[][]) {
  const link = document.createElement("a");
  // The leading mark makes Excel read the file as UTF-8.
  link.href = URL.createObjectURL(new Blob(["\uFEFF" + rows.map((row) => row.map(cell).join(",")).join("\r\n")], { type: "text/csv;charset=utf-8" }));
  link.download = `${name.replace(/[^\p{L}\p{N} _-]/gu, "")}.csv`;
  link.click();
  URL.revokeObjectURL(link.href);
}
