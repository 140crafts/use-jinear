import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import { useDebouncedEffect } from "@/hooks/useDebouncedEffect";
import type { ProjectMemberDto } from "@/model/be/jinear-core";
import { useRetrieveProjectMembersQuery } from "@/store/api/projectMemberApi";
import {
  closeProjectMemberPickerModal,
  selectProjectMemberPickerModalCurrentAccountId,
  selectProjectMemberPickerModalInitialSelectionOnMultiple,
  selectProjectMemberPickerModalMultiple,
  selectProjectMemberPickerModalOnPick,
  selectProjectMemberPickerModalOnRemove,
  selectProjectMemberPickerModalProjectId,
  selectProjectMemberPickerModalTitle,
  selectProjectMemberPickerModalVisible
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";

import useTranslation from "@/locales/useTranslation";
import React, {type ChangeEvent, useEffect, useRef, useState } from "react";
import { LuCheck, LuCircleSlash } from "react-icons/lu";
import Modal from "../modal/Modal";
import styles from "./ProjectMemberPickerModal.module.css";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import GradientLine from "@/components/gradientLine/GradientLine";

interface ProjectMemberPickerModalProps {
}

const ProjectMemberPickerModal: React.FC<ProjectMemberPickerModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectProjectMemberPickerModalVisible);
  const inputRef = useRef<HTMLInputElement>(null);
  const [input, setInput] = useState<string>("");
  const [searchValue, setSearchValue] = useState<string>("");
  const [selectedProjectMembers, setSelectedProjectMembers] = useState<ProjectMemberDto[]>([]);
  const projectId = useTypedSelector(selectProjectMemberPickerModalProjectId);
  const multiple = useTypedSelector(selectProjectMemberPickerModalMultiple);
  const initialSelectionOnMultiple = useTypedSelector(selectProjectMemberPickerModalInitialSelectionOnMultiple);
  const currentAccountId = useTypedSelector(selectProjectMemberPickerModalCurrentAccountId);
  const onPick = useTypedSelector(selectProjectMemberPickerModalOnPick);
  const title = useTypedSelector(selectProjectMemberPickerModalTitle);
  const onRemove = useTypedSelector(selectProjectMemberPickerModalOnRemove);

  const { currentData: projectMemberListResponse, isFetching } = useRetrieveProjectMembersQuery(
    { projectId: projectId || "" },
    {
      skip: projectId == null
    }
  );

  const filteredList =
    projectMemberListResponse?.data.content.filter(
      (projectMemberDto) => searchValue == "" || projectMemberDto.account.username?.indexOf(searchValue.toLowerCase()) != -1
    ) || [];

  useEffect(() => {
    setTimeout(() => {
      if (visible && inputRef.current) {
        inputRef.current.focus?.();
      }
    }, 250);
  }, [visible]);

  useEffect(() => {
    if (initialSelectionOnMultiple != null && initialSelectionOnMultiple?.length != 0) {
      setSelectedProjectMembers(initialSelectionOnMultiple);
    }
  }, [initialSelectionOnMultiple]);

  useDebouncedEffect(() => setSearchValue(input), [input], 500);

  const onTextChange = (e: ChangeEvent<HTMLInputElement>) => {
    setInput(e.target.value);
  };

  const close = () => {
    setSearchValue("");
    setInput("");
    setSelectedProjectMembers([]);
    dispatch(closeProjectMemberPickerModal());
  };

  const isSelected = (projectMemberDto: ProjectMemberDto) =>
    multiple
      ? selectedProjectMembers.some((projectMember) => projectMember.projectMemberId == projectMemberDto.projectMemberId)
      : projectMemberDto.accountId == currentAccountId;

  const toggleSelected = (projectMemberDto: ProjectMemberDto) => {
    if (isSelected(projectMemberDto)) {
      setSelectedProjectMembers(selectedProjectMembers.filter((projectMember) => projectMember.projectMemberId != projectMemberDto.projectMemberId));
    } else {
      setSelectedProjectMembers([...selectedProjectMembers, projectMemberDto]);
    }
  };

  const pickAndClose = (selectedProjectMemberDto: ProjectMemberDto) => {
    onPick?.([selectedProjectMemberDto]);
    close();
  };

  const submitPickedAndClose = () => {
    onPick?.(selectedProjectMembers);
    close();
  };

  const removeAndClose = () => {
    onRemove?.();
    close();
  };

  return (
    <Modal
      visible={visible}
      title={title ?? t("projectMemberPickerModalTitle")}
      bodyClass={styles.container}
      hasTitleCloseButton={true}
      requestClose={close}
      height={"height-medium-or-full"}
    >
      <div className={styles.searchBar}>
        <input
          ref={inputRef}
          type={"text"}
          className={styles.searchInput}
          placeholder={t("projectMemberPickerModalFilterPlaceholder")}
          value={input}
          onChange={onTextChange}
        />
      </div>
      <div className={styles.line}>
        <GradientLine />
      </div>

      <div className={styles.list}>
        {!multiple && onRemove && (
          <Button className={styles.row} onClick={removeAndClose}>
            <LuCircleSlash className={styles.rowIcon} />
            <span className={styles.name}>{t("projectMemberPickerModalNoMember")}</span>
            <div className={styles.state}>{!currentAccountId && <LuCheck />}</div>
          </Button>
        )}

        {filteredList.map((projectMemberDto) => (
          <Button
            key={`project-member-search-result-list-${projectMemberDto.projectMemberId}`}
            className={styles.row}
            onClick={() => (multiple ? toggleSelected(projectMemberDto) : pickAndClose(projectMemberDto))}
          >
            <div className={styles.rowIcon}>
              <ProfilePhoto
                boringAvatarKey={projectMemberDto.account.accountId || ""}
                url={projectMemberDto.account.profilePicture?.url}
                wrapperClassName={styles.profilePic}
              />
            </div>
            <span className={styles.name}>{projectMemberDto.account.username}</span>
            <div className={styles.state}>{isSelected(projectMemberDto) && <LuCheck />}</div>
          </Button>
        ))}

        {isFetching && projectMemberListResponse == null && (
          <div className={styles.messageContainer}>
            <CircularLoading size={17} />
          </div>
        )}

        {projectMemberListResponse && filteredList.length == 0 && (
          <div className={styles.messageContainer}>{t("projectMemberPickerModalEmptyState")}</div>
        )}
      </div>

      {multiple && (
        <div className={styles.footer}>
          <GradientLine />
          <div className={styles.actionBar}>
            <span className={styles.selectedCount}>
              {t("projectMemberPickerModalSelectedCount").replace("${count}", `${selectedProjectMembers.length}`)}
            </span>
            <Button heightVariant={ButtonHeight.short} onClick={close}>
              {t("projectMemberPickerModalCancelButton")}
            </Button>
            <Button
              heightVariant={ButtonHeight.short}
              variant={ButtonVariants.contrast}
              className={styles.contButton}
              onClick={submitPickedAndClose}
              shortcut="pickerConfirm"
            >
              {t("projectMemberPickerModalSelectButton")}
            </Button>
          </div>
        </div>
      )}
    </Modal>
  );
};

export default ProjectMemberPickerModal;
