import Button from "@/components/button";
import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useFontStylesheets from "@/hooks/useFontStylesheets";
import useTranslation from "@/locales/useTranslation";
import {AMBIENT_EFFECTS, isMissionPassedEffect, MISSION_PASSED_FONTS, TASK_COMPLETED_EFFECTS} from "@/theme/easterEggs";
import type {AmbientEffect, TaskCompletedEffect} from "@/theme/themeTypes";
import {prefersReducedMotion} from "@/util/prefersReducedMotion";
import cn from "classnames";
import React from "react";
import type {IconType} from "react-icons";
import {LuBan, LuBlinds, LuPartyPopper, LuSnowflake, LuTreePalm} from "react-icons/lu";
import styles from "./EasterEggOptions.module.css";

const ICON_SIZE = 22;
const ALL_MISSION_PASSED_FONTS = Object.values(MISSION_PASSED_FONTS);

const AMBIENT_EFFECT_ICONS: Record<AmbientEffect, IconType> = {
    none: LuBan,
    snow: LuSnowflake,
    palmShadow: LuTreePalm,
    blindsShadow: LuBlinds,
};

const EasterEggOptions: React.FC = () => {
    const {t} = useTranslation();
    const {preferences, setTaskCompletedEffect, setAmbientEffect, playTaskCompletedEffect} = useThemeSettings();
    useFontStylesheets(ALL_MISSION_PASSED_FONTS);

    const pickTaskCompletedEffect = (effect: TaskCompletedEffect) => {
        setTaskCompletedEffect(effect);
        playTaskCompletedEffect(effect, t("themePickerPreviewTitle"));
    };

    const sampleOfTaskCompletedEffect = (effect: TaskCompletedEffect) => {
        if (isMissionPassedEffect(effect)) {
            return (
                <span className={styles.missionSample} style={{fontFamily: MISSION_PASSED_FONTS[effect].family}}>
                    {t("easterEggRespect")}
                </span>
            );
        }
        return effect == "confetti" ? <LuPartyPopper size={ICON_SIZE}/> : <LuBan size={ICON_SIZE}/>;
    };

    return (
        <>
            <section className={styles.section}>
                <div className={styles.sectionHeader}>
                    <h3>{t("easterEggTaskCompletedEffectLabel")}</h3>
                    <span className={styles.sectionHint}>{t("easterEggPickToPreviewHint")}</span>
                </div>
                <div className={styles.tileGrid}>
                    {TASK_COMPLETED_EFFECTS.map(({id, labelKey}) => (
                        <Button
                            key={id}
                            className={cn(styles.tile, id == preferences.taskCompletedEffect && styles.selectedTile)}
                            aria-pressed={id == preferences.taskCompletedEffect}
                            onClick={() => pickTaskCompletedEffect(id)}
                        >
                            <span className={styles.sample}>{sampleOfTaskCompletedEffect(id)}</span>
                            <span className={"bold"}>{t(labelKey)}</span>
                        </Button>
                    ))}
                </div>
            </section>

            <section className={styles.section}>
                <h3>{t("easterEggAmbientEffectLabel")}</h3>
                <div className={cn(styles.tileGrid, styles.ambientTileGrid)}>
                    {AMBIENT_EFFECTS.map(({id, labelKey}) => {
                        const Icon = AMBIENT_EFFECT_ICONS[id];
                        return (
                            <Button
                                key={id}
                                className={cn(styles.tile, id == preferences.ambientEffect && styles.selectedTile)}
                                aria-pressed={id == preferences.ambientEffect}
                                onClick={() => setAmbientEffect(id)}
                            >
                                <span className={styles.sample}><Icon size={ICON_SIZE}/></span>
                                <span className={"bold"}>{t(labelKey)}</span>
                            </Button>
                        );
                    })}
                </div>
            </section>

            {prefersReducedMotion() && <span className={styles.sectionHint}>{t("easterEggReducedMotionHint")}</span>}
        </>
    );
};

export default EasterEggOptions;
