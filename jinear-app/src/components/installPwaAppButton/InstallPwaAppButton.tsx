import React from "react";
import styles from "./InstallPwaAppButton.module.scss";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {LuMonitorDown} from "react-icons/lu";
import useTranslation from "@/locals/useTranslation";
import {useAppDispatch} from "@/store";
import {popInstallPwaInstructionsModal} from "@/slice/modalSlice";
import cn from "classnames";

interface InstallPwaAppButtonProps {
    className?: string;
    withLabel?: boolean;
}

const InstallPwaAppButton: React.FC<InstallPwaAppButtonProps> = ({className, withLabel = true}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const openInstallModal = () => {
        dispatch(popInstallPwaInstructionsModal());
    };

    return (
        <Button
            onClick={openInstallModal}
            className={cn(styles.pwaInstallButton, className)}
            heightVariant={ButtonHeight.short}
            variant={ButtonVariants.outline}
            data-tooltip-right={!withLabel ? t("headerInstallPwaButtonTooltip") : undefined}
        >
            <LuMonitorDown/>
            {withLabel &&
                <p className={styles.installButtonLabel}>
                    <b>{t("headerInstallPwaButtonLabel")}</b>
                </p>}
        </Button>
    );
};

export default InstallPwaAppButton;