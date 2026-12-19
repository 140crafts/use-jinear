import type { TaskAdditionalDataMap } from "@/model/app/store/task/TaskAdditionalDataMap";
import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type {RootState} from "@/store";

const initialState = {
  taskDataMap: {},
} as {
  taskDataMap: TaskAdditionalDataMap;
};

const slice = createSlice({
  name: "taskAdditionalData",
  initialState,
  reducers: {
    markHasUnreadNotification: {
      reducer: (state, action: PayloadAction<{ taskId: string; receivedAt: number }>) => {
        const {taskId, receivedAt} = action.payload;
        state.taskDataMap[taskId] = {lastNotificationAt: receivedAt};
      },
      prepare: (payload: { taskId: string }) => ({payload: {...payload, receivedAt: Date.now()}}),
    },
    clearHasUnreadNotification: (state, action: PayloadAction<{ taskId: string }>) => {
      delete state.taskDataMap[action.payload.taskId];
    },
    clearHasUnreadNotificationOnAllTasks: (state, action: PayloadAction<void>) => {
      state.taskDataMap = initialState.taskDataMap;
    },
    resetTaskAdditionalData: () => initialState,
  },
});

export const {
  markHasUnreadNotification,
  clearHasUnreadNotification,
  clearHasUnreadNotificationOnAllTasks,
  resetTaskAdditionalData,
} = slice.actions;
export default slice.reducer;

export const selectTaskAdditionalData = (taskId: string) => (state: RootState) => state.taskAdditionalData.taskDataMap[taskId];
