import {type AppearancePreferences, DEFAULT_APPEARANCE} from "../appearance/appearancePage";

export interface ProductHuntAppearance {
    name: string;
    preferences: AppearancePreferences;
}

export const PRODUCT_HUNT_APPEARANCES: ProductHuntAppearance[] = [
    {name: "light", preferences: DEFAULT_APPEARANCE},
    {name: "dark", preferences: {...DEFAULT_APPEARANCE, themeId: "jinear-classic-dark"}}
];

export const SHOWCASE_THEME_IDS = [
    "jinear-classic-light",
    "jinear-classic-dark",
    "dracula",
    "catppuccin-latte",
    "tokyo-night",
    "vscode-solarized-light",
    "nord",
    "github-dark-dimmed"
];

export const selectAppearances = (appearanceNames: string[]) =>
    appearanceNames.length === 0
        ? PRODUCT_HUNT_APPEARANCES
        : PRODUCT_HUNT_APPEARANCES.filter((appearance) => appearanceNames.includes(appearance.name));

export const appearanceNamesOf = (commandArguments: string[]) => {
    const appearanceFlagIndex = commandArguments.indexOf("--appearance");
    const appearanceValue = appearanceFlagIndex >= 0 ? commandArguments[appearanceFlagIndex + 1] ?? "" : "";
    return appearanceValue.split(",").map((name) => name.trim()).filter((name) => name.length > 0);
};
