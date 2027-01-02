import type {StringKeys} from "@/locales/useTranslation";
import type {AmbientEffect, MissionPassedEffect, TaskCompletedEffect, ThemeFont} from "@/theme/themeTypes";

export const TASK_COMPLETED_EFFECTS: { id: TaskCompletedEffect; labelKey: StringKeys }[] = [
    {id: "none", labelKey: "easterEggEffectNone"},
    {id: "confetti", labelKey: "easterEggTaskCompletedConfetti"},
    {id: "missionWestCoast", labelKey: "easterEggTaskCompletedMissionWestCoast"},
    {id: "missionNeonCity", labelKey: "easterEggTaskCompletedMissionNeonCity"},
    {id: "missionBlockbuster", labelKey: "easterEggTaskCompletedMissionBlockbuster"},
];

export const AMBIENT_EFFECTS: { id: AmbientEffect; labelKey: StringKeys }[] = [
    {id: "none", labelKey: "easterEggEffectNone"},
    {id: "snow", labelKey: "easterEggAmbientSnow"},
    {id: "palmShadow", labelKey: "easterEggAmbientPalmShadow"},
    {id: "blindsShadow", labelKey: "easterEggAmbientBlindsShadow"},
];

export const MISSION_PASSED_FONTS: Record<MissionPassedEffect, ThemeFont> = {
    missionWestCoast: {id: "pirata-one", name: "Pirata One", family: `"Pirata One", serif`, googleFontsFamily: "Pirata+One"},
    missionNeonCity: {id: "yesteryear", name: "Yesteryear", family: `"Yesteryear", cursive`, googleFontsFamily: "Yesteryear"},
    missionBlockbuster: {id: "oswald", name: "Oswald", family: `"Oswald", sans-serif`, googleFontsFamily: "Oswald:wght@600"},
};

export const isMissionPassedEffect = (effect: TaskCompletedEffect): effect is MissionPassedEffect =>
    effect in MISSION_PASSED_FONTS;

export const isKnownTaskCompletedEffect = (effectId?: string | null): boolean =>
    TASK_COMPLETED_EFFECTS.some(effect => effect.id == effectId);

export const isKnownAmbientEffect = (effectId?: string | null): boolean =>
    AMBIENT_EFFECTS.some(effect => effect.id == effectId);
