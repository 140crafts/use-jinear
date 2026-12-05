import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import { useDebouncedEffect } from "@/hooks/useDebouncedEffect";
import type { TeamMemberDto } from "@/model/be/jinear-core";
import { useRetrieveTeamMembersQuery } from "@/store/api/teamMemberApi";
import {
  closeTeamMemberPickerModal,
  selectTeamMemberPickerModalCurrentAccountId,
  selectTeamMemberPickerModalInitialSelectionOnMultiple,
  selectTeamMemberPickerModalMultiple,
  selectTeamMemberPickerModalOnPick,
  selectTeamMemberPickerModalOnRemove,
  selectTeamMemberPickerModalTeamId,
  selectTeamMemberPickerModalTitle,
  selectTeamMemberPickerModalVisible
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";

import useTranslation from "@/locales/useTranslation";
import React, {type ChangeEvent, useEffect, useRef, useState } from "react";
import { LuCheck, LuCircleSlash } from "react-icons/lu";
import Modal from "../modal/Modal";
import styles from "./TeamMemberPickerModal.module.css";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import GradientLine from "@/components/gradientLine/GradientLine";

interface TeamMemberPickerModalProps {
}

const TeamMemberPickerModal: React.FC<TeamMemberPickerModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectTeamMemberPickerModalVisible);
  const inputRef = useRef<HTMLInputElement>(null);
  const [input, setInput] = useState<string>("");
  const [searchValue, setSearchValue] = useState<string>("");
  const [selectedTeamMembers, setSelectedTeamMembers] = useState<TeamMemberDto[]>([]);
  const teamId = useTypedSelector(selectTeamMemberPickerModalTeamId);
  const multiple = useTypedSelector(selectTeamMemberPickerModalMultiple);
  const initialSelectionOnMultiple = useTypedSelector(selectTeamMemberPickerModalInitialSelectionOnMultiple);
  const currentAccountId = useTypedSelector(selectTeamMemberPickerModalCurrentAccountId);
  const onPick = useTypedSelector(selectTeamMemberPickerModalOnPick);
  const title = useTypedSelector(selectTeamMemberPickerModalTitle);
  const onRemove = useTypedSelector(selectTeamMemberPickerModalOnRemove);

  const { currentData: teamMemberListResponse, isFetching } = useRetrieveTeamMembersQuery(
    { teamId: teamId || "" },
    {
      skip: teamId == null
    }
  );

  const filteredList =
    teamMemberListResponse?.data.content.filter(
      (teamMemberDto) => searchValue == "" || teamMemberDto.account.username?.indexOf(searchValue.toLowerCase()) != -1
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
      setSelectedTeamMembers(initialSelectionOnMultiple);
    }
  }, [initialSelectionOnMultiple]);

  useDebouncedEffect(() => setSearchValue(input), [input], 500);

  const onTextChange = (e: ChangeEvent<HTMLInputElement>) => {
    setInput(e.target.value);
  };

  const close = () => {
    setSearchValue("");
    setInput("");
    setSelectedTeamMembers([]);
    dispatch(closeTeamMemberPickerModal());
  };

  const isSelected = (teamMemberDto: TeamMemberDto) =>
    multiple
      ? selectedTeamMembers.some((teamMember) => teamMember.teamMemberId == teamMemberDto.teamMemberId)
      : teamMemberDto.accountId == currentAccountId;

  const toggleSelected = (teamMemberDto: TeamMemberDto) => {
    if (isSelected(teamMemberDto)) {
      setSelectedTeamMembers(selectedTeamMembers.filter((teamMember) => teamMember.teamMemberId != teamMemberDto.teamMemberId));
    } else {
      setSelectedTeamMembers([...selectedTeamMembers, teamMemberDto]);
    }
  };

  const pickAndClose = (selectedTeamMemberDto: TeamMemberDto) => {
    onPick?.([selectedTeamMemberDto]);
    close();
  };

  const submitPickedAndClose = () => {
    onPick?.(selectedTeamMembers);
    close();
  };

  const removeAndClose = () => {
    onRemove?.();
    close();
  };

  return (
    <Modal
      visible={visible}
      title={title ?? t("teamMemberPickerModalTitle")}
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
          placeholder={t("teamMemberPickerModalFilterPlaceholder")}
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
            <span className={styles.name}>{t("teamMemberPickerModalNoMember")}</span>
            <div className={styles.state}>{!currentAccountId && <LuCheck />}</div>
          </Button>
        )}

        {filteredList.map((teamMemberDto) => (
          <Button
            key={`team-member-search-result-list-${teamMemberDto.teamMemberId}`}
            className={styles.row}
            onClick={() => (multiple ? toggleSelected(teamMemberDto) : pickAndClose(teamMemberDto))}
          >
            <div className={styles.rowIcon}>
              <ProfilePhoto
                boringAvatarKey={teamMemberDto.account.accountId || ""}
                url={teamMemberDto.account.profilePicture?.url}
                wrapperClassName={styles.profilePic}
              />
            </div>
            <span className={styles.name}>{teamMemberDto.account.username}</span>
            <div className={styles.state}>{isSelected(teamMemberDto) && <LuCheck />}</div>
          </Button>
        ))}

        {isFetching && teamMemberListResponse == null && (
          <div className={styles.messageContainer}>
            <CircularLoading size={17} />
          </div>
        )}

        {teamMemberListResponse && filteredList.length == 0 && (
          <div className={styles.messageContainer}>{t("teamMemberPickerModalEmptyState")}</div>
        )}
      </div>

      {multiple && (
        <div className={styles.footer}>
          <GradientLine />
          <div className={styles.actionBar}>
            <span className={styles.selectedCount}>
              {t("teamMemberPickerModalSelectedCount").replace("${count}", `${selectedTeamMembers.length}`)}
            </span>
            <Button heightVariant={ButtonHeight.short} onClick={close}>
              {t("teamMemberPickerModalCancelButton")}
            </Button>
            <Button
              heightVariant={ButtonHeight.short}
              variant={ButtonVariants.contrast}
              className={styles.contButton}
              onClick={submitPickedAndClose}
              shortcut="pickerConfirm"
            >
              {t("teamMemberPickerModalSelectButton")}
            </Button>
          </div>
        </div>
      )}
    </Modal>
  );
};

export default TeamMemberPickerModal;
