import React from "react";
import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import {
    closeProjectPickerModalV2,
    selectProjectPickerModalV2InitialSelectionOnMultiple,
    selectProjectPickerModalV2ModalData,
    selectProjectPickerModalV2Multiple,
    selectProjectPickerModalV2OnPick,
    selectProjectPickerModalV2Visible,
    selectProjectPickerModalV2WorkspaceId
} from "@/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locals/useTranslation";
import type {ProjectDto} from "@/be/jinear-core";
import Logger from "@/util/logger";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";

interface ProjectPickerModalV2Props {

}

const convertProjectDtoArrToGenericPickerModalElement = (projectDtoList?: ProjectDto[]): IGenericPickerModalElement[] => {
    return projectDtoList?.map(projectDto => {
        return {
            id: projectDto.projectId,
            label: projectDto.name,
            Icon: <ProjectIcon project={projectDto}/>,
            data: projectDto
        };
    }) || [];
};

const logger = Logger("ProjectPickerModalV2");

const ProjectPickerModalV2: React.FC<ProjectPickerModalV2Props> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectProjectPickerModalV2Visible);
    const workspaceId = useTypedSelector(selectProjectPickerModalV2WorkspaceId);
    const multiple = useTypedSelector(selectProjectPickerModalV2Multiple);
    const modalData = useTypedSelector(selectProjectPickerModalV2ModalData);
    const initialSelectionOnMultiple = useTypedSelector(selectProjectPickerModalV2InitialSelectionOnMultiple);
    const onPick = useTypedSelector(selectProjectPickerModalV2OnPick);

    const genericPickerProjectDtoModalData = convertProjectDtoArrToGenericPickerModalElement(modalData);
    const genericPickerProjectDtoInitialData = convertProjectDtoArrToGenericPickerModalElement(initialSelectionOnMultiple);

    const onGenericModalPick = (pickedList: IGenericPickerModalElement[]) => {
        logger.log({onGenericModalPick: pickedList});
        onPick?.(pickedList?.map(el => el.data));
    };

    const close = () => {
        dispatch(closeProjectPickerModalV2());
    };

    return (
        <GenericSelectModal
            visible={visible}
            title={t("projectPickerModalV2Title")}
            multiple={multiple}
            modalData={genericPickerProjectDtoModalData}
            initialSelectionOnMultiple={genericPickerProjectDtoInitialData}
            onPick={onGenericModalPick}
            searchable={true}
            searchInputPlaceholder={t("projectPickerModalV2SearchBarPlaceholder")}
            emptyLabel={t("projectPickerModalV2NoProjectFound")}
            requestClose={close}
        />
    );
};

export default ProjectPickerModalV2;