import Button from "@/components/button";
import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {SYSTEM_CURSOR_ID, THEME_CURSORS} from "@/theme/themeCursors";
import {buildFontStylesheetUrl, findFont, THEME_FONTS} from "@/theme/themeFonts";
import type {CaretShape, ThemeFont} from "@/theme/themeTypes";
import cn from "classnames";
import React, {useEffect, useState} from "react";
import {RiCursorFill} from "react-icons/ri";
import TextSizePicker from "../textSizePicker/TextSizePicker";
import styles from "./FontAndCursorOptions.module.css";

const FONT_SAMPLE_TEXT = "Aa";
const CARET_SAMPLE_TEXT = "Ab";
const CARET_SHAPES: CaretShape[] = ["auto", "bar", "block", "underscore"];

const CARET_LABEL_KEYS: Record<CaretShape, StringKeys> = {
    auto: "themePickerCaretAuto",
    bar: "themePickerCaretBar",
    block: "themePickerCaretBlock",
    underscore: "themePickerCaretUnderscore",
};

const CARET_SAMPLE_CLASS_NAMES: Record<CaretShape, string> = {
    auto: styles.barCaret,
    bar: styles.barCaret,
    block: styles.blockCaret,
    underscore: styles.underscoreCaret,
};

const caretShapeSupported = () => typeof CSS != "undefined" && CSS.supports("caret-shape", "block");

const hasMouseCursor = () => window.matchMedia?.("(pointer: fine)").matches ?? true;

const isMonospaceFont = (font: ThemeFont) => font.family.includes("monospace");

const cursorImageUrlOf = (cursorId: string) => `/cursors/${cursorId}-cursor-default.svg`;

const addFontPreviewStylesheet = (href: string) => {
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href = href;
    document.head.appendChild(link);
    return link;
};

const useFontPreviewStylesheets = () => {
    useEffect(() => {
        const fontPreviewLinks = THEME_FONTS
            .map(buildFontStylesheetUrl)
            .filter((href): href is string => href != undefined)
            .map(addFontPreviewStylesheet);
        return () => fontPreviewLinks.forEach(link => link.remove());
    }, []);
};

const FontAndCursorOptions: React.FC = () => {
    const {t} = useTranslation();
    const {preferences, setFontId, setCaretShape, setCursorId} = useThemeSettings();
    const [hoveredFontId, setHoveredFontId] = useState<string | null>(null);
    useFontPreviewStylesheets();

    const previewFont = findFont(hoveredFontId ?? preferences.fontId);
    const deviceHasMouseCursor = hasMouseCursor();

    return (
        <>
            <section className={styles.section}>
                <div className={styles.sectionHeader}>
                    <h3>{t("themePickerCursorLabel")}</h3>
                    <span className={styles.sectionHint}>
                        {deviceHasMouseCursor ? t("themePickerCursorHoverHint") : t("themePickerCursorUnavailableHint")}
                    </span>
                </div>
                <div className={cn(styles.tileGrid, !deviceHasMouseCursor && styles.unavailableTileGrid)} inert={!deviceHasMouseCursor}>
                    {THEME_CURSORS.map(cursor => (
                        <Button
                            key={cursor.id}
                            className={cn(styles.tile, styles.cursorTile, cursor.id == preferences.cursorId && styles.selectedTile)}
                            data-cursor-preview={cursor.id}
                            aria-pressed={cursor.id == preferences.cursorId}
                            onClick={() => setCursorId(cursor.id)}
                        >
                            {cursor.id == SYSTEM_CURSOR_ID ?
                                <RiCursorFill className={styles.cursorIcon}/> :
                                <img className={styles.cursorIcon} src={cursorImageUrlOf(cursor.id)} alt={""}/>}
                            <span className={"bold"}>{t(cursor.labelKey)}</span>
                        </Button>
                    ))}
                </div>
            </section>

            <div className={styles.preview} style={{fontFamily: previewFont.family}}>
                <span className={styles.previewLabel}>{t("themePickerPreviewLabel")}</span>
                <span className={"subtitle"}>{t("themePickerPreviewTitle")}</span>
                <span className={styles.previewText}>{t("themePickerPreviewText")}</span>
            </div>

            <section className={styles.section}>
                <h3>{t("themePickerFontLabel")}</h3>
                <div className={styles.fontGrid} onMouseLeave={() => setHoveredFontId(null)}>
                    {THEME_FONTS.map(font => (
                        <Button
                            key={font.id}
                            className={cn(styles.tile, styles.fontTile, font.id == preferences.fontId && styles.selectedTile)}
                            style={{fontFamily: font.family}}
                            aria-pressed={font.id == preferences.fontId}
                            onMouseOver={() => setHoveredFontId(font.id)}
                            onClick={() => setFontId(font.id)}
                        >
                            <span className={cn("subtitle", styles.sample)}>{FONT_SAMPLE_TEXT}</span>
                            <span className={cn("bold", styles.fontName)}>{font.name}</span>
                            {isMonospaceFont(font) && <span className={styles.monoTag}>{t("themePickerFontMonoTag")}</span>}
                        </Button>
                    ))}
                </div>
            </section>

            <TextSizePicker/>

            {caretShapeSupported() &&
                <section className={styles.section}>
                    <h3>{t("themePickerCaretLabel")}</h3>
                    <div className={cn(styles.tileGrid, styles.caretGrid)}>
                        {CARET_SHAPES.map(shape => (
                            <Button
                                key={shape}
                                className={cn(styles.tile, styles.caretTile, shape == preferences.caretShape && styles.selectedTile)}
                                aria-pressed={shape == preferences.caretShape}
                                onClick={() => setCaretShape(shape)}
                            >
                                <span className={cn("subtitle", styles.caretSample, CARET_SAMPLE_CLASS_NAMES[shape])}>{CARET_SAMPLE_TEXT}</span>
                                <span className={"bold"}>{t(CARET_LABEL_KEYS[shape])}</span>
                            </Button>
                        ))}
                    </div>
                </section>}

        </>
    );
};

export default FontAndCursorOptions;
