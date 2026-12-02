// 箱唛(箱标)生成与打印：生成一份自带样式的独立 HTML，预览用 iframe srcdoc，打印用隐藏 iframe
// 3.12.x 的 dist 只挂 window.JsBarcode，没有模块导出，所以按副作用引入
import "jsbarcode/dist/barcodes/JsBarcode.code128.min.js";
import logoUrl from "@/assets/logo/logo3.jpg";
import { parseTime } from "./ruoyi";

// 标签纸规格(mm)；a4 时标签按 100×150 打印并居中在 A4 纸上
export const LABEL_SIZES = [
  { value: "100x100", label: "100×100", width: 100, height: 100 },
  { value: "100x150", label: "100×150", width: 100, height: 150 },
  { value: "a4", label: "A4", width: 100, height: 150 }
];
const SIZE_KEY = "sulianda.label.size";
const COMPANY = process.env.VUE_APP_TITLE || "速联达国际物流";
const MM_TO_PX = 96 / 25.4;

let logoDataUrl; // undefined=未加载 ""=加载失败 其余=data URL

export function getSavedLabelSize() {
  const saved = localStorage.getItem(SIZE_KEY);
  return LABEL_SIZES.some(s => s.value === saved) ? saved : LABEL_SIZES[0].value;
}

export function saveLabelSize(size) {
  localStorage.setItem(SIZE_KEY, size);
}

/** logo 转成 data URL，这样标签页面不依赖站点路径，打印前也不用等图片加载 */
function loadLogo() {
  if (logoDataUrl !== undefined) {
    return Promise.resolve(logoDataUrl);
  }
  return fetch(logoUrl)
    .then(r => r.blob())
    .then(blob => new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    }))
    .catch(() => "")
    .then(url => {
      logoDataUrl = url;
      return url;
    });
}

function esc(s) {
  const map = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };
  return String(s == null ? "" : s).replace(/[&<>"']/g, c => map[c]);
}

/**
 * 箱号 Code128 条码(<svg> 字符串)，比可用宽度宽时等比缩小
 * 箱号格式已限制为 ASCII；万一编码失败返回空串，标签上仍有箱号文字
 */
function barcodeSvg(text, maxPx, heightPx) {
  try {
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    window.JsBarcode(svg, text, { format: "CODE128", width: 2, height: heightPx, displayValue: false, margin: 12 });
    const w = parseFloat(svg.getAttribute("width")) || 0;
    const h = parseFloat(svg.getAttribute("height")) || heightPx;
    const cssWidth = w > maxPx ? maxPx : w;
    svg.setAttribute("width", cssWidth);
    svg.setAttribute("height", Math.round((h * cssWidth) / w * 100) / 100);
    return svg.outerHTML;
  } catch (e) {
    console.error("箱唛条码生成失败", text, e);
    return "";
  }
}

function labelHtml(box, ctx) {
  const packages = box.packages || [];
  const count = packages.length || box.packageCount || 0;
  const custNames = box.custNames || [...new Set(packages.map(p => p.custName).filter(Boolean))].join("、");
  const weight = box.weight != null ? `${box.weight} kg` : "";
  const size = [box.length, box.width, box.height].every(v => v != null) ? `${box.length}×${box.width}×${box.height} cm` : "";
  const pkgItems = packages
    .map(p => `<li><span class="mono">${esc(p.trackingNo)}</span>${p.expressCompany ? ` <span class="muted">${esc(p.expressCompany)}</span>` : ""}</li>`)
    .join("");
  return `<div class="page"><div class="sheet">
    <div class="head">
      <div class="brand">${ctx.logo ? `<img src="${ctx.logo}" alt="">` : ""}<span>${esc(COMPANY)}</span></div>
      <div class="route">${esc(box.category || "")}</div>
    </div>
    <div class="code">${barcodeSvg(box.boxNo, ctx.barMaxPx, ctx.barHeightPx)}</div>
    <div class="boxno">${esc(box.boxNo)}</div>
    <table class="info">
      <tr><th>客户</th><td>${esc(custNames)}</td><th>件数</th><td class="num">${count}</td></tr>
      <tr><th>重量</th><td>${esc(weight)}</td><th>尺寸</th><td>${esc(size)}</td></tr>
      <tr><th>国外单号</th><td colspan="3" class="mono">${esc(box.trackingNoAbroad || "")}</td></tr>
      <tr><th>装箱时间</th><td colspan="3">${box.packDate ? esc(parseTime(box.packDate)) : ""}</td></tr>
      <tr><th>备注</th><td colspan="3">${esc(box.remark || "")}</td></tr>
    </table>
    ${ctx.showPackages ? `<div class="pkgs"><div class="pkgs-title">箱内包裹 ${count} 件</div><ol>${pkgItems}</ol></div>` : ""}
    <div class="foot">
      <span>打印时间 ${esc(ctx.printedAt)}${ctx.operator ? `　${esc(ctx.operator)}` : ""}</span>
      <span>${ctx.total > 1 ? `本批第 ${ctx.index + 1} 箱 / 共 ${ctx.total} 箱` : "箱唛"}</span>
    </div>
  </div></div>`;
}

function pageCss(spec) {
  const a4 = spec.value === "a4";
  const pageW = a4 ? 210 : spec.width;
  const pageH = a4 ? 297 : spec.height;
  // .page 比 @page 短 1mm，避免像素取整溢出到下一张空白页
  return `
@page { size: ${pageW}mm ${pageH}mm; margin: 0; }
* { box-sizing: border-box; }
html, body { margin: 0; padding: 0; }
body { font-family: "Microsoft YaHei", "PingFang SC", "Hiragino Sans GB", "Noto Sans CJK SC", Arial, sans-serif; color: #000; }
.page { width: ${pageW}mm; height: calc(${pageH}mm - 1mm); page-break-after: always; break-after: page; display: flex; justify-content: center; ${a4 ? "align-items: center;" : "align-items: flex-start;"} }
.page:last-child { page-break-after: auto; break-after: auto; }
.sheet { width: ${spec.width}mm; height: calc(${spec.height}mm - 1mm); padding: 4mm 5mm 3mm; display: flex; flex-direction: column; background: #fff; }
.head { display: flex; align-items: center; justify-content: space-between; border-bottom: 0.5mm solid #000; padding-bottom: 1.5mm; }
.brand { display: flex; align-items: center; gap: 2mm; font-size: 13px; font-weight: 700; }
.brand img { width: 9mm; height: 9mm; object-fit: contain; }
.route { min-width: 26mm; text-align: center; font-size: 13px; font-weight: 700; border: 0.5mm solid #000; padding: 0.6mm 2.5mm; }
.code { text-align: center; margin-top: 2.5mm; line-height: 0; min-height: 12mm; }
.boxno { text-align: center; font-family: Arial, Helvetica, sans-serif; font-weight: 700; font-size: 20px; letter-spacing: 1px; margin-top: 1mm; }
table.info { width: 100%; border-collapse: collapse; margin-top: 2.5mm; font-size: 11px; }
table.info th, table.info td { border: 0.3mm solid #000; padding: 0.8mm 1.5mm; text-align: left; line-height: 1.3; word-break: break-all; }
table.info th { width: 17mm; font-weight: 400; background: #f2f2f2; white-space: nowrap; }
table.info td.num { text-align: center; font-weight: 700; font-size: 13px; }
.pkgs { flex: 1; min-height: 0; overflow: hidden; margin-top: 2mm; font-size: 9.5px; }
.pkgs-title { font-weight: 700; margin-bottom: 0.5mm; }
.pkgs ol { margin: 0; padding-left: 5mm; line-height: 1.4; }
.mono { font-family: Consolas, Menlo, "Courier New", monospace; }
.muted { color: #555; }
.foot { display: flex; justify-content: space-between; font-size: 9px; border-top: 0.3mm solid #000; padding-top: 0.8mm; margin-top: 1.5mm; }
@media screen { body { background: #e8eaee; padding: 12px 0; } .page { width: auto; height: auto; margin: 0 auto; } .sheet { box-shadow: 0 1px 8px rgba(0,0,0,.25); } }
@media print { * { -webkit-print-color-adjust: exact; print-color-adjust: exact; } }
`;
}

/**
 * 生成箱唛页面 HTML
 * @param boxes  箱列表(需含 packages，即 /warehouse/box/{id} 的返回)
 * @param options { size: LABEL_SIZES.value, showPackages: 是否显示箱内单号, operator: 操作人 }
 */
export async function buildLabelHtml(boxes, options) {
  const spec = LABEL_SIZES.find(s => s.value === options.size) || LABEL_SIZES[0];
  const logo = await loadLogo();
  const ctx = {
    logo,
    showPackages: options.showPackages !== false,
    operator: options.operator || "",
    printedAt: parseTime(new Date()),
    total: boxes.length,
    // 条码可用宽度 = 标签宽 - 左右各 5mm 内边距
    barMaxPx: Math.floor((spec.width - 10) * MM_TO_PX),
    barHeightPx: Math.round(13 * MM_TO_PX)
  };
  const labels = boxes.map((box, index) => labelHtml(box, { ...ctx, index }));
  return `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="utf-8"><title>箱唛 ${esc(boxes[0] ? boxes[0].boxNo : "")}</title><style>${pageCss(spec)}</style></head><body>${labels.join("")}</body></html>`;
}

/**
 * 在隐藏 iframe 里打印 HTML，返回 Promise(打印对话框关闭后 resolve)
 * 不能用 display:none 的 iframe(Chrome 不打印)，用 fixed + 0 尺寸
 */
export function printHtml(html) {
  return new Promise((resolve, reject) => {
    const iframe = document.createElement("iframe");
    iframe.setAttribute("title", "打印");
    iframe.style.cssText = "position:fixed;right:0;bottom:0;width:0;height:0;border:0;";
    document.body.appendChild(iframe);
    const win = iframe.contentWindow;
    let finished = false;
    const finish = () => {
      if (finished) {
        return;
      }
      finished = true;
      setTimeout(() => iframe.remove(), 500);
      resolve();
    };
    win.addEventListener("afterprint", finish);
    try {
      win.document.open();
      win.document.write(html);
      win.document.close();
    } catch (e) {
      finish();
      reject(e);
      return;
    }
    // 等文档和图片(data URL logo)就绪再打印，最多等 3 秒
    let waited = 0;
    const printWhenReady = () => {
      const ready = win.document.readyState === "complete" && Array.from(win.document.images).every(img => img.complete);
      if (ready || waited >= 3000) {
        try {
          win.focus();
          win.print(); // Chrome/Edge 会阻塞到对话框关闭；Firefox 异步，由 afterprint 收尾
          finish();
        } catch (e) {
          finish();
          reject(e);
        }
        return;
      }
      waited += 50;
      setTimeout(printWhenReady, 50);
    };
    printWhenReady();
  });
}
