import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useRefreshOpenPageData from "@/hooks/useRefreshOpenPageData";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React from "react";
import {LuRefreshCw} from "react-icons/lu";
import styles from "./RefreshButton.module.css";

const RefreshButton: React.FC = () => {
    const {t} = useTranslation();
    const {isRefreshing, refreshOpenPageData} = useRefreshOpenPageData();

    return (
        <Button
            onClick={refreshOpenPageData}
            variant={ButtonVariants.hoverFilled2}
            heightVariant={ButtonHeight.short}
            className={styles.button}
            data-tooltip={t("refreshButtonLabel")}
            aria-label={t("refreshButtonLabel")}
            aria-busy={isRefreshing}
        >
            <LuRefreshCw className={cn('icon', isRefreshing && styles.spinningIcon)} size={16}/>
        </Button>
    );
};

export default RefreshButton;
