import {useEffect, useState} from "react";
import {useLocation} from "react-router-dom";

const hasPreviousHistoryEntry = (): boolean =>
    window.navigation?.canGoBack ?? (window.history.state?.idx ?? 0) > 0;

const useCanGoBack = (): boolean => {
    const {key: currentHistoryEntryKey} = useLocation();
    const [canGoBack, setCanGoBack] = useState<boolean>(hasPreviousHistoryEntry);

    useEffect(() => {
        setCanGoBack(hasPreviousHistoryEntry());
    }, [currentHistoryEntryKey]);

    return canGoBack;
};

export default useCanGoBack;
