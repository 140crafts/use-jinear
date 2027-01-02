import type {TaskDto} from "@/model/be/jinear-core";
import {
    useInitializeTaskSubscriptionMutation,
    useRemoveTaskSubscriptionMutation,
    useRetrieveSubscriptionQuery
} from "@/store/api/taskSubscriptionApi";

export const useTaskSubscription = ({taskId}: TaskDto) => {
    const {currentData: taskSubscriptionResponse, isFetching} = useRetrieveSubscriptionQuery({taskId});
    const [initializeTaskSubscription, {isLoading: isInitializeLoading}] = useInitializeTaskSubscriptionMutation();
    const [removeTaskSubscription, {isLoading: isRemoveLoading}] = useRemoveTaskSubscriptionMutation();

    const isSubscribed = taskSubscriptionResponse?.data != null;
    const isSubscriptionUnknown = isFetching && taskSubscriptionResponse == null;
    const isToggleSubscriptionLoading = isInitializeLoading || isRemoveLoading;

    const toggleSubscription = () => {
        if (isSubscribed) {
            removeTaskSubscription({taskId});
        } else {
            initializeTaskSubscription({taskId});
        }
    };

    return {isSubscribed, isSubscriptionUnknown, isToggleSubscriptionLoading, toggleSubscription};
};
