import type {AuthRedirectInfoResponse} from "@/model/be/jinear-core";
import {useEffect, useState} from "react";

export const useGoogleOAuthRedirect = (retrieveRedirectInfo: () => Promise<AuthRedirectInfoResponse>) => {
    const [isRedirecting, setIsRedirecting] = useState(false);

    useEffect(() => {
        const resetWhenPageIsRestoredFromBackForwardCache = (event: PageTransitionEvent) => {
            if (event.persisted) {
                setIsRedirecting(false);
            }
        };
        window.addEventListener("pageshow", resetWhenPageIsRestoredFromBackForwardCache);
        return () => window.removeEventListener("pageshow", resetWhenPageIsRestoredFromBackForwardCache);
    }, []);

    const redirectToGoogle = async () => {
        setIsRedirecting(true);
        try {
            const redirectInfoResponse = await retrieveRedirectInfo();
            window.location.assign(redirectInfoResponse.redirectUrl);
        } catch {
            setIsRedirecting(false);
        }
    };

    return {redirectToGoogle, isRedirecting};
};
