import type {ProjectWorkflowStateGroup} from "@/model/be/jinear-core";
import {IoCheckmarkCircle, IoCloseCircle, IoContrast, IoEllipseOutline, IoPauseCircleOutline} from "react-icons/io5";

const WORKFLOW_STATE_GROUP_ICON_MAP = {
    BACKLOG: IoPauseCircleOutline,
    NOT_STARTED: IoEllipseOutline,
    STARTED: IoContrast,
    COMPLETED: IoCheckmarkCircle,
    CANCELLED: IoCloseCircle,
};

export const retrieveWorkflowStateGroupIcon = (workflowStateGroup?: ProjectWorkflowStateGroup) => {
    return workflowStateGroup ? WORKFLOW_STATE_GROUP_ICON_MAP?.[workflowStateGroup] || IoEllipseOutline : IoEllipseOutline;
};
