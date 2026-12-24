import useRefreshOpenPageData from "@/hooks/useRefreshOpenPageData";
import usePullToRefresh, {PULL_DISTANCE_TO_REFRESH_IN_PIXELS} from "@/hooks/usePullToRefresh";
import {useTypedSelector} from "@/store";
import {selectAnyMenuVisible} from "@/store/slice/displayPreferenceSlice";
import {selectAnyModalVisible} from "@/store/slice/modalSlice";
import cn from "classnames";
import React from "react";
import {LuRefreshCw} from "react-icons/lu";
import styles from "./PullToRefresh.module.css";

const ICON_ROTATION_PER_PULLED_PIXEL_IN_DEGREES = 4;

const PullToRefresh: React.FC = () => {
    const {isRefreshing, refreshOpenPageData} = useRefreshOpenPageData();
    const isAnyModalVisible = useTypedSelector(selectAnyModalVisible);
    const isAnyMenuVisible = useTypedSelector(selectAnyMenuVisible);
    const {pullDistance, isPulledPastRefreshDistance} = usePullToRefresh({
        canStartPull: !isRefreshing && !isAnyModalVisible && !isAnyMenuVisible,
        onPullReleasedPastRefreshDistance: refreshOpenPageData
    });

    const indicatorOffset = isRefreshing ? PULL_DISTANCE_TO_REFRESH_IN_PIXELS : pullDistance;
    if (indicatorOffset == 0) {
        return null;
    }

    return (
        <div
            className={styles.container}
            style={{transform: `translateY(${indicatorOffset}px)`}}
            aria-hidden={true}
        >
            <div
                className={cn(styles.indicator, (isPulledPastRefreshDistance || isRefreshing) && styles.indicatorReadyToRefresh)}
                style={{opacity: Math.min(1, indicatorOffset / PULL_DISTANCE_TO_REFRESH_IN_PIXELS)}}
            >
                <LuRefreshCw
                    size={16}
                    className={cn(isRefreshing && styles.spinningIcon)}
                    style={isRefreshing ? undefined : {transform: `rotate(${pullDistance * ICON_ROTATION_PER_PULLED_PIXEL_IN_DEGREES}deg)`}}
                />
            </div>
        </div>
    );
};

export default PullToRefresh;
