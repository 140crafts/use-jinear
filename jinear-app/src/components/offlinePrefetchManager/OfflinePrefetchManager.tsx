import {useOnlineStatus} from "@/hooks/useOnlineStatus";
import {useWorkspaceIdOfUrlOrOfPreferredWorkspace} from "@/hooks/useWorkspaceIdOfUrlOrOfPreferredWorkspace";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {type AppDispatch, useAppDispatch, useTypedSelector} from "@/store";
import {getDeviceProfile, type DeviceTier} from "@/util/deviceProfile";
import Logger from "@/util/logger";
import React, {useEffect, useState} from "react";
import {
    anyQueryStartedAfter,
    buildPrefetchRequest,
    buildPrefetchSeeds,
    seedMissingEntriesOfPrefetchCache,
    seedPrefetchCache,
    type PrefetchSeed
} from "./offlinePrefetchDescriptors";
import {workspacePrefetchApi} from "@/store/api/workspacePrefetchApi";
import {onWindowReactivatedAfterBeingAway} from "@/util/windowReactivation";

const logger = Logger("OfflinePrefetchManager");

// Keeps the prefetch burst clear of first paint and the initial route's own queries.
const START_DELAY_MS: Record<DeviceTier, number> = {high: 500, low: 4_000};

const DELAY_BEFORE_MISSING_ENTRIES_ARE_PREFETCHED_AGAIN_MS = 5_000;

// Safari has no requestIdleCallback; fall back to a short timeout there.
const scheduleIdle = (fn: () => void): (() => void) => {
    if (typeof requestIdleCallback === "function") {
        const id = requestIdleCallback(fn, {timeout: 10_000});
        return () => cancelIdleCallback(id);
    }
    const id = setTimeout(fn, 200);
    return () => clearTimeout(id);
};

const retrievePrefetchSeeds = async (dispatch: AppDispatch, workspaceId: string, accountId: string): Promise<PrefetchSeed[]> => {
    const request = buildPrefetchRequest({workspaceId, tier: getDeviceProfile().tier});
    const response = await dispatch(
        workspacePrefetchApi.endpoints.prefetchWorkspace.initiate(request, {track: false})
    ).unwrap();
    return buildPrefetchSeeds({request, prefetch: response.data, accountId});
};

const OfflinePrefetchManager: React.FC = () => {
    const dispatch = useAppDispatch();
    const online = useOnlineStatus();
    const accountId = useTypedSelector(selectCurrentAccountId);
    const workspaceId = useWorkspaceIdOfUrlOrOfPreferredWorkspace();
    const [prefetchedSeeds, setPrefetchedSeeds] = useState<PrefetchSeed[]>([]);
    const somePrefetchedEntryIsMissing = useTypedSelector((state) => prefetchedSeeds.some(({isMissingInCache}) => isMissingInCache(state)));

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
        let cancelIdle: (() => void) | undefined;

        const seedCache = async () => {
            const seeds = await retrievePrefetchSeeds(dispatch, workspaceId, accountId);
            if (cancelled) {
                return;
            }
            dispatch(seedPrefetchCache(seeds));
            setPrefetchedSeeds(seeds);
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
            setPrefetchedSeeds([]);
        };
    }, [accountId, workspaceId, online, dispatch]);

    useEffect(() => {
        if (!somePrefetchedEntryIsMissing || !accountId || !workspaceId) {
            return;
        }
        let cancelled = false;
        let timeoutId: ReturnType<typeof setTimeout> | undefined;

        const prefetchMissingEntries = async () => {
            const requestStartedAt = Date.now();
            const seeds = await retrievePrefetchSeeds(dispatch, workspaceId, accountId);
            if (cancelled) {
                return;
            }
            // A query that started in the meantime can be the result of a change that this response does not have.
            if (dispatch(anyQueryStartedAfter(requestStartedAt))) {
                schedulePrefetchOfMissingEntries();
                return;
            }
            dispatch(seedMissingEntriesOfPrefetchCache(seeds));
            setPrefetchedSeeds(seeds);
        };

        const stopPrefetchingMissingEntries = () => {
            if (!cancelled) {
                setPrefetchedSeeds([]);
            }
        };

        const schedulePrefetchOfMissingEntries = () => {
            timeoutId = setTimeout(
                () => prefetchMissingEntries().catch(stopPrefetchingMissingEntries),
                DELAY_BEFORE_MISSING_ENTRIES_ARE_PREFETCHED_AGAIN_MS
            );
        };

        schedulePrefetchOfMissingEntries();
        return () => {
            cancelled = true;
            clearTimeout(timeoutId);
        };
    }, [somePrefetchedEntryIsMissing, accountId, workspaceId, dispatch]);

    return null;
};

export default OfflinePrefetchManager;
