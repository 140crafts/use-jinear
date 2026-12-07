export const idListsHaveSameIdsInAnyOrder = (firstIdList: string[], secondIdList: string[]) =>
    firstIdList.length == secondIdList.length && firstIdList.every((id) => secondIdList.includes(id));
