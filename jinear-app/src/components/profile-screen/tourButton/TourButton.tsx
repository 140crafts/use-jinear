import Button, {ButtonVariants} from "@/components/button";
import {useOpenTour} from "@/hooks/useOpenTour";
import useTranslation from "@/locales/useTranslation";
import {closeAccountProfileModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import styles from "./TourButton.module.css";

const TourButton: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const closeProfile = () => {
        dispatch(closeAccountProfileModal());
    };
    const {openTour, isTourLoading} = useOpenTour(closeProfile);

    return (
        <div className={styles.container}>
            <h2>{t("tourSectionTitle")}</h2>
            <span className={styles.text}>{t("tourSectionText")}</span>
            <div className={styles.contentContainer}>
                <Button
                    disabled={isTourLoading}
                    loading={isTourLoading}
                    variant={ButtonVariants.filled}
                    onClick={openTour}
                >
                    {t("tourSectionButtonLabel")}
                </Button>
            </div>
        </div>
    );
};

export default TourButton;
