import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useCanGoBack from "@/hooks/useCanGoBack";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuArrowLeft} from "react-icons/lu";
import {useNavigate} from "react-router-dom";
import styles from "./BackButton.module.css";

const BackButton: React.FC = () => {
    const {t} = useTranslation();
    const navigate = useNavigate();
    const canGoBack = useCanGoBack();

    return (
        <Button
            onClick={() => navigate(-1)}
            disabled={!canGoBack}
            variant={ButtonVariants.hoverFilled2}
            heightVariant={ButtonHeight.short}
            className={styles.button}
            data-tooltip={t("backButtonLabel")}
            aria-label={t("backButtonLabel")}
        >
            <LuArrowLeft className={'icon'} size={16}/>
        </Button>
    );
};

export default BackButton;
