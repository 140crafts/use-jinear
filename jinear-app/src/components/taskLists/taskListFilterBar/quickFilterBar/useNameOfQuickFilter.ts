import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterDto, TaskQuickFilterType} from "@/model/be/jinear-core";

const TRANSLATION_KEYS_OF_DEFAULT_QUICK_FILTERS = {
    THIS_WEEK: "quickFilterBarThisWeek",
    THIS_MONTH: "quickFilterBarThisMonth",
    ACTIVE: "quickFilterBarActive",
    OPEN: "quickFilterBarOpen",
    BACKLOG: "quickFilterBarBacklog",
    CLOSED: "quickFilterBarClosed"
} as const satisfies Record<Exclude<TaskQuickFilterType, "USER_DEFINED">, string>;

export const useNameOfQuickFilter = () => {
    const {t} = useTranslation();

    return ({quickFilterType, name}: Pick<TaskQuickFilterDto, "quickFilterType" | "name">) => quickFilterType == "USER_DEFINED" ?
        name ?? "" :
        t(TRANSLATION_KEYS_OF_DEFAULT_QUICK_FILTERS[quickFilterType]);
};
