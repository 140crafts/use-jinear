import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import {popWhatsNewModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import {LuCircleHelp} from "react-icons/lu";
import styles from "./WhatsNewButton.module.css";

const WhatsNewButton: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const openWhatsNew = () => {
        dispatch(popWhatsNewModal());
    };

    return (
        <Button
            onClick={openWhatsNew}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            className={styles.button}
            shortcut="whatsNew"
            data-tooltip={t("whatsNewButtonLabel")}
        >
            <LuCircleHelp className={'icon'} size={14}/>
        </Button>
    );
};

export default WhatsNewButton;
