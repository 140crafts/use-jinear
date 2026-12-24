import {accountApi} from "@/store/api/accountApi";
import {selectCurrentAccount} from "@/store/slice/accountSlice";
import {selectNotificationPromptDecisionPending} from "@/store/slice/firebaseSlice";
import {
    popTourModal,
    selectNotificationPermissionModalVisible,
    selectPasswordChangeModalVisible
} from "@/store/slice/modalSlice";
import {type AppDispatch, useAppDispatch, useTypedSelector} from "@/store";
import {tourStateOf} from "@/util/accountTourState";
import Logger from "@/util/logger";
import {fetchTourManifest} from "@/util/tourManifest";
import React, {useEffect, useRef} from "react";

interface TourOfferCheckerProps {
}

const logger = Logger("TourOfferChecker");

const offerTourIfStillWaiting = async (dispatch: AppDispatch) => {
    try {
        // The persisted account can be older than a tour that was finished on another device.
        const {data: account} = await dispatch(accountApi.endpoints.me.initiate(undefined, {forceRefetch: true, subscribe: false})).unwrap();
        if (tourStateOf(account) == "WAITING") {
            dispatch(popTourModal({manifest: await fetchTourManifest()}));
        }
    } catch (error) {
        logger.warn({message: "The tour could not be loaded. It is offered again on the next page load.", error});
    }
};

const TourOfferChecker: React.FC<TourOfferCheckerProps> = ({}) => {
    const dispatch = useAppDispatch();
    const currentAccount = useTypedSelector(selectCurrentAccount);
    const notificationPromptDecisionPending = useTypedSelector(selectNotificationPromptDecisionPending);
    const notificationPermissionModalVisible = useTypedSelector(selectNotificationPermissionModalVisible);
    const passwordChangeModalVisible = useTypedSelector(selectPasswordChangeModalVisible);
    const checkedAccountId = useRef<string | undefined>(undefined);

    const accountId = currentAccount?.accountId;
    const firstLoginWindowsAreDone = !currentAccount?.passwordChangeRequired
        && !passwordChangeModalVisible
        && !notificationPromptDecisionPending
        && !notificationPermissionModalVisible;
    const canOfferTour = tourStateOf(currentAccount) == "WAITING" && firstLoginWindowsAreDone;

    useEffect(() => {
        if (canOfferTour && accountId && checkedAccountId.current != accountId) {
            checkedAccountId.current = accountId;
            void offerTourIfStillWaiting(dispatch);
        }
    }, [canOfferTour, accountId, dispatch]);

    return null;
};

export default TourOfferChecker;
