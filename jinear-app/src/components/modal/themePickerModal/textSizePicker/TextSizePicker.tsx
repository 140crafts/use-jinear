import Button from "@/components/button";
import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {findTextSize, TEXT_SIZE_LABEL_KEYS, THEME_TEXT_SIZES} from "@/theme/themeTextSizes";
import type {ThemeTextSize} from "@/theme/themeTypes";
import cn from "classnames";
import React from "react";
import styles from "./TextSizePicker.module.css";

const SAMPLE_TASK_KEYS: StringKeys[] = [
    "themePickerTextSizeSamplePlan",
    "themePickerTextSizeSampleDraft",
    "themePickerTextSizeSampleEdit",
    "themePickerTextSizeSampleShare",
    "themePickerTextSizeSampleSend",
];

const TextSizePicker: React.FC = () => {
    const {t} = useTranslation();
    const {preferences, setTextSizeId} = useThemeSettings();
    const currentTextSize = findTextSize(preferences.textSizeId);

    const sampleFontSizeOf = (textSize: ThemeTextSize) =>
        `calc(var(--body-font-size) * ${textSize.rootFontSizePercentage} / ${currentTextSize.rootFontSizePercentage})`;

    const accessibleLabelOf = (textSize: ThemeTextSize, stepIndex: number) => {
        const stepLabel = t("themePickerTextSizeStepLabel")
            .replace("${step}", `${stepIndex + 1}`)
            .replace("${stepCount}", `${THEME_TEXT_SIZES.length}`);
        const visibleLabelKey = TEXT_SIZE_LABEL_KEYS[textSize.id];
        return visibleLabelKey ? `${t(visibleLabelKey)}, ${stepLabel}` : stepLabel;
    };

    return (
        <section className={styles.section}>
            <h3>{t("themePickerTextSizeLabel")}</h3>
            <div className={styles.steps}>
                {THEME_TEXT_SIZES.map((textSize, stepIndex) => (
                    <Button
                        key={textSize.id}
                        className={cn(styles.step, textSize.id == currentTextSize.id && styles.selectedStep)}
                        aria-label={accessibleLabelOf(textSize, stepIndex)}
                        aria-pressed={textSize.id == currentTextSize.id}
                        onClick={() => setTextSizeId(textSize.id)}
                    >
                        <span className={styles.preview}>
                            <span className={styles.window} style={{fontSize: sampleFontSizeOf(textSize)}}>
                                {SAMPLE_TASK_KEYS.map(sampleTaskKey => (
                                    <span key={sampleTaskKey} className={styles.sampleTask}>{t(sampleTaskKey)}</span>
                                ))}
                            </span>
                        </span>
                        {TEXT_SIZE_LABEL_KEYS[textSize.id] && <span className={styles.stepLabel}>{t(TEXT_SIZE_LABEL_KEYS[textSize.id])}</span>}
                    </Button>
                ))}
            </div>
        </section>
    );
};

export default TextSizePicker;
