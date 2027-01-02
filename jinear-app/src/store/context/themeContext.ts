import {createContext} from "react";
import {DEFAULT_THEME_IDS, resolveTheme} from "@/theme/themeRegistry";
import {SYSTEM_CURSOR_ID} from "@/theme/themeCursors";
import {DEFAULT_FONT_ID} from "@/theme/themeFonts";
import {DEFAULT_TEXT_SIZE_ID} from "@/theme/themeTextSizes";
import type {
    AmbientEffect,
    CaretShape,
    PlayingTaskCompletedEffect,
    TaskCompletedEffect,
    ThemeDefinition,
    ThemePreferences
} from "@/theme/themeTypes";

export interface ThemeContextValue {
    theme: ThemeDefinition;
    preferences: ThemePreferences;
    selectTheme: (themeId: string) => void;
    previewTheme: (themeId: string | null) => void;
    setFontId: (fontId: string) => void;
    setTextSizeId: (textSizeId: string) => void;
    setCaretShape: (caretShape: CaretShape) => void;
    setCursorId: (cursorId: string) => void;
    setTaskCompletedEffect: (taskCompletedEffect: TaskCompletedEffect) => void;
    setAmbientEffect: (ambientEffect: AmbientEffect) => void;
    playingTaskCompletedEffect: PlayingTaskCompletedEffect | null;
    playTaskCompletedEffect: (effect: TaskCompletedEffect, taskTitle?: string) => void;
    clearPlayingTaskCompletedEffect: () => void;
}

const ThemeContext = createContext<ThemeContextValue>({
    theme: resolveTheme(DEFAULT_THEME_IDS.dark),
    preferences: {
        themeId: DEFAULT_THEME_IDS.dark,
        fontId: DEFAULT_FONT_ID,
        textSizeId: DEFAULT_TEXT_SIZE_ID,
        caretShape: "auto",
        cursorId: SYSTEM_CURSOR_ID,
        taskCompletedEffect: "none",
        ambientEffect: "none",
    },
    selectTheme: () => {},
    previewTheme: () => {},
    setFontId: () => {},
    setTextSizeId: () => {},
    setCaretShape: () => {},
    setCursorId: () => {},
    setTaskCompletedEffect: () => {},
    setAmbientEffect: () => {},
    playingTaskCompletedEffect: null,
    playTaskCompletedEffect: () => {},
    clearPlayingTaskCompletedEffect: () => {},
});

export default ThemeContext;
