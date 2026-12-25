import {useCallback, useRef, useState} from "react";
import {toast} from "react-hot-toast";
import useRefetchActiveQueries from "@/hooks/useRefetchActiveQueries";
import useTranslation from "@/locales/useTranslation";

const MIN_REFRESH_INDICATION_DURATION_MS = 700;

const waitFor = (durationMs: number) => new Promise(resolve => setTimeout(resolve, durationMs));

const useRefreshOpenPageData = () => {
    const {t} = useTranslation();
    const refetchActiveQueries = useRefetchActiveQueries();
    const [isRefreshing, setIsRefreshing] = useState(false);
    const isRefreshingRef = useRef(false);

    const refreshOpenPageData = useCallback(async () => {
        if (isRefreshingRef.current) {
            return;
        }
        if (!navigator.onLine) {
            toast(t("refreshButtonOfflineMessage"));
            return;
        }
        isRefreshingRef.current = true;
        setIsRefreshing(true);
        const [{anyQueryFailedToReachServer}] = await Promise.all([
            refetchActiveQueries(),
            waitFor(MIN_REFRESH_INDICATION_DURATION_MS)
        ]);
        isRefreshingRef.current = false;
        setIsRefreshing(false);
        if (anyQueryFailedToReachServer) {
            toast(t("refreshButtonOfflineMessage"));
        }
    }, [refetchActiveQueries, t]);

    return {isRefreshing, refreshOpenPageData};
};

export default useRefreshOpenPageData;
