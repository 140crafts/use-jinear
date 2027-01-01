import ThemeContext from "@/store/context/themeContext";
import {applyThemeSnapshot, buildThemeSnapshot, saveBootSnapshot} from "@/theme/applyTheme";
import {findFont} from "@/theme/themeFonts";
import {loadThemePreferences, saveThemePreferences} from "@/theme/themePreferences";
import {findTheme, resolveTheme} from "@/theme/themeRegistry";
import type {AmbientEffect, CaretShape, PlayingTaskCompletedEffect, TaskCompletedEffect, ThemePreferences} from "@/theme/themeTypes";
import {submitThemeChangeWebviewEvent} from "@/util/webviewUtils";
import React, {useCallback, useContext, useEffect, useState} from "react";

interface ThemeProviderProps {
    children: React.ReactNode;
}

export function useThemeSettings() {
    return useContext(ThemeContext);
}

const ThemeProvider: React.FC<ThemeProviderProps> = ({children}) => {
    const [preferences, setPreferences] = useState<ThemePreferences>(loadThemePreferences);
    const [previewThemeId, setPreviewThemeId] = useState<string | null>(null);
    const [playingTaskCompletedEffect, setPlayingTaskCompletedEffect] = useState<PlayingTaskCompletedEffect | null>(null);

    const savedTheme = resolveTheme(preferences.themeId);
    const theme = findTheme(previewThemeId) ?? savedTheme;

    useEffect(() => {
        applyThemeSnapshot(buildThemeSnapshot(theme, findFont(preferences.fontId), preferences));
    }, [theme, preferences]);

    useEffect(() => {
        saveThemePreferences(preferences);
        saveBootSnapshot(buildThemeSnapshot(savedTheme, findFont(preferences.fontId), preferences));
        submitThemeChangeWebviewEvent(savedTheme.appearance);
    }, [preferences, savedTheme]);

    const selectTheme = (themeId: string) => {
        setPreviewThemeId(null);
        setPreferences(current => ({...current, themeId}));
    };

    const setFontId = (fontId: string) => setPreferences(current => ({...current, fontId}));
    const setTextSizeId = (textSizeId: string) => setPreferences(current => ({...current, textSizeId}));
    const setCaretShape = (caretShape: CaretShape) => setPreferences(current => ({...current, caretShape}));
    const setCursorId = (cursorId: string) => setPreferences(current => ({...current, cursorId}));
    const setTaskCompletedEffect = (taskCompletedEffect: TaskCompletedEffect) =>
        setPreferences(current => ({...current, taskCompletedEffect}));
    const setAmbientEffect = (ambientEffect: AmbientEffect) => setPreferences(current => ({...current, ambientEffect}));

    const playTaskCompletedEffect = (effect: TaskCompletedEffect, taskTitle?: string) =>
        setPlayingTaskCompletedEffect(current => ({playId: (current?.playId ?? 0) + 1, effect, taskTitle}));
    const clearPlayingTaskCompletedEffect = useCallback(() => setPlayingTaskCompletedEffect(null), []);

    return (
        <ThemeContext.Provider
            value={{
                theme,
                preferences,
                selectTheme,
                previewTheme: setPreviewThemeId,
                setFontId,
                setTextSizeId,
                setCaretShape,
                setCursorId,
                setTaskCompletedEffect,
                setAmbientEffect,
                playingTaskCompletedEffect,
                playTaskCompletedEffect,
                clearPlayingTaskCompletedEffect,
            }}>
            {children}
        </ThemeContext.Provider>
    );
};

export default ThemeProvider;
