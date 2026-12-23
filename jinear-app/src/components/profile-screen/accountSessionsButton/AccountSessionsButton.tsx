import Button, {ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import {popAccountSessionsModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import styles from "./AccountSessionsButton.module.css";

const AccountSessionsButton: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const openAccountSessions = () => {
        dispatch(popAccountSessionsModal());
    };

    return (
        <div className={styles.container}>
            <h2>{t("accountSessionsTitle")}</h2>
            <span className={styles.text}>{t("accountSessionsSectionText")}</span>
            <div className={styles.contentContainer}>
                <Button variant={ButtonVariants.filled} onClick={openAccountSessions}>
                    {t("accountSessionsButtonLabel")}
                </Button>
            </div>
        </div>
    );
};

export default AccountSessionsButton;
