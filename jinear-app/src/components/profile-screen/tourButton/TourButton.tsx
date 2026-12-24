import Button, {ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import {closeAccountProfileModal, popTourModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import Logger from "@/util/logger";
import {fetchTourManifest} from "@/util/tourManifest";
import React, {useState} from "react";
import {toast} from "react-hot-toast";
import styles from "./TourButton.module.css";

const logger = Logger("TourButton");

const TourButton: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [isManifestLoading, setIsManifestLoading] = useState<boolean>(false);

    const openTour = async () => {
        setIsManifestLoading(true);
        try {
            const manifest = await fetchTourManifest();
            dispatch(closeAccountProfileModal());
            dispatch(popTourModal({manifest}));
        } catch (error) {
            logger.error({message: "The tour could not be loaded.", error});
            toast(t("tourLoadFailedToast"));
        } finally {
            setIsManifestLoading(false);
        }
    };

    return (
        <div className={styles.container}>
            <h2>{t("tourSectionTitle")}</h2>
            <span className={styles.text}>{t("tourSectionText")}</span>
            <div className={styles.contentContainer}>
                <Button
                    disabled={isManifestLoading}
                    loading={isManifestLoading}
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
