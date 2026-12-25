import SelectDeselectButton from "@/components/selectDeselectButton/SelectDeselectButton";
import type { TaskInitializeRequest, ProjectDto, TopicDto, WorkspaceDto } from "@/model/be/jinear-core";
import { popTopicPickerModal } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, { forwardRef, useEffect, useImperativeHandle, useState } from "react";
import type { UseFormRegister, UseFormSetValue } from "react-hook-form";
import { IoPricetagOutline } from "react-icons/io5";
import styles from "./TopicPickerButton.module.css";

interface TopicPickerButtonProps {
  workspace: WorkspaceDto;
  project: ProjectDto;
  register: UseFormRegister<TaskInitializeRequest>;
  setValue: UseFormSetValue<TaskInitializeRequest>;
}

export interface ITopicPickerButtonRef {
  reset: () => void;
}

const TopicPickerButton = ({ workspace, project, setValue, register }: TopicPickerButtonProps, ref: any) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const [selectedTopic, setSelectedTopic] = useState<TopicDto>();

  useEffect(() => {
    setValue("topicId", selectedTopic ? selectedTopic.topicId : "no-topic");
  }, [selectedTopic]);

  useImperativeHandle(ref, () => ({
    reset: () => setSelectedTopic(undefined)
  }));

  const onModalPick = (selection: TopicDto[]) => {
    if (selection.length != 0) {
      setSelectedTopic(selection[0]);
    }
  };

  const popTopicPicker = () => {
    dispatch(popTopicPickerModal({ visible: true, multiple: false, project, workspace, onPick: onModalPick }));
  };

  const deselect = () => {
    setSelectedTopic(undefined);
  };

  return (
    <div className={styles.container}>
      <SelectDeselectButton
        hasSelection={selectedTopic != null}
        onPickClick={popTopicPicker}
        selectedComponent={
          <div className={styles.selectedContainer}>
            <IoPricetagOutline />
            {selectedTopic?.name}
          </div>
        }
        emptySelectionLabel={t("newTaskFormPickTopicButtonLabel")}
        onUnpickClick={deselect}
      />
      <input type="hidden" value={selectedTopic?.topicId || "no-topic"} {...register("topicId")} />
    </div>
  );
};

export default forwardRef<ITopicPickerButtonRef, TopicPickerButtonProps>(TopicPickerButton);