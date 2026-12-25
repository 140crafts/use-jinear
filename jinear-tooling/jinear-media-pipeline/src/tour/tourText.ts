export const TOUR_LANGUAGES = ["en", "tr"] as const;

export type TourLanguage = typeof TOUR_LANGUAGES[number];

export type TourText = Record<TourLanguage, string>;

export type TourCaptionValues = Record<string, string>;

export type TourCaptionTexts = Record<string, TourText>;

export interface RecordedTourCaption {
    startSeconds: number;
    endSeconds: number;
    key: string;
    values: TourCaptionValues;
}

const PLACEHOLDER_PATTERN = /\{(\w+)}/g;

export const fillTourText = (template: string, values: TourCaptionValues) =>
    template.replace(PLACEHOLDER_PATTERN, (placeholder, name: string) => {
        const value = values[name];
        if (value === undefined) {
            throw new Error(`The caption "${template}" needs a value for {${name}}.`);
        }
        return value;
    });

export const captionTextOf = (stepName: string, captions: TourCaptionTexts, key: string): TourText => {
    const caption = captions[key];
    if (!caption) {
        throw new Error(`The tour step ${stepName} has no caption "${key}".`);
    }
    return caption;
};
