import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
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

    const retrieveLoginCell = (session: AccountSessionDto) => ({
        label: format(new Date(session.createdDate), t("dateFormat")),
        tooltip: [format(new Date(session.createdDate), t("dateTimeFormat")), retrieveLoginMethodLabel(session)]
            .filter(Boolean).join(" · ")
    });

    const retrieveLastActiveCell = ({lastActiveAt}: AccountSessionDto) => lastActiveAt
        ? {label: calculateDateDiff(lastActiveAt), tooltip: format(new Date(lastActiveAt), t("dateTimeFormat"))}
        : {label: t("accountSessionLastActiveUnknown")};

    const endOtherSessionsButton = anyOtherSessionExists && (
        <Button
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            loading={isEndOtherSessionsLoading}
            disabled={isEnding}
            onClick={popAreYouSureModalForEndOtherSessions}
        >
            {t("accountSessionsEndOthersButton")}
        </Button>
    );

    return (
        <AccountAccessSection
            title={t("accountSessionsBrowserListTitle")}
            titleAction={endOtherSessionsButton}
            columnLabels={[
                t("accountSessionsDeviceColumn"),
                t("accountSessionsIpAddressColumn"),
                t("accountSessionsLoggedInColumn"),
                t("accountSessionsLastActiveColumn")
            ]}
            hasRows={!!sessionsResponse?.data?.length}
            placeholder={isFetching && sessionsResponse == null && <CircularLoading size={21}/>}
        >
            {sessionsResponse?.data?.map((session) => (
                <AccountAccessRow
                    key={session.sessionInfoId}
                    icon={isUserAgentOfMobileDevice(session.userAgent) ? LuSmartphone : LuMonitor}
                    title={retrieveBrowserAndOperatingSystemOfUserAgent(session.userAgent) || t("accountSessionUnknownDevice")}
                    detailCells={[{label: session.remoteAddr, wrap: "anywhere"}, retrieveLoginCell(session)]}
                    lastActivityCell={retrieveLastActiveCell(session)}
                    actionIsAlwaysVisible={session.currentSession}
                >
                    {session.currentSession ? t("accountSessionThisDevice") : (
                        <Button
                            variant={ButtonVariants.default}
                            heightVariant={ButtonHeight.short}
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
