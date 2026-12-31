import Button, { ButtonVariants } from "@/components/button";
import Line from "@/components/line/Line";
import type { NotificationEventDto, NotificationType } from "@/model/be/jinear-core";
import Logger from "@/util/logger";
import { format } from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {
  IoAlarmOutline,
  IoArrowForward,
  IoAtOutline,
  IoChatboxOutline, IoDocumentAttachOutline,
  IoNotificationsOutline,
  IoReaderOutline,
  IoTrashBinOutline
} from "react-icons/io5";
import styles from "./NotificationMessageRow.module.scss";
import { LuMessagesSquare } from "react-icons/lu";

interface NotificationMessageRowProps {
  notificationEvent: NotificationEventDto;
  withDateTitle: boolean;
  withSubjectTitle: boolean;
  withBottomLine: boolean;
}

const NOTIFICATION_ICON_MAP = {
  TASK_REMINDER: IoAlarmOutline,
  WORKSPACE_ACTIVITY: IoReaderOutline,
  TASK_INITIALIZED: IoReaderOutline,
  TASK_CLOSED: IoReaderOutline,
  EDIT_TASK_TITLE: IoReaderOutline,
  EDIT_TASK_DESC: IoReaderOutline,
  TASK_UPDATE_TOPIC: IoReaderOutline,
  TASK_UPDATE_WORKFLOW_STATUS: IoReaderOutline,
  TASK_CHANGE_ASSIGNEE: IoReaderOutline,
  TASK_CHANGE_ASSIGNED_DATE: IoReaderOutline,
  TASK_CHANGE_DUE_DATE: IoReaderOutline,
  RELATION_INITIALIZED: IoReaderOutline,
  RELATION_REMOVED: IoReaderOutline,
  CHECKLIST_INITIALIZED: IoReaderOutline,
  CHECKLIST_REMOVED: IoReaderOutline,
  CHECKLIST_TITLE_CHANGED: IoReaderOutline,
  CHECKLIST_ITEM_CHECKED_STATUS_CHANGED: IoReaderOutline,
  CHECKLIST_ITEM_LABEL_CHANGED: IoReaderOutline,
  CHECKLIST_ITEM_REMOVED: IoReaderOutline,
  CHECKLIST_ITEM_INITIALIZED: IoReaderOutline,
  TASK_NEW_COMMENT: IoChatboxOutline,
  MESSAGING_NEW_MESSAGE_THREAD:LuMessagesSquare,
  MESSAGING_NEW_MESSAGE_CONVERSATION:LuMessagesSquare,
  TASK_ATTACHMENT_ADDED: IoDocumentAttachOutline,
  TASK_ATTACHMENT_DELETED: IoTrashBinOutline,
  TASK_UPDATE_CUSTOM_FIELD: IoReaderOutline,
  TASK_DESCRIPTION_MENTION: IoAtOutline,
  TASK_COMMENT_MENTION: IoAtOutline,
  NOTE_MENTION: IoAtOutline,
  default: IoNotificationsOutline,
};

const NOTIFICATION_TYPES_WITH_SUBJECT_IN_TITLE: NotificationType[] = [
  "TASK_REMINDER",
  "MESSAGING_NEW_MESSAGE_THREAD",
  "MESSAGING_NEW_MESSAGE_CONVERSATION"
];

const logger = Logger("NotificationMessageRow");

export const getNotificationIcon = (templateType?: NotificationType) => {
  logger.log(templateType);
  return templateType ? NOTIFICATION_ICON_MAP?.[templateType] || NOTIFICATION_ICON_MAP.default : NOTIFICATION_ICON_MAP.default;
};

const NotificationMessageRow: React.FC<NotificationMessageRowProps> = ({
  notificationEvent,
  withDateTitle = false,
  withSubjectTitle,
  withBottomLine
}) => {
  const { t } = useTranslation();
  const Icon = getNotificationIcon(notificationEvent?.notificationType);
  const isSubjectInTitle = NOTIFICATION_TYPES_WITH_SUBJECT_IN_TITLE.includes(notificationEvent.notificationType);
  const subject = isSubjectInTitle ? notificationEvent.title : notificationEvent.text;
  const whatHappened = isSubjectInTitle ? notificationEvent.text : notificationEvent.title;
  const time = format(new Date(notificationEvent.createdDate), t("timeFormat"));
  return (
    <>
      {withDateTitle && (
        <div className={styles.dateTitle}>{format(new Date(notificationEvent.createdDate), t("dateFormat"))}</div>
      )}
      {withSubjectTitle && (
        <Button className={styles.subjectTitle} variant={ButtonVariants.filled} href={notificationEvent.launchUrl}>
          <b className={styles.subject}>{subject}</b>
          <IoArrowForward className={styles.subjectTitleIcon} />
        </Button>
      )}
      <Button className={styles.container} href={notificationEvent.launchUrl}>
        <div className={styles.iconContainer}>
          <Icon size={17} />
        </div>
        <div className={styles.whatHappenedAndTime}>
          <div className={styles.whatHappened}>{whatHappened}</div>
          <div>{time}</div>
        </div>
      </Button>
      {withBottomLine && <Line className={styles.line} />}
    </>
  );
};

export default NotificationMessageRow;
