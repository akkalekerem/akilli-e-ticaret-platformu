const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage();
  await p.goto('file://' + require('path').join(__dirname, process.env.KAYNAK || 'rapor.html'), { waitUntil: 'networkidle' });
  await p.pdf({ path: process.argv[2] || require('path').join(__dirname, 'rapor.pdf'), format: 'A4', printBackground: true, displayHeaderFooter: true,
    headerTemplate: '<div></div>',
    footerTemplate: '<div style="font-size:8px;width:100%;text-align:center;color:#666;font-family:Inter,sans-serif"><span class="pageNumber"></span> / <span class="totalPages"></span></div>',
    margin: { top: '16mm', bottom: '15mm', left: '18mm', right: '16mm' }, preferCSSPageSize: false });
  await b.close();
})();
