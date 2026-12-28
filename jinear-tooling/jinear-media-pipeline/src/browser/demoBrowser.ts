import {type Browser, type BrowserContext, chromium, type Page, type Response} from "playwright";
import type {FullSeedResult} from "../pipelineEnvironment";
import type {PersonRole} from "../seed/scenario";

export const DEMO_VIEWPORT = {width: 1440, height: 900};
export const DEMO_DEVICE_SCALE_FACTOR = 2;

const NOTIFICATION_PROMPT_REJECTED_STORAGE_KEY = "do-not-ask-notifications";
const BLOCKED_THIRD_PARTY_HOSTS = /(^|\.)(posthog\.com|googletagmanager\.com)$/;
const ONE_MINUTE_MILLIS = 60_000;
const API_REQUESTS_PER_MINUTE_BUDGET = 240;
const API_REQUESTS_PER_PAGE_LOAD = 35;
const RATE_LIMITED_STATUS = 429;
const SETTLE_AFTER_NETWORK_IDLE_MILLIS = 700;
const NETWORK_IDLE_TIMEOUT_MILLIS = 20_000;
const MAX_PAGE_LOAD_ATTEMPTS = 3;

export interface DemoBrowserOptions {
    viewport?: {width: number; height: number};
    deviceScaleFactor?: number;
}

export interface DemoLogin {
    username: string;
    email: string;
    password: string;
}

export interface DemoBrowser {
    browser: Browser;
    context: BrowserContext;
    page: Page;
    appUrl: string;
    seedResult: FullSeedResult;
    login: DemoLogin;
    openApp: (path: string) => Promise<void>;
    waitForApiBudget: (requestCount: number) => Promise<void>;
    waitForQuietPage: () => Promise<void>;
    close: () => Promise<void>;
}

const sleep = (millis: number) => new Promise((resolve) => setTimeout(resolve, millis));

export const demoLoginOf = (seedResult: FullSeedResult, role: PersonRole): DemoLogin => {
    const person = seedResult.people.find((candidate) => candidate.role === role);
    if (!person) {
        throw new Error(`The seed result has no person with the role ${role}.`);
    }
    return person;
};

const isThirdPartyAnalytics = (url: URL) => BLOCKED_THIRD_PARTY_HOSTS.test(url.hostname);

const rememberNotificationPromptAsRejected = (storageKey: string) => localStorage.setItem(storageKey, "true");

const createApiRequestLog = (page: Page, apiUrl: string) => {
    const apiHost = new URL(apiUrl).host;
    const requestTimes: number[] = [];
    let rateLimitedResponseCount = 0;
    page.on("request", (request) => {
        if (new URL(request.url()).host === apiHost) {
            requestTimes.push(Date.now());
        }
    });
    page.on("response", (response: Response) => {
        if (response.status() === RATE_LIMITED_STATUS) {
            rateLimitedResponseCount += 1;
        }
    });
    const requestsInLastMinute = () => {
        const oneMinuteAgo = Date.now() - ONE_MINUTE_MILLIS;
        return requestTimes.filter((requestTime) => requestTime > oneMinuteAgo);
    };
    const waitForApiBudget = async (requestCount: number) => {
        const recentRequests = requestsInLastMinute();
        const overBudgetCount = recentRequests.length + requestCount - API_REQUESTS_PER_MINUTE_BUDGET;
        if (overBudgetCount <= 0) {
            return;
        }
        const freeingRequestTime = recentRequests[Math.min(overBudgetCount, recentRequests.length) - 1];
        const waitMillis = freeingRequestTime + ONE_MINUTE_MILLIS - Date.now();
        console.log(`  Waiting ${Math.ceil(waitMillis / 1000)} s for the API rate limit.`);
        await sleep(waitMillis);
    };
    return {waitForApiBudget, rateLimitedResponseCount: () => rateLimitedResponseCount};
};

const waitForQuietPageOf = (page: Page) => async () => {
    await page.waitForLoadState("networkidle", {timeout: NETWORK_IDLE_TIMEOUT_MILLIS}).catch(() => undefined);
    await page.evaluate(() => document.fonts.ready.then(() => undefined));
    await sleep(SETTLE_AFTER_NETWORK_IDLE_MILLIS);
};

const logInToContext = async (context: BrowserContext, apiUrl: string, login: DemoLogin) => {
    const loginUrl = new URL("v1/auth/password/email", `${apiUrl.replace(/\/+$/, "")}/`);
    const response = await context.request.post(loginUrl.toString(), {data: {email: login.email, password: login.password, locale: "EN"}});
    if (!response.ok()) {
        throw new Error(`The browser login of ${login.username} failed with ${response.status()}.`);
    }
};

export const openDemoBrowser = async (
    appUrl: string,
    seedResult: FullSeedResult,
    login: DemoLogin = demoLoginOf(seedResult, "owner"),
    {viewport = DEMO_VIEWPORT, deviceScaleFactor = DEMO_DEVICE_SCALE_FACTOR}: DemoBrowserOptions = {}
): Promise<DemoBrowser> => {
    const browser = await chromium.launch();
    const context = await browser.newContext({
        viewport,
        deviceScaleFactor,
        timezoneId: "UTC",
        locale: "en-US",
        colorScheme: "light",
        reducedMotion: "no-preference"
    });
    await context.route(isThirdPartyAnalytics, (route) => route.abort());
    await context.addInitScript(rememberNotificationPromptAsRejected, NOTIFICATION_PROMPT_REJECTED_STORAGE_KEY);
    await logInToContext(context, seedResult.apiUrl, login);
    const page = await context.newPage();
    const apiRequestLog = createApiRequestLog(page, seedResult.apiUrl);
    const waitForQuietPage = waitForQuietPageOf(page);
    const appBaseUrl = appUrl.replace(/\/+$/, "");
    const openApp = async (path: string) => {
        for (let attempt = 1; ; attempt += 1) {
            await apiRequestLog.waitForApiBudget(API_REQUESTS_PER_PAGE_LOAD);
            const rateLimitedBefore = apiRequestLog.rateLimitedResponseCount();
            await page.goto(`${appBaseUrl}${path}`);
            await waitForQuietPage();
            const wasRateLimited = apiRequestLog.rateLimitedResponseCount() > rateLimitedBefore;
            if (!wasRateLimited) {
                return;
            }
            if (attempt >= MAX_PAGE_LOAD_ATTEMPTS) {
                throw new Error(`The API rate limit stopped ${path} ${attempt} times.`);
            }
            console.log(`  The API rate limit hit ${path}. Waiting one minute, then loading it again.`);
            await sleep(ONE_MINUTE_MILLIS);
        }
    };
    return {
        browser,
        context,
        page,
        appUrl: appBaseUrl,
        seedResult,
        login,
        openApp,
        waitForApiBudget: apiRequestLog.waitForApiBudget,
        waitForQuietPage,
        close: () => browser.close()
    };
};
