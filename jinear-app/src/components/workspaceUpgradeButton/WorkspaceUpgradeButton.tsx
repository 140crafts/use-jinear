import {useUpgradeWorkspacePlan} from "@/hooks/useUpgradeWorkspacePlan";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoSparkles} from "react-icons/io5";
import Button, {ButtonHeight, ButtonVariants} from "../button";
import styles from "./WorkspaceUpgradeButton.module.css";

interface WorkspaceUpgradeButtonProps {
    workspace: WorkspaceDto;
    variant: "ICON" | "FULL";
    className?: string;
}

const WorkspaceUpgradeButton: React.FC<WorkspaceUpgradeButtonProps> = ({workspace, variant, className}) => {
    const {t} = useTranslation();
    const {canUpgrade, popUpgradeModal} = useUpgradeWorkspacePlan(workspace);

    return canUpgrade ? (
        <Button
            heightVariant={ButtonHeight.short}
            variant={ButtonVariants.outline}
            className={cn(styles.container, className)}
            data-tooltip-right={variant == "ICON" ? t("workspaceTierUpgradeButton") : undefined}
            onClick={popUpgradeModal}
        >
            <IoSparkles/>
            {variant == "FULL" && (
                <>
                    <div className="spacer-w-1"/>
                    {t("workspaceTierUpgradeButton")}
                </>
            )}
        </Button>
    ) : null;
};

export default WorkspaceUpgradeButton;
