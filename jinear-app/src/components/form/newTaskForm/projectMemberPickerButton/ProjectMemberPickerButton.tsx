import ProfilePhoto from "@/components/profilePhoto";
import SelectDeselectButton from "@/components/selectDeselectButton/SelectDeselectButton";
import type { TaskInitializeRequest, ProjectMemberDto } from "@/model/be/jinear-core";
import { popProjectMemberPickerModal } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import React, { forwardRef, useEffect, useImperativeHandle, useState } from "react";
import type { UseFormRegister, UseFormSetValue } from "react-hook-form";
import styles from "./ProjectMemberPickerButton.module.css";

interface ProjectMemberPickerButtonProps {
  projectId: string;
  register: UseFormRegister<TaskInitializeRequest>;
  setValue: UseFormSetValue<TaskInitializeRequest>;
}

const logger = Logger("ProjectMemberPickerButton");

export interface IProjectMemberPickerButtonRef {
  reset: () => void;
}

const ProjectMemberPickerButton = ({ projectId, register, setValue }: ProjectMemberPickerButtonProps, ref: any) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const [selectedProjectMember, setSelectedProjectMember] = useState<ProjectMemberDto>();

  useEffect(() => {
    logger.log({ selectedProjectMember });
    setValue("assignedTo", selectedProjectMember ? selectedProjectMember.accountId : "no-assignee");
  }, [selectedProjectMember]);

  useImperativeHandle(ref, () => ({
    reset: () => setSelectedProjectMember(undefined)
  }));

  const onModalPick = (selection: ProjectMemberDto[]) => {
    if (selection.length != 0) {
      setSelectedProjectMember(selection[0]);
    }
  };

  const popProjectMemberPicker = () => {
    dispatch(popProjectMemberPickerModal({
      visible: true,
      multiple: false,
      projectId,
      currentAccountId: selectedProjectMember?.accountId,
      onPick: onModalPick
    }));
  };

  const deselect = () => {
    setSelectedProjectMember(undefined);
  };

  return (
    <div className={styles.container}>
      <SelectDeselectButton
        hasSelection={selectedProjectMember != null}
        onPickClick={popProjectMemberPicker}
        selectedComponent={
          <div className={styles.selectedContainer}>
            <ProfilePhoto
              boringAvatarKey={selectedProjectMember?.account.accountId || ""}
              url={selectedProjectMember?.account.profilePicture?.url}
              wrapperClassName={styles.profilePic}
            />
            {selectedProjectMember?.account.username}
          </div>
        }
        emptySelectionLabel={t("newTaskFormPickAssigneeButtonLabel")}
        onUnpickClick={deselect}
      />
      <input type="hidden" value={selectedProjectMember?.accountId || "no-assignee"} {...register("assignedTo")} />
    </div>
  );
};

export default forwardRef<IProjectMemberPickerButtonRef, ProjectMemberPickerButtonProps>(ProjectMemberPickerButton);