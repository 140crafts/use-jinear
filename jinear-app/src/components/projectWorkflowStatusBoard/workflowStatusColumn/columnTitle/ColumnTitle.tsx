import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import type { ProjectWorkflowStatusDto } from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import styles from "./ColumnTitle.module.css";

interface ColumnTitleProps {
  workflowStatusDto: ProjectWorkflowStatusDto;
}

const ColumnTitle: React.FC<ColumnTitleProps> = ({ workflowStatusDto }) => {
  return (
    <div className={styles.container}>
      <div className={styles.titleContainer}>
        <div className={styles.iconContainer}><WorkflowStatusIcon workflowStatus={workflowStatusDto} size={20} /></div>
        <h2 className={cn(styles.title, "single-line")}>{workflowStatusDto.name}</h2>
      </div>
      {/* <Line /> */}
    </div>
  );
};

export default ColumnTitle;
