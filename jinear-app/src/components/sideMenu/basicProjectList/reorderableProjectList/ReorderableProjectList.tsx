import BasicProjectButton from "@/components/sideMenu/basicProjectList/basicProjectButton/BasicProjectButton";
import {usePointerDragToReorder} from "@/hooks/usePointerDragToReorder";
import type {CurrentAccountProjectMembershipDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useReorderMembershipsMutation} from "@/store/api/projectMemberApi";
import {retrieveProjectIdsAfterMoveInGroup, sortMembershipsByProjectIds} from "@/util/projectMembershipOrder";
import cn from "classnames";
import React, {useState} from "react";
import styles from "./ReorderableProjectList.module.scss";

interface ReorderableProjectListProps {
    workspace: WorkspaceDto;
    memberships: CurrentAccountProjectMembershipDto[];
    everyMembershipInOrder: CurrentAccountProjectMembershipDto[];
}

const ReorderableProjectList: React.FC<ReorderableProjectListProps> = ({workspace, memberships, everyMembershipInOrder}) => {
    const [reorderMemberships] = useReorderMembershipsMutation();

    // The cache notifies this component one frame after the drop. Without this order, the project jumps back for that frame.
    const [projectIdsWhileSaving, setProjectIdsWhileSaving] = useState<string[] | null>(null);
    const shownMemberships = projectIdsWhileSaving ? sortMembershipsByProjectIds(memberships, projectIdsWhileSaving) : memberships;

    const moveProject = async (fromIndex: number, toIndex: number) => {
        const projectIdsOfGroup = shownMemberships.map((membership) => membership.projectId);
        const orderedProjectIds = retrieveProjectIdsAfterMoveInGroup(everyMembershipInOrder, projectIdsOfGroup, fromIndex, toIndex);
        setProjectIdsWhileSaving(orderedProjectIds);
        await reorderMemberships({workspaceId: workspace.workspaceId, orderedProjectIds});
        setProjectIdsWhileSaving(null);
    };

    const {liftedIndex, pointerDragPropsOfItemAt, stopScrollOfListWhileItemIsLifted} = usePointerDragToReorder(moveProject);

    return (
        <div ref={stopScrollOfListWhileItemIsLifted} className={styles.container}>
            {shownMemberships.map((membership, index) => (
                <div
                    key={membership.projectId}
                    className={cn(styles.reorderableItem, {
                        [styles.lifted]: liftedIndex === index,
                        [styles.makingRoomForLiftedItem]: liftedIndex !== null && liftedIndex !== index
                    })}
                    {...pointerDragPropsOfItemAt(index)}
                >
                    <BasicProjectButton workspace={workspace} membership={membership}/>
                </div>
            ))}
        </div>
    );
};

export default ReorderableProjectList;
