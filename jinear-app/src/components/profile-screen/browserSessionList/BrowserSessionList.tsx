import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import type {AccountSessionDto, ProviderType} from "@/model/be/jinear-core";
import {
    useEndAccountSessionMutation,
    useEndOtherAccountSessionsMutation,
    useRetrieveAccountSessionsQuery
} from "@/store/api/accountSessionApi";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {calculateDateDiff} from "@/util/DateHelper";
import {retrieveBrowserAndOperatingSystemOfUserAgent} from "@/util/userAgentDevice";
import {format} from "date-fns";
import React from "react";
import styles from "./BrowserSessionList.module.css";

const LOGIN_METHOD_BRAND_NAMES: Partial<Record<ProviderType, string>> = {
    OAUTH_MAIL: "Google",
    SIGN_IN_WITH_APPLE: "Apple"
};

const LOGIN_METHOD_STRING_KEYS: Partial<Record<ProviderType, StringKeys>> = {
    PASSWORD_MAIL: "accountSessionLoginMethodPassword",
    OTP_MAIL: "accountSessionLoginMethodEmailCode"
};

const BrowserSessionList: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {currentData: sessionsResponse, isFetching} = useRetrieveAccountSessionsQuery(undefined, {
        refetchOnMountOrArgChange: true
    });
    const [endSession, {isLoading: isEndSessionLoading}] = useEndAccountSessionMutation();
    const [endOtherSessions, {isLoading: isEndOtherSessionsLoading}] = useEndOtherAccountSessionsMutation();

    const isEnding = isEndSessionLoading || isEndOtherSessionsLoading;
    const anyOtherSessionExists = sessionsResponse?.data?.some((session) => !session.currentSession);

    const endOtherSessionsAndCloseDialog = () => {
        endOtherSessions();
        dispatch(closeDialogModal());
    };

    const popAreYouSureModalForEndOtherSessions = () => {
        dispatch(popDialogModal({
            visible: true,
            title: t("accountSessionsEndOthersAreYouSureTitle"),
            content: t("accountSessionsEndOthersAreYouSureText"),
            confirmButtonLabel: t("accountSessionsEndOthersButton"),
            onConfirm: endOtherSessionsAndCloseDialog
        }));
    };

    const retrieveLoginMethodLabel = ({provider}: AccountSessionDto) => {
        if (!provider) {
            return undefined;
        }
        const stringKey = LOGIN_METHOD_STRING_KEYS[provider];
        return stringKey ? t(stringKey) : LOGIN_METHOD_BRAND_NAMES[provider];
    };

    const retrieveLoginDetailsLabel = (session: AccountSessionDto) => [
        t("accountSessionLoggedInAt").replace("${date}", format(new Date(session.createdDate), t("dateTimeFormat"))),
        retrieveLoginMethodLabel(session)
    ].filter(Boolean).join(", ");

    const retrieveLastActiveLabel = ({lastActiveAt}: AccountSessionDto) => lastActiveAt
        ? t("accountSessionLastActiveAt").replace("${date}", calculateDateDiff(lastActiveAt))
        : t("accountSessionLastActiveUnknown");

    return (
        <div className={styles.container}>
            <h3>{t("accountSessionsBrowserListTitle")}</h3>
            {isFetching && sessionsResponse == null && <CircularLoading size={21}/>}
            {sessionsResponse?.data?.map((session) => (
                <div key={session.sessionInfoId} className={styles.sessionRow}>
                    <div className={styles.sessionText}>
                        <b>{retrieveBrowserAndOperatingSystemOfUserAgent(session.userAgent) || t("accountSessionUnknownDevice")}</b>
                        <span className={styles.sessionMeta}>{retrieveLoginDetailsLabel(session)}</span>
                        <span className={styles.sessionMeta}>
                            {session.currentSession ? t("accountSessionThisDevice") : retrieveLastActiveLabel(session)}
                        </span>
                        {session.remoteAddr && (
                            <span className={styles.sessionMeta}>
                                {t("accountSessionLastIpAddress").replace("${ipAddress}", session.remoteAddr)}
                            </span>
                        )}
                    </div>
                    {!session.currentSession && (
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.outline}
                            disabled={isEnding}
                            onClick={() => endSession({sessionInfoId: session.sessionInfoId})}
                        >
                            {t("accountSessionEndButton")}
                        </Button>
                    )}
                </div>
            ))}
            {anyOtherSessionExists && (
                <div className={styles.endOthersContainer}>
                    <Button
                        variant={ButtonVariants.filled}
                        loading={isEndOtherSessionsLoading}
                        disabled={isEnding}
                        onClick={popAreYouSureModalForEndOtherSessions}
                    >
                        {t("accountSessionsEndOthersButton")}
                    </Button>
                </div>
            )}
        </div>
    );
};

export default BrowserSessionList;
