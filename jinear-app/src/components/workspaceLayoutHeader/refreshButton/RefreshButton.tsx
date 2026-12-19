import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useRefetchActiveQueries from "@/hooks/useRefetchActiveQueries";
import useTranslation from "@/locales/useTranslation";
import cn from "classnames";
import React, {useState} from "react";
import {toast} from "react-hot-toast";
import {LuRefreshCw} from "react-icons/lu";
import styles from "./RefreshButton.module.css";

const MIN_SPIN_DURATION_MS = 700;

const waitFor = (durationMs: number) => new Promise(resolve => setTimeout(resolve, durationMs));

const RefreshButton: React.FC = () => {
    const {t} = useTranslation();
    const refetchActiveQueries = useRefetchActiveQueries();
    const [isRefreshing, setIsRefreshing] = useState(false);

    const refetchOpenPageData = async () => {
        if (isRefreshing) {
            return;
        }
        if (!navigator.onLine) {
            toast(t("refreshButtonOfflineMessage"));
            return;
        }
        setIsRefreshing(true);
        const [{anyQueryFailedToReachServer}] = await Promise.all([
            refetchActiveQueries(),
            waitFor(MIN_SPIN_DURATION_MS)
        ]);
        setIsRefreshing(false);
        if (anyQueryFailedToReachServer) {
            toast(t("refreshButtonOfflineMessage"));
        }
    };

    return (
        <Button
            onClick={refetchOpenPageData}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            className={styles.button}
            data-tooltip={t("refreshButtonLabel")}
            aria-label={t("refreshButtonLabel")}
            aria-busy={isRefreshing}
        >
            <LuRefreshCw className={cn('icon', isRefreshing && styles.spinningIcon)} size={14}/>
        </Button>
    );
};

export default RefreshButton;
