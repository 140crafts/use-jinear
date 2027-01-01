import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useFontStylesheets from "@/hooks/useFontStylesheets";
import useTranslation from "@/locales/useTranslation";
import {isMissionPassedEffect, MISSION_PASSED_FONTS} from "@/theme/easterEggs";
import React, {useMemo} from "react";
import BlindsShadow from "./blindsShadow/BlindsShadow";
import Confetti from "./confetti/Confetti";
import styles from "./EasterEggEffects.module.css";
import MissionPassedScreen from "./missionPassedScreen/MissionPassedScreen";
import PalmShadow from "./palmShadow/PalmShadow";
import Snow from "./snow/Snow";

const EasterEggEffects: React.FC = () => {
    const {preferences, playingTaskCompletedEffect, clearPlayingTaskCompletedEffect} = useThemeSettings();
    const {t} = useTranslation();
    const {ambientEffect, taskCompletedEffect} = preferences;
    const fontsOfTaskCompletedEffect = useMemo(
        () => isMissionPassedEffect(taskCompletedEffect) ? [MISSION_PASSED_FONTS[taskCompletedEffect]] : [],
        [taskCompletedEffect]
    );
    useFontStylesheets(fontsOfTaskCompletedEffect);

    return (
        <div className={styles.container} aria-hidden={true}>
            {ambientEffect == "snow" && <Snow/>}
            {ambientEffect == "palmShadow" && <PalmShadow/>}
            {ambientEffect == "blindsShadow" && <BlindsShadow/>}

            {fontsOfTaskCompletedEffect.map(font => (
                <span key={font.id} className={styles.fontPreloader} style={{fontFamily: font.family}}>{t("easterEggMissionPassed")}</span>
            ))}
            {playingTaskCompletedEffect?.effect == "confetti" &&
                <Confetti key={playingTaskCompletedEffect.playId} onEnd={clearPlayingTaskCompletedEffect}/>}
            {playingTaskCompletedEffect && isMissionPassedEffect(playingTaskCompletedEffect.effect) &&
                <MissionPassedScreen
                    key={playingTaskCompletedEffect.playId}
                    effect={playingTaskCompletedEffect.effect}
                    taskTitle={playingTaskCompletedEffect.taskTitle}
                    onEnd={clearPlayingTaskCompletedEffect}
                />}
        </div>
    );
};

export default EasterEggEffects;
