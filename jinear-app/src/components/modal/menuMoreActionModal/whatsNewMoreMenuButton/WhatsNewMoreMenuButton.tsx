import Button from "@/components/button";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import {popWhatsNewModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import {LuCircleHelp} from "react-icons/lu";
import styles from "./WhatsNewMoreMenuButton.module.css";

interface WhatsNewMoreMenuButtonProps {
    requestClose: () => void;
}

const WhatsNewMoreMenuButton: React.FC<WhatsNewMoreMenuButtonProps> = ({requestClose}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const openWhatsNew = () => {
        requestClose();
        dispatch(popWhatsNewModal());
    };

    return (
        <div className={styles.infoContainer}>
            <div className={cn(styles.profilePicContainer, styles["profilePicContainer-without-profile-pic"])}>
                <div className={styles.firstLetter}>
                    <LuCircleHelp/>
                </div>
            </div>
            <Button className={styles.nameContainer} onClick={openWhatsNew}>
                <span className={styles.title}>{t("whatsNewButtonLabel")}</span>
            </Button>
        </div>
    );
};

export default WhatsNewMoreMenuButton;
