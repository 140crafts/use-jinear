import useTranslation from "@/locales/useTranslation";
import {MISSION_PASSED_FONTS} from "@/theme/easterEggs";
import type {MissionPassedEffect} from "@/theme/themeTypes";
import cn from "classnames";
import React, {type AnimationEvent} from "react";
import styles from "./MissionPassedScreen.module.css";

interface MissionPassedScreenProps {
    effect: MissionPassedEffect;
    taskTitle?: string;
    onEnd: () => void;
}

const MissionPassedScreen: React.FC<MissionPassedScreenProps> = ({effect, taskTitle, onEnd}) => {
    const {t} = useTranslation();

    const endWithScreenAnimation = (event: AnimationEvent<HTMLDivElement>) => {
        if (event.target == event.currentTarget) {
            onEnd();
        }
    };

    return (
        <div
            className={cn(styles.screen, styles[effect])}
            style={{fontFamily: MISSION_PASSED_FONTS[effect].family}}
            onAnimationEnd={endWithScreenAnimation}
        >
            <div className={styles.message}>
                <span className={styles.missionPassed}>{t("easterEggMissionPassed")}</span>
                {taskTitle && <span className={cn(styles.taskTitle, "line-clamp")}>{taskTitle}</span>}
                <span className={styles.respect}>{t("easterEggRespect")}</span>
            </div>
        </div>
    );
};

export default MissionPassedScreen;
