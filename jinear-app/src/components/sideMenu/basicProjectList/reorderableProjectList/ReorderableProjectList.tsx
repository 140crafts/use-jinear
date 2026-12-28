import BasicProjectButton from "@/components/sideMenu/basicProjectList/basicProjectButton/BasicProjectButton";
import {usePointerDragToReorder} from "@/hooks/usePointerDragToReorder";
import type {CurrentAccountProjectMembershipDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useChangeMembershipOrderMutation} from "@/store/api/projectMemberApi";
import {changeOrderOfMembership} from "@/util/projectMembershipOrder";
import cn from "classnames";
import React, {useState} from "react";
import styles from "./ReorderableProjectList.module.scss";

interface ReorderableProjectListProps {
    workspace: WorkspaceDto;
    memberships: CurrentAccountProjectMembershipDto[];
}

const ReorderableProjectList: React.FC<ReorderableProjectListProps> = ({workspace, memberships}) => {
    const [changeMembershipOrder] = useChangeMembershipOrderMutation();

    // The cache notifies this component one frame after the drop. Without this list, the project jumps back for that frame.
    const [membershipsWhileSaving, setMembershipsWhileSaving] = useState<CurrentAccountProjectMembershipDto[] | null>(null);
    const shownMemberships = membershipsWhileSaving ?? memberships;

    const moveProject = async (fromIndex: number, toIndex: number) => {
        const {projectId} = shownMemberships[fromIndex];
        const {order: newOrder} = shownMemberships[toIndex];
        setMembershipsWhileSaving(changeOrderOfMembership(shownMemberships, projectId, newOrder));
        await changeMembershipOrder({workspaceId: workspace.workspaceId, projectId, newOrder});
        setMembershipsWhileSaving(null);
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
