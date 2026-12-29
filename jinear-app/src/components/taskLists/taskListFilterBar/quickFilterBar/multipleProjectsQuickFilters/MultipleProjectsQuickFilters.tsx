import useTranslation from "@/locales/useTranslation";
import React from "react";
import QuickFilterButtons, {type QuickFilterButtonItem} from "../quickFilterButtons/QuickFilterButtons";

const MultipleProjectsQuickFilters: React.FC = () => {
    const {t} = useTranslation();
    const items: QuickFilterButtonItem[] = [
        {id: "thisWeek", name: t("quickFilterBarThisWeek"), criteria: {relativeTimespan: "THIS_WEEK"}},
        {id: "thisMonth", name: t("quickFilterBarThisMonth"), criteria: {relativeTimespan: "THIS_MONTH"}},
        {id: "active", name: t("quickFilterBarActive"), criteria: {workflowStateGroups: ["NOT_STARTED", "STARTED"]}},
        {id: "undone", name: t("quickFilterBarUndone"), criteria: {workflowStateGroups: ["BACKLOG", "NOT_STARTED", "STARTED"]}},
        {id: "backlog", name: t("quickFilterBarBacklog"), criteria: {workflowStateGroups: ["BACKLOG"]}},
        {id: "archived", name: t("quickFilterBarArchived"), criteria: {workflowStateGroups: ["COMPLETED", "CANCELLED"]}},
        {id: "assignedToMe", name: t("quickFilterBarAssignedToMe"), criteria: {assigneesIncludeCurrentAccount: true}}
    ];

    return <QuickFilterButtons items={items}/>;
};

export default MultipleProjectsQuickFilters;
