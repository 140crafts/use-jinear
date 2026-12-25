import NewTaskForm from "@/components/form/newTaskForm/NewTaskForm";
import useWindowSize from "@/hooks/useWindowSize";
import {
  closeNewTaskModal,
  popNewCalendarIntegrationModal,
  selectNewTaskModalInitialAssignedDate,
  selectNewTaskModalInitialAssignedDateIsPrecise,
  selectNewTaskModalInitialBoard,
  selectNewTaskModalInitialDueDate,
  selectNewTaskModalInitialDueDateIsPrecise,
  selectNewTaskModalInitialRelatedFeedItemData,
  selectNewTaskModalSubTaskOf,
  selectNewTaskModalSubTaskOfLabel,
  selectNewTaskModalProject,
  selectNewTaskModalVisible,
  selectNewTaskModalWorkspace
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import Modal from "../modal/Modal";
import styles from "./NewTaskModal.module.scss";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import {useHasExternalCalendars} from "@/hooks/calendar/useHasExternalCalendars";
import NewCalendarEventForm from "@/components/form/newCalendarEventForm/NewCalendarEventForm";
import Logger from "@/util/logger";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {LuCalendarPlus, LuCheck} from "react-icons/lu";
import {useInstanceFlag} from "@/hooks/useInstanceFlag";

interface NewTaskModalProps {
}

type IInputType = "TASK" | "EVENT";
const INPUT_TYPES: IInputType[] = ["TASK", "EVENT"];

const logger = Logger("NewTaskModal");

const NewTaskModal: React.FC<NewTaskModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectNewTaskModalVisible);
  const subTaskOf = useTypedSelector(selectNewTaskModalSubTaskOf);
  const subTaskOfLabel = useTypedSelector(selectNewTaskModalSubTaskOfLabel);
  const workspace = useTypedSelector(selectNewTaskModalWorkspace);
  const project = useTypedSelector(selectNewTaskModalProject);
  const initialAssignedDate = useTypedSelector(selectNewTaskModalInitialAssignedDate);
  const initialAssignedDateIsPrecise = useTypedSelector(selectNewTaskModalInitialAssignedDateIsPrecise);
  const initialDueDate = useTypedSelector(selectNewTaskModalInitialDueDate);
  const initialDueDateIsPrecise = useTypedSelector(selectNewTaskModalInitialDueDateIsPrecise);
  const initialRelatedFeedItemData = useTypedSelector(selectNewTaskModalInitialRelatedFeedItemData);
  const initialBoard = useTypedSelector(selectNewTaskModalInitialBoard);
  const workspaceId = workspace?.workspaceId;

  const [newInputType, setNewInputType] = useState<IInputType>("TASK");
  const attachCalendarEnabled = useInstanceFlag("ATTACH_GOOGLE_CALENDAR");
  const inputType: IInputType = attachCalendarEnabled ? newInputType : "TASK";
  const hasExternalCalendarMembership = useHasExternalCalendars(workspaceId);
  logger.log({ hasExternalCalendarMembership });
  const { isMobile } = useWindowSize();

  const close = () => {
    dispatch(closeNewTaskModal());
  };

  const changeViewType = (value: string, index: number) => {
    if (value && (value == "TASK" || value == "EVENT")) {
      setNewInputType(value);
    }
  };

  const popCalendarIntegrationModal = () => {
    dispatch(popNewCalendarIntegrationModal({ workspaceId, visible: true }));
  };

  return (
    <Modal
      visible={visible}
      bodyClass={styles.container}
      width={"large"}
      containerClassName={styles.modalContainer}
    >

      {attachCalendarEnabled && !(subTaskOf != null || initialRelatedFeedItemData != null) &&
        <div className={styles.segmentedControlContainer}>
          <SegmentedControl
            id="new-task-modal-new-type-segment-control"
            name="new-task-modal-new-type-segment-control"
            defaultIndex={INPUT_TYPES.indexOf(inputType)}
            segments={[
              {
                segmentId: "newTaskEventType_TASK",
                label: "",
                value: "TASK",
                icon: <LuCheck className={"icon"} />,
                tooltip: t("newTaskEventType_TASK")
              },
              {
                segmentId: "newTaskEventType_EVENT",
                label: "",
                value: "EVENT",
                icon: <LuCalendarPlus className={"icon"} />,
                tooltip: t("newTaskEventType_EVENT")
              }
            ]}
            segmentLabelClassName={styles.viewTypeSegmentLabel}
            callback={changeViewType}
          />
        </div>}

      {workspaceId && project?.projectId && inputType == "TASK" && (
        <NewTaskForm
          workspace={workspace}
          initialProject={project}
          subTaskOf={subTaskOf}
          subTaskOfLabel={subTaskOfLabel}
          initialAssignedDate={initialAssignedDate}
          initialAssignedDateIsPrecise={initialAssignedDateIsPrecise}
          initialDueDate={initialDueDate}
          initialDueDateIsPrecise={initialDueDateIsPrecise}
          initialRelatedFeedItemData={initialRelatedFeedItemData}
          initialBoard={initialBoard}
          onClose={close}
        />
      )}
      {workspaceId && inputType == "EVENT" && (
        hasExternalCalendarMembership ?
          <NewCalendarEventForm
            workspaceId={workspaceId}
            onClose={close}
          /> :
          <div className={styles.addNewCalendarContainer}>
          <span className={styles.addNewCalendarText}>
            {t("newTaskModalAddCalendar")}
          </span>
            <div className={styles.addNewCalendarActionBar}>
              <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.default}
                onClick={close}
                dismiss
              >
                {t("newTaskModalCalendarEventCancel")}
              </Button>

              <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.contrast}
                onClick={popCalendarIntegrationModal}
                className={styles.addCalendarIntegrationButton}
              >
                <LuCalendarPlus />
                {t("sideMenuAddCalendarIntegrationLabel")}
              </Button>
            </div>
          </div>
      )}

    </Modal>
  );
};

export default NewTaskModal;
