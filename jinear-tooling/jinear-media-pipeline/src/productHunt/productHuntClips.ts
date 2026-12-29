import type {ProductClip} from "../record/productClips";

const PREVIEWED_THEME_IDS = ["vscode-dark-modern", "vscode-monokai", "vscode-solarized-light", "vscode-abyss", "vscode-quiet-light", "vscode-kimbie-dark"];
const THEME_PREVIEW_HOLD_MILLIS = 750;
const THEME_PREVIEW_REST_POINT = {x: 1180, y: 640};

const themePreview: ProductClip = {
    name: "theme-preview",
    startPoint: THEME_PREVIEW_REST_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project("product")),
    perform: async ({demo}, performer) => {
        const page = demo.page;
        await performer.pause(700);
        await performer.click(page.getByRole("button", {name: "Account menu"}));
        await performer.click(page.getByRole("menuitem", {name: "Change theme"}));
        await page.locator("[data-theme-id]").first().waitFor({state: "visible"});
        await performer.pause(500);
        for (const themeId of PREVIEWED_THEME_IDS) {
            await performer.moveToElement(page.locator(`[data-theme-id='${themeId}']`));
            await performer.pause(THEME_PREVIEW_HOLD_MILLIS);
        }
        await performer.moveTo(THEME_PREVIEW_REST_POINT);
        await performer.press("Escape");
        await performer.pause(900);
    }
};

export const productHuntClips: ProductClip[] = [themePreview];
