import type {TopicDto} from "@/model/be/jinear-core";
import {getTextColor} from "@/util/colorHelper";
import cn from "classnames";
import React from "react";
import styles from "./TopicInfo.module.css";

interface TopicInfoProps {
    topic: TopicDto;
    className?: string;
}

const TopicInfo: React.FC<TopicInfoProps> = ({topic, className}) => {
    return (
        <div
            className={cn(styles.container, className)}
            style={{
                backgroundColor: topic ? `#${topic?.color}` : undefined,
            }}
        >
            <b
                className={cn("line-clamp", styles.topicName)}
                style={{
                    textAlign: "center",
                    color: topic ? getTextColor(`#${topic.color}`) : undefined,
                }}
            >
                {topic.name}
            </b>
        </div>
    );
};

export default TopicInfo;
