const textEncoder = new TextEncoder();

function escapeHtml(val) {
  return String(val ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function escapeXml(val) {
  return String(val ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&apos;');
}

function formatCellValue(val) {
  if (val === null || val === undefined || val === '') return '—';
  if (typeof val === 'object') {
    try {
      return JSON.stringify(val);
    } catch {
      return String(val);
    }
  }
  return String(val);
}

function toPdfSafeText(val, maxLen = 48) {
  const cleaned = formatCellValue(val)
    .replaceAll('—', '-')
    .replaceAll('–', '-')
    .replaceAll('•', '*')
    .replace(/[^\x20-\x7E]/g, '?')
    .trim();
  const sliced = cleaned.length > maxLen ? `${cleaned.slice(0, Math.max(1, maxLen - 3))}...` : cleaned;
  return sliced
    .replaceAll('\\', '\\\\')
    .replaceAll('(', '\\(')
    .replaceAll(')', '\\)');
}

function sanitizeSheetName(name, fallback = 'Sheet1') {
  const cleaned = String(name || fallback)
    .replace(/[\\/?*[\]:]/g, ' ')
    .trim()
    .slice(0, 31);
  return cleaned || fallback;
}

export function triggerFileDownload(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.style.display = 'none';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function buildCsvRow(cells) {
  return cells
    .map((cell) => {
      const str = cell === null || cell === undefined ? '' : formatCellValue(cell);
      if (/[",\n\r]/.test(str)) {
        return `"${str.replaceAll('"', '""')}"`;
      }
      return str;
    })
    .join(',');
}

export function buildCsvBlob({ sections }) {
  const lines = [];
  const multiple = sections.length > 1;
  sections.forEach((sec, idx) => {
    if (multiple) {
      if (idx > 0) lines.push('');
      lines.push(buildCsvRow([`# ${sec.title}`]));
    }
    lines.push(buildCsvRow(sec.columns.map((c) => c.label)));
    (sec.rows || []).forEach((row) => {
      lines.push(buildCsvRow(sec.columns.map((c) => {
        const v = c.exportValue ? c.exportValue(row) : row[c.key];
        return v === null || v === undefined ? '' : formatCellValue(v);
      })));
    });
  });
  return new Blob(['\uFEFF' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
}

export function buildDocBlob({ title, subtitle, generatedAt, metrics = [], sections = [], templateNotes = null }) {
  const metricsHtml = metrics.length > 0
    ? `<table class="kpi-table"><tr>${metrics.map((m) => (
      `<td class="kpi-cell"><div class="kpi-label">${escapeHtml(m.label)}</div><div class="kpi-value">${escapeHtml(m.value ?? '—')}</div></td>`
    )).join('')}</tr></table>`
    : '';

  const sectionsHtml = sections.map((sec) => {
    const headers = sec.columns.map((c) => `<th>${escapeHtml(c.label)}</th>`).join('');
    const bodyRows = (sec.rows && sec.rows.length > 0)
      ? sec.rows.map((row, idx) => {
        const cells = sec.columns.map((c) => {
          const val = c.exportValue ? c.exportValue(row) : row[c.key];
          return `<td>${escapeHtml(formatCellValue(val))}</td>`;
        }).join('');
        return `<tr class="${idx % 2 === 1 ? 'alt' : ''}">${cells}</tr>`;
      }).join('')
      : `<tr><td colspan="${sec.columns.length}" style="text-align:center;color:#64748b;">No records</td></tr>`;
    return `
      <h3>${escapeHtml(sec.title)} (${sec.rows ? sec.rows.length : 0})</h3>
      <table class="data-table">
        <thead><tr>${headers}</tr></thead>
        <tbody>${bodyRows}</tbody>
      </table>
    `;
  }).join('');

  const notesHtml = templateNotes
    ? `
      <div class="template-box">
        <h4>${escapeHtml(templateNotes.heading)}</h4>
        <p>${escapeHtml(templateNotes.description)}</p>
        <table class="data-table">
          <thead><tr><th>Field / Checklist Item</th><th>Expected Format / Verification</th><th>Reviewer Sign-Off</th></tr></thead>
          <tbody>
            ${templateNotes.checklist.map((item) => `<tr><td>${escapeHtml(item.field)}</td><td>${escapeHtml(item.rule)}</td><td>__________________</td></tr>`).join('')}
          </tbody>
        </table>
      </div>
    `
    : '';

  const html = `<!DOCTYPE html>
<html xmlns:o="urn:schemas-microsoft-com:office:office"
      xmlns:w="urn:schemas-microsoft-com:office:word"
      xmlns="http://www.w3.org/TR/REC-html40">
<head>
  <meta charset="utf-8" />
  <title>${escapeHtml(title)}</title>
  <style>
    @page Section1 { size: 29.7cm 21cm; margin: 1.4cm; mso-page-orientation: landscape; }
    div.Section1 { page: Section1; }
    body { font-family: Calibri, Arial, sans-serif; color: #0f172a; font-size: 10pt; }
    .banner { background: #14532d; color: #ffffff; padding: 14px 18px; border-radius: 6px; margin-bottom: 14px; }
    .banner h1 { margin: 0 0 4px 0; font-size: 16pt; color: #ffffff; }
    .banner p { margin: 0; font-size: 9.5pt; color: #dcfce7; }
    .meta { font-size: 9pt; color: #475569; margin-bottom: 12px; }
    h3 { color: #14532d; font-size: 12pt; margin: 16px 0 6px 0; border-bottom: 1.5px solid #16a34a; padding-bottom: 3px; }
    .kpi-table { width: 100%; border-collapse: separate; border-spacing: 6px; margin-bottom: 12px; }
    .kpi-cell { background: #f0fdf4; border: 1px solid #bbf7d0; padding: 8px 10px; }
    .kpi-label { font-size: 8.5pt; color: #475569; }
    .kpi-value { font-size: 13pt; font-weight: bold; color: #14532d; }
    .data-table { width: 100%; border-collapse: collapse; margin-bottom: 14px; font-size: 9pt; }
    .data-table th { background: #15803d; color: #ffffff; font-weight: bold; text-align: left; padding: 6px 8px; border: 1px solid #166534; }
    .data-table td { padding: 5px 8px; border: 1px solid #cbd5e1; vertical-align: top; word-break: break-word; }
    .data-table tr.alt td { background: #f8fafc; }
    .template-box { margin-top: 16px; background: #f8fafc; border: 1px solid #cbd5e1; padding: 12px; }
    .template-box h4 { margin: 0 0 4px 0; color: #14532d; }
  </style>
</head>
<body>
  <div class="Section1">
    <div class="banner">
      <h1>AgriFin Portal — ${escapeHtml(title)}</h1>
      <p>${escapeHtml(subtitle || '')}</p>
    </div>
    <div class="meta">Generated: ${escapeHtml(generatedAt)}</div>
    ${metricsHtml}
    ${sectionsHtml}
    ${notesHtml}
  </div>
</body>
</html>`;

  return new Blob(['\uFEFF' + html], { type: 'application/msword;charset=utf-8;' });
}

export function buildExcelBlob({ title, subtitle, generatedAt, metrics = [], sections = [], templateNotes = null }) {
  const worksheets = [];

  if (metrics.length > 0) {
    const metricRows = [
      `<Row><Cell ss:StyleID="Title"><Data ss:Type="String">${escapeXml(title)}</Data></Cell></Row>`,
      `<Row><Cell ss:StyleID="Sub"><Data ss:Type="String">${escapeXml(subtitle || '')} | Generated: ${escapeXml(generatedAt)}</Data></Cell></Row>`,
      '<Row></Row>',
      '<Row><Cell ss:StyleID="Header"><Data ss:Type="String">Metric</Data></Cell><Cell ss:StyleID="Header"><Data ss:Type="String">Value</Data></Cell></Row>',
      ...metrics.map((m, i) => {
        const st = i % 2 === 1 ? 'Alt' : 'Cell';
        const isNum = typeof m.value === 'number' && Number.isFinite(m.value);
        return `<Row><Cell ss:StyleID="${st}"><Data ss:Type="String">${escapeXml(m.label)}</Data></Cell><Cell ss:StyleID="${st}"><Data ss:Type="${isNum ? 'Number' : 'String'}">${escapeXml(m.value ?? '')}</Data></Cell></Row>`;
      }),
    ].join('\n');

    worksheets.push(`
      <Worksheet ss:Name="Summary">
        <Table>
          <Column ss:Width="220"/>
          <Column ss:Width="160"/>
          ${metricRows}
        </Table>
      </Worksheet>
    `);
  }

  sections.forEach((sec, idx) => {
    const sheetName = sanitizeSheetName(sec.title, `Sheet${idx + 1}`);
    const colDefs = sec.columns.map((c) => `<Column ss:Width="${c.excelWidth || 135}"/>`).join('');
    const headerRow = `<Row>${sec.columns.map((c) => `<Cell ss:StyleID="Header"><Data ss:Type="String">${escapeXml(c.label)}</Data></Cell>`).join('')}</Row>`;
    const dataRows = (sec.rows || []).map((row, rIdx) => {
      const st = rIdx % 2 === 1 ? 'Alt' : 'Cell';
      const cells = sec.columns.map((c) => {
        const raw = c.exportValue ? c.exportValue(row) : row[c.key];
        const isNum = typeof raw === 'number' && Number.isFinite(raw);
        const type = isNum ? 'Number' : 'String';
        const text = raw === null || raw === undefined ? '' : formatCellValue(raw);
        return `<Cell ss:StyleID="${st}"><Data ss:Type="${type}">${escapeXml(text)}</Data></Cell>`;
      }).join('');
      return `<Row>${cells}</Row>`;
    }).join('\n');

    worksheets.push(`
      <Worksheet ss:Name="${escapeXml(sheetName)}">
        <Table>
          ${colDefs}
          <Row><Cell ss:StyleID="Title"><Data ss:Type="String">${escapeXml(sec.title)}</Data></Cell></Row>
          <Row><Cell ss:StyleID="Sub"><Data ss:Type="String">Generated: ${escapeXml(generatedAt)}</Data></Cell></Row>
          ${headerRow}
          ${dataRows}
        </Table>
      </Worksheet>
    `);
  });

  if (templateNotes) {
    const guideRows = templateNotes.checklist.map((item, i) => {
      const st = i % 2 === 1 ? 'Alt' : 'Cell';
      return `<Row><Cell ss:StyleID="${st}"><Data ss:Type="String">${escapeXml(item.field)}</Data></Cell><Cell ss:StyleID="${st}"><Data ss:Type="String">${escapeXml(item.rule)}</Data></Cell><Cell ss:StyleID="${st}"><Data ss:Type="String"></Data></Cell></Row>`;
    }).join('\n');
    worksheets.push(`
      <Worksheet ss:Name="Template Guide">
        <Table>
          <Column ss:Width="180"/>
          <Column ss:Width="320"/>
          <Column ss:Width="140"/>
          <Row><Cell ss:StyleID="Title"><Data ss:Type="String">${escapeXml(templateNotes.heading)}</Data></Cell></Row>
          <Row><Cell ss:StyleID="Header"><Data ss:Type="String">Field / Item</Data></Cell><Cell ss:StyleID="Header"><Data ss:Type="String">Expected Format / Rule</Data></Cell><Cell ss:StyleID="Header"><Data ss:Type="String">Status / Sign-off</Data></Cell></Row>
          ${guideRows}
        </Table>
      </Worksheet>
    `);
  }

  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
  xmlns:o="urn:schemas-microsoft-com:office:office"
  xmlns:x="urn:schemas-microsoft-com:office:excel"
  xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
  <Styles>
    <Style ss:ID="Default" ss:Name="Normal">
      <Font ss:FontName="Calibri" ss:Size="10" ss:Color="#0F172A"/>
    </Style>
    <Style ss:ID="Title">
      <Font ss:FontName="Calibri" ss:Size="13" ss:Bold="1" ss:Color="#14532D"/>
    </Style>
    <Style ss:ID="Sub">
      <Font ss:FontName="Calibri" ss:Size="9" ss:Italic="1" ss:Color="#475569"/>
    </Style>
    <Style ss:ID="Header">
      <Font ss:FontName="Calibri" ss:Size="10" ss:Bold="1" ss:Color="#FFFFFF"/>
      <Interior ss:Color="#15803D" ss:Pattern="Solid"/>
    </Style>
    <Style ss:ID="Cell">
      <Borders>
        <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E2E8F0"/>
      </Borders>
    </Style>
    <Style ss:ID="Alt">
      <Interior ss:Color="#F8FAFC" ss:Pattern="Solid"/>
      <Borders>
        <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E2E8F0"/>
      </Borders>
    </Style>
  </Styles>
  ${worksheets.join('\n')}
</Workbook>`;

  return new Blob(['\uFEFF' + xml], { type: 'application/vnd.ms-excel;charset=utf-8;' });
}

export function buildPdfBlob({ title, subtitle, generatedAt, metrics = [], sections = [], templateNotes = null }) {
  const PAGE_W = 842; // A4 Landscape
  const PAGE_H = 595;
  const MARGIN = 36;
  const CONTENT_W = PAGE_W - MARGIN * 2;
  const pages = [];
  let cmds = [];
  let y = PAGE_H - MARGIN;

  const startPage = (isFirst = false) => {
    if (cmds.length > 0) pages.push(cmds);
    cmds = [];
    if (isFirst) {
      cmds.push(`0.08 0.33 0.18 rg ${MARGIN} ${PAGE_H - 76} ${CONTENT_W} 46 re f`);
      cmds.push(`BT /F2 14 Tf 1 1 1 rg ${MARGIN + 12} ${PAGE_H - 50} Td (${toPdfSafeText(`AgriFin Portal - ${title}`, 90)}) Tj ET`);
      cmds.push(`BT /F1 8.5 Tf 0.86 0.99 0.90 rg ${MARGIN + 12} ${PAGE_H - 65} Td (${toPdfSafeText(`${subtitle || ''} | Generated: ${generatedAt}`, 125)}) Tj ET`);
      y = PAGE_H - 94;
    } else {
      cmds.push(`BT /F2 10 Tf 0.08 0.33 0.18 rg ${MARGIN} ${PAGE_H - 38} Td (${toPdfSafeText(`AgriFin Portal - ${title} (Continued)`, 95)}) Tj ET`);
      cmds.push(`0.82 0.86 0.84 RG 0.8 w ${MARGIN} ${PAGE_H - 46} m ${PAGE_W - MARGIN} ${PAGE_H - 46} l S`);
      y = PAGE_H - 64;
    }
  };

  const ensureSpace = (needed) => {
    if (y - needed < 44) {
      startPage(false);
      return true;
    }
    return false;
  };

  startPage(true);

  if (metrics.length > 0) {
    const boxW = CONTENT_W / Math.min(metrics.length, 4);
    for (let i = 0; i < metrics.length; i += 4) {
      ensureSpace(44);
      const chunk = metrics.slice(i, i + 4);
      chunk.forEach((m, idx) => {
        const bx = MARGIN + idx * boxW;
        cmds.push(`0.94 0.99 0.96 rg ${bx.toFixed(1)} ${(y - 34).toFixed(1)} ${(boxW - 8).toFixed(1)} 34 re f`);
        cmds.push(`0.73 0.95 0.82 RG 0.6 w ${bx.toFixed(1)} ${(y - 34).toFixed(1)} ${(boxW - 8).toFixed(1)} 34 re S`);
        cmds.push(`BT /F1 7.5 Tf 0.28 0.35 0.42 rg ${(bx + 8).toFixed(1)} ${(y - 12).toFixed(1)} Td (${toPdfSafeText(m.label, 28)}) Tj ET`);
        cmds.push(`BT /F2 11 Tf 0.08 0.33 0.18 rg ${(bx + 8).toFixed(1)} ${(y - 27).toFixed(1)} Td (${toPdfSafeText(m.value, 24)}) Tj ET`);
      });
      y -= 44;
    }
  }

  const drawTableHeader = (sec, colWidths) => {
    cmds.push(`0.08 0.50 0.24 rg ${MARGIN} ${(y - 18).toFixed(1)} ${CONTENT_W} 18 re f`);
    let cx = MARGIN + 6;
    sec.columns.forEach((c, idx) => {
      const maxChars = Math.max(6, Math.floor((colWidths[idx] - 8) / 4.8));
      cmds.push(`BT /F2 8 Tf 1 1 1 rg ${cx.toFixed(1)} ${(y - 12.5).toFixed(1)} Td (${toPdfSafeText(c.label, maxChars)}) Tj ET`);
      cx += colWidths[idx];
    });
    y -= 18;
  };

  sections.forEach((sec) => {
    ensureSpace(48);
    cmds.push(`BT /F2 10.5 Tf 0.08 0.33 0.18 rg ${MARGIN} ${(y - 12).toFixed(1)} Td (${toPdfSafeText(`${sec.title} (${sec.rows ? sec.rows.length : 0})`, 90)}) Tj ET`);
    y -= 20;

    const totalRatio = sec.columns.reduce((sum, c) => sum + (c.pdfWeight || 1), 0);
    const colWidths = sec.columns.map((c) => ((c.pdfWeight || 1) / totalRatio) * CONTENT_W);
    drawTableHeader(sec, colWidths);

    const rows = sec.rows || [];
    if (rows.length === 0) {
      cmds.push(`BT /F1 8 Tf 0.40 0.45 0.52 rg ${MARGIN + 6} ${(y - 12).toFixed(1)} Td (No records available) Tj ET`);
      y -= 22;
      return;
    }

    rows.forEach((row, rIdx) => {
      if (ensureSpace(17)) {
        drawTableHeader(sec, colWidths);
      }
      if (rIdx % 2 === 1) {
        cmds.push(`0.97 0.98 0.99 rg ${MARGIN} ${(y - 15).toFixed(1)} ${CONTENT_W} 15 re f`);
      }
      cmds.push(`0.88 0.91 0.94 RG 0.4 w ${MARGIN} ${(y - 15).toFixed(1)} m ${PAGE_W - MARGIN} ${(y - 15).toFixed(1)} l S`);
      let cx = MARGIN + 6;
      sec.columns.forEach((c, idx) => {
        const val = c.exportValue ? c.exportValue(row) : row[c.key];
        const maxChars = Math.max(6, Math.floor((colWidths[idx] - 8) / 4.4));
        cmds.push(`BT /F1 7.5 Tf 0.08 0.11 0.16 rg ${cx.toFixed(1)} ${(y - 11).toFixed(1)} Td (${toPdfSafeText(val, maxChars)}) Tj ET`);
        cx += colWidths[idx];
      });
      y -= 15;
    });
    y -= 14;
  });

  if (templateNotes) {
    ensureSpace(34 + templateNotes.checklist.length * 16);
    cmds.push(`BT /F2 10 Tf 0.08 0.33 0.18 rg ${MARGIN} ${(y - 12).toFixed(1)} Td (${toPdfSafeText(templateNotes.heading, 90)}) Tj ET`);
    y -= 20;
    templateNotes.checklist.forEach((item) => {
      ensureSpace(16);
      cmds.push(`BT /F2 7.5 Tf 0.08 0.11 0.16 rg ${MARGIN + 4} ${(y - 10).toFixed(1)} Td (${toPdfSafeText(item.field, 36)}) Tj ET`);
      cmds.push(`BT /F1 7.5 Tf 0.28 0.35 0.42 rg ${MARGIN + 220} ${(y - 10).toFixed(1)} Td (${toPdfSafeText(item.rule, 72)}) Tj ET`);
      cmds.push(`BT /F1 7.5 Tf 0.28 0.35 0.42 rg ${PAGE_W - MARGIN - 130} ${(y - 10).toFixed(1)} Td (Sign: ____________) Tj ET`);
      y -= 15;
    });
  }

  if (cmds.length > 0) pages.push(cmds);

  // Assemble PDF 1.4 objects
  const totalPages = pages.length;
  const pageObjectIds = [];
  // Object 1: Catalog, Object 2: Pages, Object 3: Helvetica, Object 4: Helvetica-Bold
  const objects = [
    '', // 1-indexed placeholder
    '1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n',
    '', // 2 0 obj (Pages) filled after page IDs known
    '3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n',
    '4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n',
  ];

  pages.forEach((pageCmds, pIdx) => {
    const footer = `BT /F1 7.5 Tf 0.45 0.50 0.56 rg ${MARGIN} 22 Td (AgriFin Audit & Backup Export) Tj ET\nBT /F1 7.5 Tf 0.45 0.50 0.56 rg ${PAGE_W - MARGIN - 65} 22 Td (Page ${pIdx + 1} of ${totalPages}) Tj ET`;
    const streamStr = [...pageCmds, footer].join('\n');
    const streamBytesLen = textEncoder.encode(streamStr).length;
    const contentId = objects.length;
    objects.push(`${contentId} 0 obj\n<< /Length ${streamBytesLen} >>\nstream\n${streamStr}\nendstream\nendobj\n`);
    const pageId = objects.length;
    pageObjectIds.push(pageId);
    objects.push(`${pageId} 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${PAGE_W} ${PAGE_H}] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents ${contentId} 0 R >>\nendobj\n`);
  });

  objects[2] = `2 0 obj\n<< /Type /Pages /Kids [${pageObjectIds.map((id) => `${id} 0 R`).join(' ')}] /Count ${pageObjectIds.length} >>\nendobj\n`;

  const chunks = ['%PDF-1.4\n'];
  let offset = textEncoder.encode(chunks[0]).length;
  const offsets = [0];
  for (let i = 1; i < objects.length; i += 1) {
    offsets.push(offset);
    chunks.push(objects[i]);
    offset += textEncoder.encode(objects[i]).length;
  }

  const xrefStart = offset;
  const xrefLines = [`xref\n0 ${objects.length}\n0000000000 65535 f \n`];
  for (let i = 1; i < offsets.length; i += 1) {
    xrefLines.push(`${String(offsets[i]).padStart(10, '0')} 00000 n \n`);
  }
  const trailer = `trailer\n<< /Size ${objects.length} /Root 1 0 R >>\nstartxref\n${xrefStart}\n%%EOF\n`;
  chunks.push(...xrefLines, trailer);

  return new Blob(chunks, { type: 'application/pdf' });
}

export function runAuditBackupExport(format, payload, baseFilename) {
  const builders = {
    pdf: { fn: buildPdfBlob, ext: 'pdf' },
    doc: { fn: buildDocBlob, ext: 'doc' },
    excel: { fn: buildExcelBlob, ext: 'xls' },
    csv: { fn: buildCsvBlob, ext: 'csv' },
  };
  const target = builders[format];
  if (!target) return;
  const blob = target.fn(payload);
  triggerFileDownload(blob, `${baseFilename}.${target.ext}`);
}
