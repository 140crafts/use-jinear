export type LookName = "paper" | "ember" | "night" | "cream" | "studio";

export interface Look {
    name: LookName;
    appearance: "light" | "dark";
    background: string;
    backgroundLayer: string;
    ink: string;
    inkSecondary: string;
    inkTertiary: string;
    accent: string;
    hairline: string;
    panel: string;
    headlineFont: string;
    bodyFont: string;
    monoFont: string;
    headlineWeight: number;
    headlineTracking: string;
    frameBorder: string;
    frameShadow: string;
    frameBackground: string;
    chipBackground: string;
    chipInk: string;
}

export const JINEAR_ORANGE = "#f56e0f";
export const WORDMARK_FONT = "'Rubik Mono One', 'Hanken Grotesk', sans-serif";

const SYSTEM_FONT = "-apple-system, BlinkMacSystemFont, 'SF Pro Display', 'SF Pro Text', Inter, 'Helvetica Neue', sans-serif";
const MONO_FONT = "'JetBrains Mono', ui-monospace, 'SF Mono', Menlo, monospace";

export const STUDIO_GRADIENT = "linear-gradient(90deg, #f56e0f 0%, #f2416b 55%, #9b5cf6 100%)";
export const STUDIO_WALLPAPER = "radial-gradient(55% 75% at 4% 0%, #ffb27a 0%, rgba(255,178,122,0) 72%), "
    + "radial-gradient(50% 70% at 100% 6%, #ff9cbc 0%, rgba(255,156,188,0) 72%), "
    + "radial-gradient(65% 85% at 78% 100%, #c6b0ff 0%, rgba(198,176,255,0) 72%), "
    + "radial-gradient(55% 80% at 8% 100%, #ffd8a8 0%, rgba(255,216,168,0) 72%), "
    + "#fde9e1";

export const LOOKS: Record<LookName, Look> = {
    paper: {
        name: "paper",
        appearance: "light",
        background: "#ffffff",
        backgroundLayer: "radial-gradient(1200px 700px at 50% 120%, #f5f5f7 0%, rgba(245,245,247,0) 70%)",
        ink: "#1d1d1f",
        inkSecondary: "#6e6e73",
        inkTertiary: "#86868b",
        accent: "#c2561a",
        hairline: "#d2d2d7",
        panel: "#f5f5f7",
        headlineFont: SYSTEM_FONT,
        bodyFont: SYSTEM_FONT,
        monoFont: MONO_FONT,
        headlineWeight: 700,
        headlineTracking: "-0.028em",
        frameBorder: "1px solid #d2d2d7",
        frameShadow: "0 40px 80px -20px rgba(0,0,0,0.18), 0 10px 30px -10px rgba(0,0,0,0.10)",
        frameBackground: "#ffffff",
        chipBackground: "#f5f5f7",
        chipInk: "#424245"
    },
    ember: {
        name: "ember",
        appearance: "light",
        background: "#f56e0f",
        backgroundLayer: "radial-gradient(1400px 1000px at 0% 0%, #f88a3a 0%, rgba(248,138,58,0) 65%), radial-gradient(1200px 900px at 100% 100%, #e35f05 0%, rgba(227,95,5,0) 70%)",
        ink: "#fffaf5",
        inkSecondary: "rgba(255,250,245,0.86)",
        inkTertiary: "rgba(255,250,245,0.7)",
        accent: "#1c1a16",
        hairline: "rgba(255,255,255,0.35)",
        panel: "rgba(255,255,255,0.12)",
        headlineFont: "'Hanken Grotesk', sans-serif",
        bodyFont: "'Hanken Grotesk', sans-serif",
        monoFont: MONO_FONT,
        headlineWeight: 800,
        headlineTracking: "-0.035em",
        frameBorder: "1px solid rgba(255,255,255,0.55)",
        frameShadow: "0 50px 100px -20px rgba(90,30,0,0.45), 0 18px 40px -12px rgba(90,30,0,0.35)",
        frameBackground: "#ffffff",
        chipBackground: "rgba(255,255,255,0.18)",
        chipInk: "#fffaf5"
    },
    cream: {
        name: "cream",
        appearance: "light",
        background: "#fbf9f6",
        backgroundLayer: "radial-gradient(900px 640px at 100% 0%, rgba(245,110,15,0.13) 0%, rgba(245,110,15,0) 70%), radial-gradient(700px 500px at 0% 100%, rgba(245,110,15,0.06) 0%, rgba(245,110,15,0) 70%)",
        ink: "#1c1a16",
        inkSecondary: "#4f4b43",
        inkTertiary: "#8a8378",
        accent: "#e0691c",
        hairline: "#e7e3dc",
        panel: "#f2eee8",
        headlineFont: "'Hanken Grotesk', sans-serif",
        bodyFont: "'Hanken Grotesk', sans-serif",
        monoFont: MONO_FONT,
        headlineWeight: 800,
        headlineTracking: "-0.035em",
        frameBorder: "1px solid #e7e3dc",
        frameShadow: "0 40px 90px -24px rgba(60,35,10,0.24), 0 12px 30px -12px rgba(60,35,10,0.14)",
        frameBackground: "#ffffff",
        chipBackground: "#f2eee8",
        chipInk: "#4f4b43"
    },
    studio: {
        name: "studio",
        appearance: "light",
        background: "#ffffff",
        backgroundLayer: "none",
        ink: "#1d1d1f",
        inkSecondary: "#6e6e73",
        inkTertiary: "#86868b",
        accent: "#e2560b",
        hairline: "#d2d2d7",
        panel: "#f5f5f7",
        headlineFont: SYSTEM_FONT,
        bodyFont: SYSTEM_FONT,
        monoFont: MONO_FONT,
        headlineWeight: 600,
        headlineTracking: "-0.018em",
        frameBorder: "0.5px solid rgba(0,0,0,0.22)",
        frameShadow: "0 30px 70px -10px rgba(70,25,45,0.38), 0 10px 24px -8px rgba(70,25,45,0.22)",
        frameBackground: "#ffffff",
        chipBackground: "#f5f5f7",
        chipInk: "#1d1d1f"
    },
    night: {
        name: "night",
        appearance: "dark",
        background: "#08090a",
        backgroundLayer: "radial-gradient(1100px 600px at 50% -10%, rgba(245,110,15,0.20) 0%, rgba(245,110,15,0) 70%), radial-gradient(900px 500px at 50% 110%, rgba(120,120,160,0.10) 0%, rgba(0,0,0,0) 70%)",
        ink: "#f7f8f8",
        inkSecondary: "#8a8f98",
        inkTertiary: "#62666d",
        accent: "#ff8a3d",
        hairline: "rgba(255,255,255,0.08)",
        panel: "rgba(255,255,255,0.03)",
        headlineFont: "'Inter Tight', 'Inter', sans-serif",
        bodyFont: "'Inter', sans-serif",
        monoFont: MONO_FONT,
        headlineWeight: 600,
        headlineTracking: "-0.035em",
        frameBorder: "1px solid rgba(255,255,255,0.12)",
        frameShadow: "0 0 0 1px rgba(0,0,0,0.6), 0 50px 120px -20px rgba(0,0,0,0.9), 0 0 120px -30px rgba(245,110,15,0.35)",
        frameBackground: "#101113",
        chipBackground: "rgba(255,255,255,0.06)",
        chipInk: "#d0d6e0"
    }
};

export const FONT_STYLESHEET_URL = "https://fonts.googleapis.com/css2?"
    + "family=Inter:wght@400;500;600;700"
    + "&family=Inter+Tight:wght@500;600;700;800"
    + "&family=Hanken+Grotesk:wght@500;600;700;800"
    + "&family=Rubik+Mono+One"
    + "&family=JetBrains+Mono:wght@400;500;700"
    + "&display=block";

export const LOADED_FONT_FACES = [
    "400 40px 'Inter'", "500 40px 'Inter'", "600 40px 'Inter'", "700 40px 'Inter'",
    "500 40px 'Inter Tight'", "600 40px 'Inter Tight'", "700 40px 'Inter Tight'", "800 40px 'Inter Tight'",
    "500 40px 'Hanken Grotesk'", "600 40px 'Hanken Grotesk'", "700 40px 'Hanken Grotesk'", "800 40px 'Hanken Grotesk'",
    "400 40px 'Rubik Mono One'",
    "400 40px 'JetBrains Mono'", "500 40px 'JetBrains Mono'", "700 40px 'JetBrains Mono'"
];
