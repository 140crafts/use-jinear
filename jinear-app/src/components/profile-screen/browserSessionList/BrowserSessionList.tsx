import Button, {ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import AccountAccessRow from "@/components/profile-screen/accountAccessSection/accountAccessRow/AccountAccessRow";
import AccountAccessSection from "@/components/profile-screen/accountAccessSection/AccountAccessSection";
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
import {isUserAgentOfMobileDevice, retrieveBrowserAndOperatingSystemOfUserAgent} from "@/util/userAgentDevice";
import {format} from "date-fns";
import React from "react";
import {LuMonitor, LuSmartphone} from "react-icons/lu";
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

    const retrieveLastActiveLabel = ({currentSession, lastActiveAt}: AccountSessionDto) => {
        if (currentSession) {
            return undefined;
        }
        return lastActiveAt
            ? t("accountSessionLastActiveAt").replace("${date}", calculateDateDiff(lastActiveAt))
            : t("accountSessionLastActiveUnknown");
    };

    const retrieveLastActivityDetail = (session: AccountSessionDto) =>
        [retrieveLastActiveLabel(session), session.remoteAddr].filter(Boolean).join(" · ");

    const retrieveLoginDetail = (session: AccountSessionDto) => [
        t("accountSessionLoggedInAt").replace("${date}", format(new Date(session.createdDate), t("dateFormat"))),
        retrieveLoginMethodLabel(session)
    ].filter(Boolean).join(" · ");

    const endOtherSessionsButton = anyOtherSessionExists && (
        <Button
            variant={ButtonVariants.filled}
            loading={isEndOtherSessionsLoading}
            disabled={isEnding}
            onClick={popAreYouSureModalForEndOtherSessions}
        >
            {t("accountSessionsEndOthersButton")}
        </Button>
    );

    return (
        <AccountAccessSection title={t("accountSessionsBrowserListTitle")} titleAction={endOtherSessionsButton}>
            {isFetching && sessionsResponse == null && <CircularLoading size={21}/>}
            {sessionsResponse?.data?.map((session) => (
                <AccountAccessRow
                    key={session.sessionInfoId}
                    icon={isUserAgentOfMobileDevice(session.userAgent) ? LuSmartphone : LuMonitor}
                    title={retrieveBrowserAndOperatingSystemOfUserAgent(session.userAgent) || t("accountSessionUnknownDevice")}
                    details={[retrieveLastActivityDetail(session), retrieveLoginDetail(session)]}
                >
                    {session.currentSession ? (
                        <span className={styles.thisDeviceLabel}>{t("accountSessionThisDevice")}</span>
                    ) : (
                        <Button
                            variant={ButtonVariants.hoverFilled2}
                            disabled={isEnding}
                            onClick={() => endSession({sessionInfoId: session.sessionInfoId})}
                        >
                            {t("accountSessionEndButton")}
                        </Button>
                    )}
                </AccountAccessRow>
            ))}
        </AccountAccessSection>
    );
};

export default BrowserSessionList;
