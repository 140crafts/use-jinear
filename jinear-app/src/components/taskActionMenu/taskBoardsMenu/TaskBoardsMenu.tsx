import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSearchInput from "@/components/dropdownMenu/DropdownMenuSearchInput";
import {useDebouncedEffect} from "@/hooks/useDebouncedEffect";
import useTranslation from "@/locales/useTranslation";
import {useDeleteTaskBoardEntryMutation, useInitializeTaskBoardEntryMutation} from "@/store/api/taskBoardEntryApi";
import {useRetrieveTaskAndTaskBoardsRelationQuery} from "@/store/api/taskBoardListingApi";
import React, {useState} from "react";
import {LuFolderKanban} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";

interface BoardOfMenu {
    taskBoardId: string;
    taskBoardEntryId?: string;
    title: string;
}

const TaskBoardsMenu: React.FC<TaskActionMenuProps> = ({tasks: [task], anchor, onClose}) => {
    const {t} = useTranslation();
    const [searchInput, setSearchInput] = useState("");
    const [searchedTitle, setSearchedTitle] = useState("");
    const [boardIdsInOrderOfAppearance, setBoardIdsInOrderOfAppearance] = useState<string[]>([]);
    const [requestedMembershipByBoardId, setRequestedMembershipByBoardId] = useState<Record<string, boolean>>({});
    const [initializeTaskBoardEntry] = useInitializeTaskBoardEntryMutation();
    const [deleteTaskBoardEntry] = useDeleteTaskBoardEntryMutation();
    const {currentData: boardsResponse} = useRetrieveTaskAndTaskBoardsRelationQuery({
        taskId: task.taskId,
        filterRecentsByName: searchedTitle
    });

    useDebouncedEffect(() => setSearchedTitle(searchInput.trim()), [searchInput], 300);

    const boardsOfTask = boardsResponse?.data.alreadyAddedBoards
        .filter((entry) => entry.taskBoard?.title?.toLocaleLowerCase().includes(searchedTitle.toLocaleLowerCase()))
        .map(({taskBoardId, taskBoardEntryId, taskBoard}): BoardOfMenu => ({taskBoardId, taskBoardEntryId, title: taskBoard.title})) ?? [];
    const otherBoards = boardsResponse?.data.recentBoards.content
        .map(({taskBoardId, title}): BoardOfMenu => ({taskBoardId, title})) ?? [];
    const boards = [...boardsOfTask, ...otherBoards];

    // The response lists the boards of the task first. Without a fixed order a board moves away under the pointer after a click.
    const newBoardIds = boards.map((board) => board.taskBoardId).filter((boardId) => !boardIdsInOrderOfAppearance.includes(boardId));
    if (newBoardIds.length != 0) {
        setBoardIdsInOrderOfAppearance([...boardIdsInOrderOfAppearance, ...newBoardIds]);
    }
    const boardsInFixedOrder = [...boards].sort((board, otherBoard) =>
        boardIdsInOrderOfAppearance.indexOf(board.taskBoardId) - boardIdsInOrderOfAppearance.indexOf(otherBoard.taskBoardId)
    );

    const forgetRequestedMembership = (boardId: string) => {
        setRequestedMembershipByBoardId(({[boardId]: _forgotten, ...remaining}) => remaining);
    };

    const toggleMembership = async ({taskBoardId, taskBoardEntryId}: BoardOfMenu) => {
        setRequestedMembershipByBoardId((requested) => ({...requested, [taskBoardId]: !taskBoardEntryId}));
        const {error} = taskBoardEntryId
            ? await deleteTaskBoardEntry({taskBoardEntryId, taskBoardId})
            : await initializeTaskBoardEntry({taskId: task.taskId, taskBoardId});
        if (error) {
            forgetRequestedMembership(taskBoardId);
        }
    };

    return (
        <DropdownMenuPanel label={t("taskTaskBoardModalTitle")} anchor={anchor} onClose={onClose}>
            <DropdownMenuSearchInput
                placeholder={t("taskTaskBoardModalFilterPlaceholder")}
                value={searchInput}
                onChange={setSearchInput}
            />
            {!boardsResponse && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {boardsInFixedOrder.map((board) => {
                const isOnBoard = board.taskBoardEntryId != null;
                const requestedMembership = requestedMembershipByBoardId[board.taskBoardId] ?? isOnBoard;
                return (
                    <DropdownMenuItem
                        key={board.taskBoardId}
                        icon={<LuFolderKanban/>}
                        label={board.title}
                        isChecked={requestedMembership}
                        disabled={requestedMembership != isOnBoard}
                        onSelect={() => toggleMembership(board)}
                    />
                );
            })}
            {boardsResponse && boards.length == 0 && (
                <DropdownMenuMessage>{t("taskTaskBoardModalEmptyState")}</DropdownMenuMessage>
            )}
        </DropdownMenuPanel>
    );
};

export default TaskBoardsMenu;
