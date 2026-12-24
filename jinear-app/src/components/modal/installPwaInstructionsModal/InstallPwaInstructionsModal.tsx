import Button, {ButtonVariants} from "@/components/button";
import Modal from "@/components/modal/modal/Modal";
import {useInstallPrompt} from "@/components/onInstallPromptEventProvider/OnInstallPromptEventProvider";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {closeInstallPwaInstructionsModal, selectInstallPwaInstructionsModalVisible} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {type InstallPlatform, retrieveInstallPlatform} from "@/util/installPlatform";
import React from "react";
import styles from "./InstallPwaInstructionsModal.module.css";

const STEPS_BY_PLATFORM: Record<InstallPlatform, StringKeys[]> = {
    ios: ["installModalIosStep1", "installModalIosStep2", "installModalIosStep3", "installModalIosStep4"],
    android: ["installModalAndroidStep1", "installModalAndroidStep2", "installModalAndroidStep3"],
    macSafari: ["installModalMacSafariStep1", "installModalMacSafariStep2", "installModalMacSafariStep3"],
    computer: ["installModalComputerStep1", "installModalComputerStep2", "installModalComputerStep3"]
};

const InstallPwaInstructionsModal: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectInstallPwaInstructionsModalVisible);
    const {isInstallPromptAvailable, showInstallPrompt} = useInstallPrompt();
    const platform = retrieveInstallPlatform();
    const isOnComputer = platform == "computer" || platform == "macSafari";

    const close = () => {
        dispatch(closeInstallPwaInstructionsModal());
    };

    const install = async () => {
        const isAccepted = await showInstallPrompt();
        if (isAccepted) {
            close();
        }
    };

    const withAddress = (key: StringKeys) => t(key).replace("${address}", window.location.host);

    return (
        <Modal
            visible={visible}
            width="medium-fixed"
            title={t("installModalTitle")}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.content}
        >
            <span>{t("installModalText")}</span>
            {isInstallPromptAvailable ? (
                <Button variant={ButtonVariants.contrast} onClick={install}>
                    {t("installModalInstallButton")}
                </Button>
            ) : (
                <ol className={styles.steps}>
                    {STEPS_BY_PLATFORM[platform].map((step) => <li key={step}>{withAddress(step)}</li>)}
                </ol>
            )}
            {isOnComputer && <span className={styles.phoneText}>{withAddress("installModalPhoneText")}</span>}
        </Modal>
    );
};

export default InstallPwaInstructionsModal;
