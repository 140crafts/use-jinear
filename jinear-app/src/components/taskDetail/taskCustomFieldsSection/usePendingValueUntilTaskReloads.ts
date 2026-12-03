import {useEffect, useState} from "react";

interface PendingSave<VALUE> {
    savedValueKeyBeforeSave: string;
    pendingValue: VALUE;
}

export const usePendingValueUntilTaskReloads = <VALUE>({savedValue, savedValueKey}: {
    savedValue: VALUE;
    savedValueKey: string;
}) => {
    const [pendingSaveOrNull, setPendingSaveOrNull] = useState<PendingSave<VALUE> | null>(null);
    const shownValueIsPending = pendingSaveOrNull != null && pendingSaveOrNull.savedValueKeyBeforeSave == savedValueKey;
    const shownValue = shownValueIsPending ? pendingSaveOrNull.pendingValue : savedValue;

    useEffect(() => {
        setPendingSaveOrNull(null);
    }, [savedValueKey]);

    const showPendingValueAndSave = (pendingValue: VALUE, saveAndReturnSuccess: () => Promise<boolean>) => {
        setPendingSaveOrNull({savedValueKeyBeforeSave: savedValueKey, pendingValue});
        saveAndReturnSuccess().then((success) => {
            if (!success) {
                setPendingSaveOrNull(null);
            }
        });
    };

    return {shownValue, shownValueIsPending, showPendingValueAndSave};
};
