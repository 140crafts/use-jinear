import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useWidthLimit, {MOBILE_LAYOUT_BREAKPOINT} from "@/hooks/useWidthLimit";
import useTranslation from "@/locales/useTranslation";
import type {TourManifest} from "@/model/app/tour/tourManifest";
import type {AccountTourState} from "@/model/be/jinear-core";
import {useUpdateTourStateMutation} from "@/store/api/accountFlagApi";
import {selectCurrentAccount} from "@/store/slice/accountSlice";
import {closeTourModal, selectTourModalManifest, selectTourModalVisible} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {tourStateOf} from "@/util/accountTourState";
import cn from "classnames";
import React, {useRef, useState} from "react";
import BaseModal from "../baseModal/BaseModal";
import styles from "./TourModal.module.css";
import TourProgress from "./tourProgress/TourProgress";
import TourStepVideo from "./tourStepVideo/TourStepVideo";

interface TourModalProps {
}

interface TourStepsProps {
    manifest: TourManifest;
    onClose: (tourState: AccountTourState) => void;
}

const TourSteps: React.FC<TourStepsProps> = ({manifest: {steps}, onClose}) => {
    const {t, language} = useTranslation();
    const {theme} = useThemeSettings();
    const [stepIndex, setStepIndex] = useState<number>(0);
    const videoRef = useRef<HTMLVideoElement>(null);
    const step = steps[stepIndex];
    const isLastStep = stepIndex == steps.length - 1;
    const stepCount = t("tourModalStepCount").replace("${step}", `${stepIndex + 1}`).replace("${total}", `${steps.length}`);

    const goBack = () => setStepIndex(stepIndex - 1);
    const goForward = () => isLastStep ? onClose("COMPLETED") : setStepIndex(stepIndex + 1);
    const showNextStepAfterVideo = () => {
        if (!isLastStep) {
            goForward();
        }
    };

    return (
        <>
            <div className={styles.header}>
                <span className={styles.stepCount}>{stepCount}</span>
                <TourProgress steps={steps} currentStepIndex={stepIndex} currentVideoRef={videoRef}/>
                <Button onClick={() => onClose("SKIPPED")}>{t("tourModalSkipButton")}</Button>
            </div>
            <TourStepVideo
                key={`${step.name}-${theme.appearance}-${language}`}
                title={step.title[language]}
                media={step.media[theme.appearance]}
                language={language}
                videoRef={videoRef}
                onVideoEnd={showNextStepAfterVideo}
            />
            <div className={styles.text} aria-live="polite">
                <h2>{step.title[language]}</h2>
                <p>{step.explanation[language]}</p>
            </div>
            <div className={styles.actionBar}>
                <Button
                    disabled={stepIndex == 0}
                    heightVariant={ButtonHeight.mid}
                    variant={ButtonVariants.filled}
                    onClick={goBack}
                >
                    {t("tourModalBackButton")}
                </Button>
                <Button
                    heightVariant={ButtonHeight.mid}
                    variant={ButtonVariants.contrast}
                    onClick={goForward}
                >
                    {t(isLastStep ? "tourModalFinishButton" : "tourModalNextButton")}
                </Button>
            </div>
        </>
    );
};

const TourModal: React.FC<TourModalProps> = ({}) => {
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectTourModalVisible);
    const manifest = useTypedSelector(selectTourModalManifest);
    const currentAccount = useTypedSelector(selectCurrentAccount);
    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});
    const [updateTourState] = useUpdateTourStateMutation();

    const close = (tourState: AccountTourState) => {
        if (tourStateOf(currentAccount) == "WAITING") {
            updateTourState({tourState});
        }
        dispatch(closeTourModal());
    };

    return (
        <BaseModal
            visible={visible}
            width={isMobile ? "fullscreen" : "xxlarge"}
            contentContainerClass={cn(styles.container, isMobile && styles.containerFullscreen)}
        >
            {manifest && <TourSteps manifest={manifest} onClose={close}/>}
        </BaseModal>
    );
};

export default TourModal;
