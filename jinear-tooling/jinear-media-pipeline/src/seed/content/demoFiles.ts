import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {chromium, type Browser} from "playwright";

export interface DemoFile {
    key: string;
    fileName: string;
    contentType: string;
    bytes: Uint8Array;
}

interface ImageFileSpec {
    key: string;
    fileName: string;
    width: number;
    height: number;
    html: string;
}

interface PdfFileSpec {
    key: string;
    fileName: string;
    html: string;
}

const BRAND_BLUE = "#3b5bfd";
const BRAND_WARM = "#ffb648";
const INK = "#1d2033";
const MUTED = "#6b6f85";

const baseStyle = `
<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: -apple-system, "Segoe UI", "Helvetica Neue", Arial, sans-serif; color: ${INK}; }
.phone { width: 300px; height: 620px; border-radius: 44px; background: #0d0f1a; padding: 12px; box-shadow: 0 30px 60px rgba(20, 24, 60, .25); }
.screen { width: 100%; height: 100%; border-radius: 34px; background: #f7f8fc; overflow: hidden; padding: 56px 22px 22px; display: flex; flex-direction: column; gap: 14px; }
.title { font-size: 22px; font-weight: 700; }
.muted { color: ${MUTED}; font-size: 14px; line-height: 1.45; }
.card { background: #fff; border-radius: 16px; padding: 14px 16px; box-shadow: 0 1px 2px rgba(0,0,0,.06); display: flex; align-items: center; gap: 12px; font-size: 15px; font-weight: 600; }
.dot { width: 26px; height: 26px; border-radius: 50%; border: 2.5px solid ${BRAND_BLUE}; flex: none; }
.dot.done { background: ${BRAND_BLUE}; }
.button { margin-top: auto; background: ${BRAND_BLUE}; color: #fff; border-radius: 14px; padding: 15px; text-align: center; font-weight: 700; font-size: 16px; }
.page { padding: 56px 64px; }
h1 { font-size: 30px; margin-bottom: 8px; }
h2 { font-size: 18px; margin: 28px 0 10px; }
p, li { font-size: 13px; line-height: 1.6; color: #34384d; }
ul { padding-left: 20px; }
table { border-collapse: collapse; width: 100%; margin-top: 10px; }
td, th { border-bottom: 1px solid #e3e5ef; padding: 9px 6px; font-size: 13px; text-align: left; }
.bar { height: 6px; width: 120px; background: linear-gradient(90deg, ${BRAND_BLUE}, ${BRAND_WARM}); border-radius: 3px; margin: 18px 0 26px; }
</style>`;

const snowflakeIcon = `<svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="${BRAND_BLUE}" stroke-width="1.6" stroke-linecap="round"><path d="M12 2v20M4.5 6.5l15 11M19.5 6.5l-15 11M9 3.5l3 2.5 3-2.5M9 20.5l3-2.5 3 2.5"/></svg>`;

const phoneOf = (content: string) => `<div class="phone"><div class="screen">${content}</div></div>`;

const streakFreezeScreen = (company: string) => phoneOf(`
<div class="muted">${company}</div>
<div class="title">Streak freeze</div>
<div style="display:flex;flex-direction:column;align-items:center;gap:10px;margin-top:30px">
  ${snowflakeIcon}
  <div style="font-size:64px;font-weight:800;color:${BRAND_BLUE};line-height:1">21</div>
  <div style="font-weight:700">day streak</div>
</div>
<div class="muted" style="text-align:center;margin-top:12px">You missed yesterday, but your streak is safe. You have 1 freeze left this week.</div>
<div class="button">Got it</div>`);

const habitCards = (doneCount: number) => ["Drink water", "Read 10 pages", "Walk 8,000 steps", "Stretch"]
    .map((habit, index) => `<div class="card"><div class="dot ${index < doneCount ? "done" : ""}"></div>${habit}</div>`)
    .join("");

const widgetMockups = (company: string) => `
<div style="width:1200px;height:760px;background:linear-gradient(135deg,#5f7bff,#9a6bff 55%,${BRAND_WARM});display:flex;align-items:center;justify-content:center;gap:40px;padding:40px">
  <div style="width:170px;height:170px;border-radius:28px;background:rgba(255,255,255,.92);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px">
    <div style="width:92px;height:92px;border-radius:50%;background:conic-gradient(${BRAND_BLUE} 0 75%, #e3e7ff 75% 100%);display:flex;align-items:center;justify-content:center"><div style="width:70px;height:70px;border-radius:50%;background:#fff;display:flex;align-items:center;justify-content:center;font-weight:800;font-size:22px">3/4</div></div>
    <div style="font-size:12px;font-weight:700;color:${MUTED}">${company}</div>
  </div>
  <div style="width:360px;height:170px;border-radius:28px;background:rgba(255,255,255,.92);padding:16px;display:flex;flex-direction:column;gap:8px;font-size:14px;font-weight:600">
    ${["Drink water", "Read 10 pages", "Walk 8,000 steps", "Stretch"].map((habit, index) => `<div style="display:flex;align-items:center;gap:10px"><div class="dot ${index < 3 ? "done" : ""}" style="width:20px;height:20px"></div>${habit}</div>`).join("")}
  </div>
  <div style="width:360px;height:380px;border-radius:28px;background:rgba(255,255,255,.92);padding:20px;display:flex;flex-direction:column;gap:12px">
    <div style="font-weight:800;font-size:18px">This week</div>
    ${["Water", "Read", "Walk", "Stretch", "Sleep"].map((habit, row) => `<div style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:600"><div style="width:60px">${habit}</div>${[0, 1, 2, 3, 4, 5, 6].map((column) => `<div style="width:30px;height:30px;border-radius:9px;background:${(row + column) % 4 === 0 ? "#e3e7ff" : BRAND_BLUE}"></div>`).join("")}</div>`).join("")}
  </div>
</div>`;

const onboardingFlow = () => `
<div style="width:1200px;height:760px;background:#eef1fb;display:flex;align-items:center;justify-content:center;gap:48px">
  ${phoneOf(`<div class="muted">Step 1 of 3</div><div class="title">What do you want to build?</div>${["Move more", "Sleep better", "Read more", "Feel calmer"].map((goal, index) => `<div class="card" style="${index === 0 ? `outline:2px solid ${BRAND_BLUE}` : ""}">${goal}</div>`).join("")}<div class="button">Continue</div>`)}
  ${phoneOf(`<div class="muted">Step 2 of 3</div><div class="title">Pick one habit to start</div>${["Walk 8,000 steps", "Take the stairs", "Stretch for 5 minutes"].map((habit, index) => `<div class="card"><div class="dot ${index === 0 ? "done" : ""}"></div>${habit}</div>`).join("")}<div class="button">Continue</div>`)}
  ${phoneOf(`<div class="muted">Step 3 of 3</div><div class="title">When should we remind you?</div><div style="font-size:56px;font-weight:800;text-align:center;margin-top:40px;color:${BRAND_BLUE}">08:00</div><div class="muted" style="text-align:center">Every day. You can change it later.</div><div class="button">Start my first streak</div>`)}
</div>`;

const appStoreDraft = (company: string) => `
<div style="width:1200px;height:760px;background:#fff;display:flex;align-items:flex-start;justify-content:center;gap:36px;padding-top:40px">
  ${[
        {headline: "Habits on your home screen", content: habitCards(3), background: "#e9edff"},
        {headline: "Steps and sleep count themselves", content: `<div class="card"><div class="dot done"></div>Walk 8,000 steps</div><div class="card"><div class="dot done"></div>Sleep 7 hours</div><div class="muted">Synced with Apple Health</div>`, background: "#fff3df"},
        {headline: "A busy day will not break your streak", content: `<div style="display:flex;justify-content:center;margin-top:30px">${snowflakeIcon}</div><div style="text-align:center;font-weight:800;font-size:40px;color:${BRAND_BLUE}">21 days</div>`, background: "#e6f7ef"}
    ].map(({headline, content, background}) => `<div style="width:330px;height:680px;border-radius:28px;background:${background};display:flex;flex-direction:column;align-items:center;padding:28px 0;gap:22px"><div style="font-size:22px;font-weight:800;text-align:center;padding:0 24px">${headline}</div><div style="transform:scale(.82);transform-origin:top center">${phoneOf(`<div class="muted">${company}</div>${content}`)}</div></div>`).join("")}
</div>`;

interface CoverWave {
    path: string;
    color: string;
}

const coverOf = (backgroundFrom: string, backgroundTo: string, waves: CoverWave[]) => `
<svg width="1600" height="500" viewBox="0 0 1600 500" preserveAspectRatio="none" style="display:block">
  <defs><linearGradient id="background" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${backgroundFrom}"/><stop offset="1" stop-color="${backgroundTo}"/></linearGradient></defs>
  <rect width="1600" height="500" fill="url(#background)"/>
  ${waves.map(({path, color}) => `<path d="${path}" fill="${color}"/>`).join("")}
</svg>`;

const COVER_WAVE_PATHS = [
    "M0 210 C 260 90 520 330 800 220 S 1340 90 1600 230 V 500 H 0 Z",
    "M0 300 C 300 420 560 190 860 300 S 1360 400 1600 280 V 500 H 0 Z",
    "M0 400 C 240 320 540 460 820 390 S 1340 330 1600 410 V 500 H 0 Z"
];

const wavesOf = (colors: string[]): CoverWave[] => COVER_WAVE_PATHS.map((path, index) => ({path, color: colors[index]}));

const productCover = () => coverOf("#dfe6ff", "#c9d6ff", wavesOf(["#9db2ff", "#6d87ff", BRAND_BLUE]));

const marketingCover = () => coverOf("#fff1d6", "#ffd9b0", wavesOf(["#ffc887", "#ff9f5a", "#f97316"]));

const appIcon = (company: string) => `
<div style="width:256px;height:256px;background:linear-gradient(135deg,${BRAND_BLUE},#9a6bff 60%,${BRAND_WARM});display:flex;align-items:center;justify-content:center;color:#fff;font-size:160px;font-weight:800">${company.charAt(0).toUpperCase()}</div>`;

const logo = (company: string) => `
<div style="width:800px;height:800px;background:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:28px">
  <div style="width:260px;height:260px;border-radius:64px;background:linear-gradient(135deg,${BRAND_BLUE},#9a6bff 60%,${BRAND_WARM});display:flex;align-items:center;justify-content:center;color:#fff;font-size:150px;font-weight:800">${company.charAt(0).toUpperCase()}</div>
  <div style="font-size:64px;font-weight:800;letter-spacing:-1px">${company}</div>
</div>`;

const researchSummary = (company: string) => `
<div class="page">
  <div class="muted">${company} / Research</div>
  <h1>Onboarding research summary</h1>
  <div class="bar"></div>
  <p>We talked to 5 people who installed the app and left before they created their first habit. Each session took 30 minutes.</p>
  <h2>Key findings</h2>
  <ul>
    <li>4 of 5 people did not understand the goal picker.</li>
    <li>3 of 5 people skipped the reminder screen, then forgot the app.</li>
    <li>All of them liked the streak count. It is the reason they tried the app.</li>
  </ul>
  <h2>Recommendations</h2>
  <table>
    <tr><th>Change</th><th>Expected effect</th></tr>
    <tr><td>3 onboarding screens instead of 6</td><td>Fewer people leave before the first habit</td></tr>
    <tr><td>Reminder time with a default</td><td>More people keep the reminder on</td></tr>
    <tr><td>Show the streak on the first day</td><td>A reason to come back tomorrow</td></tr>
  </table>
</div>`;

const brandGuidelines = (company: string) => `
<div class="page">
  <div class="muted">${company}</div>
  <h1>Brand guidelines</h1>
  <div class="bar"></div>
  <h2>Colors</h2>
  <div style="display:flex;gap:14px;margin-top:8px">
    ${[[BRAND_BLUE, "Wave blue"], ["#9a6bff", "Dusk"], [BRAND_WARM, "Sunrise"], [INK, "Ink"]].map(([color, name]) => `<div><div style="width:110px;height:80px;border-radius:12px;background:${color}"></div><p><strong>${name}</strong><br>${color}</p></div>`).join("")}
  </div>
  <h2>Typography</h2>
  <p>Headlines use the system font in bold, with tight letter spacing. Body text is regular, 16 px or larger in the app.</p>
  <h2>Voice</h2>
  <ul>
    <li>Kind, not loud. We remind, we do not nag.</li>
    <li>Short sentences. One idea per sentence.</li>
    <li>Celebrate progress, never shame a missed day.</li>
  </ul>
  <h2>Logo</h2>
  <p>Keep a clear space around the logo that is at least the height of the letter. Do not stretch or recolor it.</p>
</div>`;

const releaseChecklist = (company: string) => `
<div class="page">
  <div class="muted">${company} / Releases</div>
  <h1>Release checklist</h1>
  <div class="bar"></div>
  <table>
    ${["Feature freeze", "QA pass on the smallest supported iPhone", "Upgrade test from the last version", "Release notes in all languages", "New screenshots if the UI changed", "Submit for review", "Staged rollout: 10%, 50%, 100%"].map((step) => `<tr><td style="width:30px">&#9744;</td><td>${step}</td></tr>`).join("")}
  </table>
</div>`;

const metricsReport = (company: string) => `
<div class="page">
  <div class="muted">${company}</div>
  <h1>Monthly metrics</h1>
  <div class="bar"></div>
  <table>
    <tr><th>Metric</th><th>Last month</th><th>This month</th></tr>
    <tr><td>Active users</td><td>41,200</td><td>44,900</td></tr>
    <tr><td>Day 7 retention</td><td>29%</td><td>31%</td></tr>
    <tr><td>Trial to paid</td><td>8.7%</td><td>9.2%</td></tr>
    <tr><td>App Store rating</td><td>4.5</td><td>4.6</td></tr>
    <tr><td>Support emails</td><td>312</td><td>268</td></tr>
  </table>
  <h2>Notes</h2>
  <p>Retention went up after the notification crash fix. The reminder bug after the clock change is the top support topic.</p>
</div>`;

const retentionCohorts = () => [
    "cohort_week,users,day_1,day_7,day_30",
    "week 1,3120,58%,30%,17%",
    "week 2,2980,60%,31%,18%",
    "week 3,3340,57%,29%,16%",
    "week 4,3510,61%,33%,19%",
    "week 5,3405,62%,34%,"
].join("\n");

const imageSpecsOf = (company: string): ImageFileSpec[] => [
    {key: "streakFreezeMockup", fileName: "streak-freeze-screen.png", width: 360, height: 680, html: `<div style="padding:30px">${streakFreezeScreen(company)}</div>`},
    {key: "widgetMockups", fileName: "widget-mockups.png", width: 1200, height: 760, html: widgetMockups(company)},
    {key: "onboardingFlow", fileName: "onboarding-flow-v3.png", width: 1200, height: 760, html: onboardingFlow()},
    {key: "appStoreDraft", fileName: "app-store-screenshots-draft.png", width: 1200, height: 760, html: appStoreDraft(company)},
    {key: "productCover", fileName: "product-cover.png", width: 1600, height: 500, html: productCover()},
    {key: "marketingCover", fileName: "marketing-cover.png", width: 1600, height: 500, html: marketingCover()},
    {key: "appIcon", fileName: "app-icon.png", width: 256, height: 256, html: appIcon(company)},
    {key: "logo", fileName: `${company.toLowerCase().replace(/[^a-z0-9]+/g, "-")}-logo.png`, width: 800, height: 800, html: logo(company)}
];

const pdfSpecsOf = (company: string): PdfFileSpec[] => [
    {key: "researchSummary", fileName: "onboarding-research-summary.pdf", html: researchSummary(company)},
    {key: "brandGuidelines", fileName: "brand-guidelines.pdf", html: brandGuidelines(company)},
    {key: "releaseChecklist", fileName: "release-checklist.pdf", html: releaseChecklist(company)},
    {key: "metricsReport", fileName: "monthly-metrics.pdf", html: metricsReport(company)}
];

const renderImage = async (browser: Browser, spec: ImageFileSpec): Promise<DemoFile> => {
    const page = await browser.newPage({viewport: {width: spec.width, height: spec.height}, deviceScaleFactor: 2});
    await page.setContent(`${baseStyle}${spec.html}`);
    const bytes = await page.screenshot({type: "png"});
    await page.close();
    return {key: spec.key, fileName: spec.fileName, contentType: "image/png", bytes};
};

const renderPdf = async (browser: Browser, spec: PdfFileSpec): Promise<DemoFile> => {
    const page = await browser.newPage();
    await page.setContent(`${baseStyle}${spec.html}`);
    const bytes = await page.pdf({format: "A4", printBackground: true});
    await page.close();
    return {key: spec.key, fileName: spec.fileName, contentType: "application/pdf", bytes};
};

const writeDemoFiles = async (folder: string, demoFiles: DemoFile[]) => {
    await mkdir(folder, {recursive: true});
    for (const demoFile of demoFiles) {
        await writeFile(join(folder, demoFile.fileName), demoFile.bytes);
    }
};

export const createDemoFiles = async (company: string, folder: string): Promise<Map<string, DemoFile>> => {
    const browser = await chromium.launch();
    const images = [];
    for (const spec of imageSpecsOf(company)) {
        images.push(await renderImage(browser, spec));
    }
    const pdfs = [];
    for (const spec of pdfSpecsOf(company)) {
        pdfs.push(await renderPdf(browser, spec));
    }
    await browser.close();
    const csv: DemoFile = {
        key: "retentionCohorts",
        fileName: "retention-cohorts.csv",
        contentType: "text/csv",
        bytes: new TextEncoder().encode(retentionCohorts())
    };
    const demoFiles = [...images, ...pdfs, csv];
    await writeDemoFiles(folder, demoFiles);
    return new Map(demoFiles.map((demoFile) => [demoFile.key, demoFile]));
};

