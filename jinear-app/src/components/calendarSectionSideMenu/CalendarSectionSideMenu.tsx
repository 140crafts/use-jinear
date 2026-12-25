import {
    queryStateDateToShortDateConverter,
    queryStateShortDateParser,
    useQueryState,
    useSetQueryState,
} from "@/hooks/useQueryState";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import {isWebView} from "@/util/webviewUtils";
import React from "react";
import MiniMonthCalendar from "../miniMonthCalendar/MiniMonthCalendar";
import OrLine from "../or-line/or-line";
import styles from "./CalendarSectionSideMenu.module.css";
import CalendarProjectsList from "./calendarProjectsList/CalendarProjectsList";
import ExternalCalendarsList from "./externalCalendarsList/ExternalCalendarsList";
import CalendarGenericTaskFilters
    from "@/components/calendarSectionSideMenu/calendarGenericTaskFilters/CalendarGenericTaskFilters";
import {useParams} from "react-router-dom";
import {useInstanceFlag} from "@/hooks/useInstanceFlag";
import {useHasExternalCalendars} from "@/hooks/calendar/useHasExternalCalendars";

interface CalendarSectionSideMenuProps {
}

const CalendarSectionSideMenu: React.FC<CalendarSectionSideMenuProps> = ({}) => {
    const setQueryState = useSetQueryState();
    const {workspaceName} = useParams();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const viewingDate = useQueryState<Date>("viewingDate", queryStateShortDateParser);
    const _isWebView = isWebView();
    const attachCalendarEnabled = useInstanceFlag("ATTACH_GOOGLE_CALENDAR");
    const hasExternalCalendars = useHasExternalCalendars(workspace?.workspaceId);
    const showExternalCalendars = attachCalendarEnabled || hasExternalCalendars;

    const changeViewingDate = (day?: Date) => {
        if (day) {
            setQueryState("viewingDate", queryStateDateToShortDateConverter(day));
        }
    };

    return (
        <div className={styles.container}>
            {workspace && (
                <>
                    <MiniMonthCalendar
                        value={viewingDate || undefined}
                        setValue={changeViewingDate}
                        dayButtonClassName={styles.dayButtonClassName}
                        showYearPicker={true}
                        showLabel={true}
                        headerContainerClassName={styles.miniMonthCalendarHeader}
                    />
                    <CalendarProjectsList workspace={workspace}/>
                    <CalendarGenericTaskFilters workspace={workspace}/>
                    {!_isWebView && showExternalCalendars && (
                        <>
                            <OrLine omitText={true}/>
                            <ExternalCalendarsList workspace={workspace}/>
                        </>
                    )}
                </>
            )}
        </div>
    );
};

export default CalendarSectionSideMenu;
