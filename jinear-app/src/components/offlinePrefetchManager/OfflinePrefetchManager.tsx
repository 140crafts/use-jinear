import {useOnlineStatus} from "@/hooks/useOnlineStatus";
import {useWorkspaceIdOfUrlOrOfPreferredWorkspace} from "@/hooks/useWorkspaceIdOfUrlOrOfPreferredWorkspace";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {getDeviceProfile, type DeviceTier} from "@/util/deviceProfile";
import Logger from "@/util/logger";
import React, {useEffect} from "react";
import {
    buildPrefetchRequest,
    buildPrefetchSeeds,
    seedPrefetchCache,
    type PrefetchSubscription
} from "./offlinePrefetchDescriptors";
import {workspacePrefetchApi} from "@/store/api/workspacePrefetchApi";
import {onWindowReactivatedAfterBeingAway} from "@/util/windowReactivation";

const logger = Logger("OfflinePrefetchManager");

// Keeps the prefetch burst clear of first paint and the initial route's own queries.
const START_DELAY_MS: Record<DeviceTier, number> = {high: 500, low: 4_000};

// Safari has no requestIdleCallback; fall back to a short timeout there.
const scheduleIdle = (fn: () => void): (() => void) => {
    if (typeof requestIdleCallback === "function") {
        const id = requestIdleCallback(fn, {timeout: 10_000});
        return () => cancelIdleCallback(id);
    }
    const id = setTimeout(fn, 200);
    return () => clearTimeout(id);
};

const OfflinePrefetchManager: React.FC = () => {
    const dispatch = useAppDispatch();
    const online = useOnlineStatus();
    const accountId = useTypedSelector(selectCurrentAccountId);
    const workspaceId = useWorkspaceIdOfUrlOrOfPreferredWorkspace();

    useEffect(() => {
        if (!accountId || !workspaceId || !online) {
            return;
        }
        const {tier, saveData, slowNetwork} = getDeviceProfile();
        if (saveData || slowNetwork) {
            logger.log({message: "Skipping offline prefetch", saveData, slowNetwork});
            return;
        }
        let cancelled = false;
        let subscriptions: PrefetchSubscription[] = [];
        let cancelIdle: (() => void) | undefined;

        const seedCache = async () => {
            const request = buildPrefetchRequest({workspaceId, tier});
            const response = await dispatch(
                workspacePrefetchApi.endpoints.prefetchWorkspace.initiate(request, {track: false})
            ).unwrap();
            if (cancelled) {
                return;
            }
            const seeds = buildPrefetchSeeds({request, prefetch: response.data, accountId});
            const previousSubscriptions = subscriptions;
            subscriptions = seedPrefetchCache(dispatch, seeds);
            previousSubscriptions.forEach((subscription) => subscription.unsubscribe());
        };

        const start = () => {
            if (cancelled) {
                return;
            }
            cancelIdle = scheduleIdle(() => {
                if (cancelled) {
                    return;
                }
                logger.log({message: "Prefetching offline query set", workspaceId, tier});
                seedCache().catch(() => {
                    // Failed or went offline mid-flight; page hooks and refetchOnReconnect recover.
                });
            });
        };

        const startTimeoutId = setTimeout(start, START_DELAY_MS[tier]);
        const stopReseedingOnReactivation = onWindowReactivatedAfterBeingAway(() => {
            clearTimeout(startTimeoutId);
            cancelIdle?.();
            start();
        });

        return () => {
            cancelled = true;
            clearTimeout(startTimeoutId);
            stopReseedingOnReactivation();
            cancelIdle?.();
            subscriptions.forEach((subscription) => subscription.unsubscribe());
        };
    }, [accountId, workspaceId, online, dispatch]);

    return null;
};

export default OfflinePrefetchManager;
