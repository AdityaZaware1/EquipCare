// Builds a CSV file in the browser and downloads it (used by the report pages).
// Ported from the prototype's RentalUI.exportCSV, with proper escaping.

// "Byte Order Mark": tells Excel the file is UTF-8, so "₹" and other special characters show correctly.
const UTF8_BOM = '\uFEFF';
const CSV_SEPARATOR = ',';
const CSV_LINE_END = '\r\n';
const CSV_MIME_TYPE = 'text/csv;charset=utf-8';

// One cell as CSV text. A value with a comma, a quote or a new line is put in quotes,
// and every quote inside it is doubled ("5" monitor" -> "5"" monitor").
export function escapeCsvValue(value) {
  if (value === null || value === undefined) {
    return '';
  }
  const text = String(value);
  const needsQuotes = text.includes(CSV_SEPARATOR) || text.includes('"') || text.includes('\n') || text.includes('\r');
  if (!needsQuotes) {
    return text;
  }
  return '"' + text.replaceAll('"', '""') + '"';
}

// headerList = ['ID', 'Name'], rowList = [['RC-1', 'Ventilator'], ...] -> the full CSV text (with the BOM).
export function buildCsvText(headerList, rowList) {
  const lines = [];
  lines.push(headerList.map(escapeCsvValue).join(CSV_SEPARATOR));
  for (const row of rowList) {
    lines.push(row.map(escapeCsvValue).join(CSV_SEPARATOR));
  }
  return UTF8_BOM + lines.join(CSV_LINE_END);
}

// Makes the browser download the CSV file.
export function downloadCsvFile(fileName, headerList, rowList) {
  const csvText = buildCsvText(headerList, rowList);
  const fileBlob = new Blob([csvText], { type: CSV_MIME_TYPE });
  const downloadUrl = URL.createObjectURL(fileBlob);

  const link = document.createElement('a');
  link.href = downloadUrl;
  link.download = fileName;
  document.body.appendChild(link);
  link.click();
  link.remove();

  // The temporary URL is no longer needed once the download has started.
  URL.revokeObjectURL(downloadUrl);
}
