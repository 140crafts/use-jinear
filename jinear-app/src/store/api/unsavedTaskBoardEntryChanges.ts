import type {PageDto, TaskBoardEntryDto} from "@/model/be/jinear-core";

type TaskBoardEntryPage = PageDto<TaskBoardEntryDto>;
export type TaskBoardEntryChange = (page: TaskBoardEntryPage) => TaskBoardEntryPage;

interface NewPlaceOfEntry {
    taskBoardEntryId: string;
    taskBoardEntryIdBefore?: string;
    taskBoardEntryIdAfter?: string;
}

let unsavedTaskBoardEntryChanges: TaskBoardEntryChange[] = [];

export const addUnsavedTaskBoardEntryChange = (change: TaskBoardEntryChange) => {
    unsavedTaskBoardEntryChanges = [...unsavedTaskBoardEntryChanges, change];
};

export const removeUnsavedTaskBoardEntryChange = (change: TaskBoardEntryChange) => {
    unsavedTaskBoardEntryChanges = unsavedTaskBoardEntryChanges.filter((other) => other != change);
};

export const withUnsavedTaskBoardEntryChanges: TaskBoardEntryChange = (page) =>
    unsavedTaskBoardEntryChanges.reduce((changedPage, change) => change(changedPage), page);

export const removeEntry = (taskBoardEntryId: string): TaskBoardEntryChange => (page) => {
    const content = page.content.filter((entry) => entry.taskBoardEntryId != taskBoardEntryId);
    if (content.length == page.content.length) {
        return page;
    }
    return {
        ...page,
        content,
        hasContent: content.length != 0,
        numberOfElements: page.numberOfElements - 1,
        totalElements: page.totalElements - 1
    };
};

export const moveEntry = ({taskBoardEntryId, taskBoardEntryIdBefore, taskBoardEntryIdAfter}: NewPlaceOfEntry): TaskBoardEntryChange => (page) => {
    const movedEntry = page.content.find((entry) => entry.taskBoardEntryId == taskBoardEntryId);
    const otherEntries = page.content.filter((entry) => entry.taskBoardEntryId != taskBoardEntryId);
    const indexOfEntryBefore = otherEntries.findIndex((entry) => entry.taskBoardEntryId == taskBoardEntryIdBefore);
    const indexOfEntryAfter = otherEntries.findIndex((entry) => entry.taskBoardEntryId == taskBoardEntryIdAfter);
    if (!movedEntry || (indexOfEntryBefore == -1 && indexOfEntryAfter == -1)) {
        return page;
    }
    const newIndex = indexOfEntryBefore != -1 ? indexOfEntryBefore + 1 : indexOfEntryAfter;
    return {...page, content: [...otherEntries.slice(0, newIndex), movedEntry, ...otherEntries.slice(newIndex)]};
};
