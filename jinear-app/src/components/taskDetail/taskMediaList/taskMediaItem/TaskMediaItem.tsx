import CircularLoading from "@/components/circularLoading/CircularLoading";
import type { MediaDto } from "@/model/be/jinear-core";
import Button, { ButtonHeight } from "@/components/button";
import MediaFileIcon from "@/components/mediaFileIcon/MediaFileIcon";
import { taskMediaDownloadUrlOf } from "@/util/mediaPreview";
import { humanReadibleFileSize } from "@/util/FileSizeFormatter";
import cn from "classnames";
import { format } from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { IoClose } from "react-icons/io5";
import styles from "./TaskMediaItem.module.scss";
import { FaLock, FaLockOpen } from "react-icons/fa6";
import { LuShare } from "react-icons/lu";
import { useTaskMediaActions } from "../useTaskMediaActions";

interface TaskMediaItemProps {
  media?: MediaDto;
  mock?: boolean;
}

const ICON_SIZE = 16;

const TaskMediaItem: React.FC<TaskMediaItemProps> = ({ media, mock = false }) => {
  const { t } = useTranslation();
  const {
    isDeleteLoading,
    isUpdateVisibilityLoading,
    openInViewer,
    popAreYouSureModalForDelete,
    toggleVisibility,
    shareFileUrl
  } = useTaskMediaActions(media);

  const VisibilityIcon = media?.visibility == "PRIVATE" ? FaLock : FaLockOpen;

  return (
    <div className={styles.container}>
      <Button
        disabled={isDeleteLoading}
        className={styles.mainButton}
        heightVariant={ButtonHeight.short}
        href={media && !isDeleteLoading ? taskMediaDownloadUrlOf(media) : undefined}
        target={media && !isDeleteLoading ? "_blank" : undefined}
        title={media?.originalName}
        onClick={openInViewer}
      >
        <div className={styles.iconAndNameContainer}>
          <div className={styles.iconContainer}>
            {mock ? <CircularLoading /> : media && <MediaFileIcon media={media} size={ICON_SIZE} className={styles.icon} />}
          </div>
          <div className={cn(styles.mediaNameLabel, "single-line")}>
            {mock ? t("taskDetailMediaUploading") : media?.originalName}
          </div>
        </div>

        <div className={styles.mediaInfoContainer}>
          <div className={styles.mediaSizeLabel}>{humanReadibleFileSize(media?.size)}</div>
          <div className={styles.dateLabel}>
            {media?.createdDate && format(new Date(media?.createdDate), t("dateTimeFormat"))}
          </div>
        </div>
      </Button>
      {!mock && media &&
        <Button
          disabled={media.visibility != "PUBLIC" || (isDeleteLoading || isUpdateVisibilityLoading)}
          heightVariant={ButtonHeight.short}
          onClick={shareFileUrl}
          data-tooltip-right={media.visibility != "PUBLIC" ? t("taskDetailMediaCannotSharePublicly") : undefined}
          className={styles.actionButton}
        >
          <LuShare className={"icon"} />
        </Button>
      }
      {!mock && media &&
        <Button
          disabled={isDeleteLoading || isUpdateVisibilityLoading}
          heightVariant={ButtonHeight.short}
          data-tooltip-right={t(`taskDetailMediaToggleVisibility_${media.visibility}`)}
          onClick={toggleVisibility}
          className={styles.actionButton}
        >
          <VisibilityIcon className={"icon"} />
        </Button>
      }
      {!mock && (
        <Button
          disabled={isDeleteLoading || isUpdateVisibilityLoading}
          loading={isDeleteLoading}
          heightVariant={ButtonHeight.short}
          data-tooltip-right={t("taskDetailMediaDeleteMedia")}
          onClick={popAreYouSureModalForDelete}
          className={styles.actionButton}
        >
          <IoClose />
        </Button>
      )}
    </div>
  );
};

export default TaskMediaItem;
