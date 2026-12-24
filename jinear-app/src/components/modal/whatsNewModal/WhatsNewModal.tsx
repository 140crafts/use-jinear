import Button, {ButtonVariants} from "@/components/button";
import {useOpenTour} from "@/hooks/useOpenTour";
import useTranslation from "@/locales/useTranslation";
import {closeWhatsNewModal, selectWhatsNewModalVisible} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {CHANGELOG} from "@/util/constants";
import React from "react";
import {LuArrowUpRight, LuCirclePlay, LuNewspaper} from "react-icons/lu";
import Modal from "../modal/Modal";
import styles from "./WhatsNewModal.module.css";

const WhatsNewModal: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectWhatsNewModalVisible);

    const close = () => {
        dispatch(closeWhatsNewModal());
    };
    const {openTour, isTourLoading} = useOpenTour(close);

    return (
        <Modal
            visible={visible}
            width="medium-fixed"
            title={t("whatsNewButtonLabel")}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.content}
        >
            <Button
                href={CHANGELOG}
                target="_blank"
                variant={ButtonVariants.filled}
                className={styles.button}
                onClick={close}
            >
                <LuNewspaper className={styles.icon}/>
                <span className={styles.label}>{t("whatsNewModalBlogButton")}</span>
                <LuArrowUpRight className={styles.icon}/>
            </Button>
            <Button
                loading={isTourLoading}
                disabled={isTourLoading}
                variant={ButtonVariants.filled}
                className={styles.button}
                onClick={openTour}
            >
                <LuCirclePlay className={styles.icon}/>
                <span className={styles.label}>{t("whatsNewModalTourButton")}</span>
            </Button>
        </Modal>
    );
};

export default WhatsNewModal;
