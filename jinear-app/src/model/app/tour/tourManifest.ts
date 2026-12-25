import type {ThemeAppearance} from "@/theme/themeTypes";

export type TourLanguage = "en" | "tr";

export type TourText = Record<TourLanguage, string>;

export interface TourStepMedia {
    webm: string;
    mp4: string;
    poster: string;
    subtitles: Record<TourLanguage, string>;
}

export interface TourStep {
    name: string;
    title: TourText;
    explanation: TourText;
    media: Record<ThemeAppearance, TourStepMedia>;
}

export interface TourManifest {
    formatVersion: number;
    steps: TourStep[];
}
