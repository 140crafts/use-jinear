import React, {useMemo} from "react";
import styles from "./MaterialViewRow.module.css";
import type {MaterialAccessType, MaterialDto, WorkspaceDto} from "@/be/jinear-core";
import {format} from "date-fns";
import useTranslation, {type StringKeys} from "@/locals/useTranslation";
import {humanReadibleFileSize} from "@/util/FileSizeFormatter";
import {
    LuFile,
    LuFileArchive,
    LuFileMusic,
    LuFileChartColumn,
    LuFileImage,
    LuFileJson,
    LuFileChartPie,
    LuFileText,
    LuFileVideo2,
    LuFolder,
    LuFolderInput,
    LuGlobe as LuEarth, LuLink,
    LuLock,
    LuMinus,
    LuTextCursorInput,
    LuTrash,
    LuUserCheck,
    LuUserPlus,
    LuUsers
} from "react-icons/lu";
import {calculateDateDiff} from "@/util/DateHelper";
import cn from "classnames";
import {
    useDragOverMaterialId,
    useResetList,
    useSelectedMaterial,
    useSetDragOverMaterialId,
    useSetSelectedMaterial
} from "@/components/workspaceFilesPage/context/MaterialViewContext";
import Logger from "@/util/logger";
import Button, {ButtonHeight} from "@/components/button";
import {useMoveToFolderMutation} from "@/api/materialOperationApi";
import {useMaterialActions} from "@/components/workspaceFilesPage/materialListView/useMaterialActions";
import {API_ROOT} from "@/util/constants";
import useWidthLimit, {MOBILE_LAYOUT_BREAKPOINT} from "@/hooks/useWidthLimit";
import ProfilePhoto from "@/components/profilePhoto";

interface MaterialViewRowProps {
    material: MaterialDto;
    workspace: WorkspaceDto;
    onContextMenu: (event: React.MouseEvent<HTMLElement>, material: MaterialDto) => void;
}

export const ICON_MAP = {
    "default": LuFile,
    "video": LuFileVideo2,
    "image": LuFileImage,
    "audio": LuFileMusic,
    "json": LuFileJson,
    "x-compressed": LuFileArchive,
    "x-apple-diskimage": LuFileArchive,
    "iso": LuFileArchive,
    "diskimage": LuFileArchive,
    "zip": LuFileArchive,
    "pdf": LuFileText,
    "text": LuFileText,
    "document": LuFileText,
    "sheet": LuFileChartColumn,
    "presentation": LuFileChartPie
};

export const getMaterialIcon = (contentType?: string) => {
    const parts = contentType?.split("/");
    const type = parts?.find(part => Object.keys(ICON_MAP).find(value => value.indexOf(part) != -1)) ?? "default";
    // @ts-expect-error ignore
    return ICON_MAP[type];
};

const logger = Logger("MaterialViewRow");

const MAIN_BUTTON_OF_POINTER = 0;

const ACCESS_TYPE_TOOLTIP_MAP: Record<MaterialAccessType, StringKeys> = {
    OWNER_ONLY: "materialListRowAccessOnlyYouTooltip",
    WORKSPACE_MEMBERS: "materialListRowAccessWorkspaceMembersTooltip",
    GRAINED: "materialListRowAccessGrainedTooltip",
    ANYONE_WITH_LINK: "materialListRowAccessAnyoneWithTheLinkTooltip"
};

export const ACCESS_TYPE_ICON_MAP = {
    OWNER_ONLY: LuLock,
    WORKSPACE_MEMBERS: LuUsers,
    GRAINED: LuUserCheck,
    ANYONE_WITH_LINK: LuEarth
};

const MaterialViewRow: React.FC<MaterialViewRowProps> = ({material, workspace, onContextMenu}) => {
    const {t} = useTranslation();
    const {
        hasUpdatePermission,
        open,
        copyMediaLink,
        popAccessModal,
        popChangeNameModal,
        popFolderPicker,
        popAreYouSureModalForPermanentlyDelete
    } = useMaterialActions(material, workspace);

    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});

    const resetList = useResetList();
    const [moveToFolder, {}] = useMoveToFolderMutation();

    const lastTapRef = React.useRef<number>(0);
    const dragCounter = React.useRef(0);
    const dragOverMaterialId = useDragOverMaterialId();
    const setDragOverMaterialId = useSetDragOverMaterialId();

    const isDragOver = material.materialId == dragOverMaterialId;

    const setSelectedMaterial = useSetSelectedMaterial();
    const selectedMaterial = useSelectedMaterial();
    const selectedMaterialId = selectedMaterial?.materialId;

    const isSelected = selectedMaterialId == material.materialId;

    const createdFullDate = format(new Date(material.createdDate), t("dateTimeFormat"));
    const updateFullDate = material.lastUpdatedDate ? format(new Date(material.lastUpdatedDate), t("dateTimeFormat")) : undefined;

    const {diffInDaysLastUpdate, diffInDaysCreate} = useMemo(() => {
        const diffInDaysLastUpdate = calculateDateDiff(material.lastUpdatedDate);
        const diffInDaysCreate = calculateDateDiff(material.createdDate);
        return {diffInDaysLastUpdate, diffInDaysCreate};
    }, [material.lastUpdatedDate, material.createdDate]);

    const FileIcon = material.materialType == "FOLDER" ? LuFolder : getMaterialIcon(material.media?.contentType ?? "default");
    const shouldOmitDoubleClick = material.materialType == "FILE" && isMobile;

    const accessUserUserNames = material.materialAccesses?.map(access => access.account?.username);
    let accessTypeTooltip = t(ACCESS_TYPE_TOOLTIP_MAP[material.materialAccessType]);
    accessTypeTooltip = material.materialAccessType == "GRAINED" && accessUserUserNames?.length > 0 ? `${accessTypeTooltip} (${accessUserUserNames?.join(",")})` : accessTypeTooltip;
    const AccessTypeIcon = ACCESS_TYPE_ICON_MAP[material.materialAccessType];

    const handleTap = (event: React.PointerEvent) => {
        if (event.button != MAIN_BUTTON_OF_POINTER) {
            return;
        }
        const now = Date.now();
        const DOUBLE_TAP_DELAY = 300;

        if (now - lastTapRef.current < DOUBLE_TAP_DELAY) {
            open();
            lastTapRef.current = 0;
        } else {
            lastTapRef.current = now;
            setSelectedMaterial(material);
        }
    };

    const handleDragEnter = () => {
        if (material.materialType == "FOLDER") {
            dragCounter.current++;
            setDragOverMaterialId(material.materialId);
        }
    };

    const handleDragLeave = () => {
        if (material.materialType == "FOLDER") {
            dragCounter.current--;
            if (dragCounter.current === 0) {
                setDragOverMaterialId();
            }
        }
    };

    const onDrop = () => {
        if (material.materialType == "FOLDER" && selectedMaterialId) {
            logger.log({droppedTo: material.materialId, selectedMaterialId});
            const body = {materialId: selectedMaterialId, parentMaterialId: material.materialId};
            moveToFolder({body, onFulfilled: resetList});
            setDragOverMaterialId();
        }
    };

    return (
        <tr
            draggable={true}
            key={material.materialId}
            className={cn(styles.container, isSelected && styles.selected, isDragOver && styles.dragOver)}
            onPointerDown={shouldOmitDoubleClick ? undefined : handleTap}
            onContextMenu={(event) => onContextMenu(event, material)}
            onDragOver={(event) => event.preventDefault()}
            onDragEnter={handleDragEnter}
            onDragLeave={handleDragLeave}
            onDrop={onDrop}
        >
            <td>
                <div className={styles.materialName}>
                    <FileIcon size={16} className={styles.icon}/>
                    {material.materialType === "FILE" ? (
                        <a
                            href={`${API_ROOT}v1/material/media/${material.materialId}`}
                            className={cn(isSelected ? styles.nameSelected : styles.name, "line-clamp", "flex-1")}
                            target="_blank"
                            rel="noopener noreferrer"
                            onClick={shouldOmitDoubleClick ? undefined : (e) => e.preventDefault()}
                        >
                            {material.name}
                        </a>
                    ) : (
                        <span className={cn(isSelected ? styles.nameSelected : styles.name, "line-clamp")}>
              {material.name}
            </span>
                    )}
                </div>
            </td>
            <td data-tooltip-right={material.owner?.username}>
                <div className={styles.accessIconContainer}>
                    <ProfilePhoto
                        boringAvatarKey={material.ownerId}
                        url={material.owner?.profilePicture?.url}
                        wrapperClassName={styles.accessUserProfilePic}
                    />
                </div>
            </td>
            <td
                data-tooltip-right={material.materialAccessType == "GRAINED" ? undefined : accessTypeTooltip}
                data-tooltip-multiline={material.materialAccessType == "GRAINED" ? accessTypeTooltip : undefined}
            >
                <div className={styles.accessIconContainer}>
                    <AccessTypeIcon className={"icon"}/>
                </div>
            </td>

            {!isMobile &&
                <td className={styles.infoColumn}>
                    {material.media?.size ?
                        <span className={"line-clamp"}>
              {humanReadibleFileSize(material.media?.size)}
            </span> :
                        <LuMinus/>
                    }
                </td>
            }

            {/*{!isMobile &&*/}
            {/*  <td className={styles.infoColumn} data-tooltip={updateFullDate}>*/}
            {/*  <span className={"line-clamp"}>*/}
            {/*    {diffInDaysLastUpdate}*/}
            {/*  </span>*/}
            {/*  </td>*/}
            {/*}*/}

            <td className={styles.infoColumn} data-tooltip={createdFullDate}>
      <span className={"line-clamp"}>
        {diffInDaysCreate}
        </span>
            </td>


            <td style={{position: "relative"}}>

                <div
                    className={cn(styles.moreButtonContainer, isSelected && styles.moreButtonContainerSelected)}>
                    <Button
                        heightVariant={ButtonHeight.short2x}
                        className={isSelected ? styles.moreButtonSelected : undefined}
                        onClick={copyMediaLink}
                        data-tooltip-right={t("materialRowCopyLinkButtonTooltip")}
                    >
                        <LuLink size={14} className={styles.icon}/>
                    </Button>
                    {hasUpdatePermission &&
                        <>
                            <Button
                                heightVariant={ButtonHeight.short2x}
                                className={isSelected ? styles.moreButtonSelected : undefined}
                                onClick={popAccessModal}
                                data-tooltip-right={t("materialRowChangeAccessButtonTooltip")}
                            >
                                <LuUserPlus size={14} className={styles.icon}/>
                            </Button>

                            <Button
                                heightVariant={ButtonHeight.short2x}
                                className={isSelected ? styles.moreButtonSelected : undefined}
                                onClick={popChangeNameModal}
                                data-tooltip-right={t("materialRowChangeNameButtonTooltip")}
                            >
                                <LuTextCursorInput size={14} className={styles.icon}/>
                            </Button>
                            <Button
                                heightVariant={ButtonHeight.short2x}
                                className={isSelected ? styles.moreButtonSelected : undefined}
                                onClick={popFolderPicker}
                                data-tooltip-right={t("materialRowMoveButtonTooltip")}
                            >
                                <LuFolderInput size={14} className={styles.icon}/>
                            </Button>
                            <Button
                                heightVariant={ButtonHeight.short2x}
                                className={isSelected ? styles.moreButtonSelected : undefined}
                                onClick={popAreYouSureModalForPermanentlyDelete}
                                data-tooltip-right={t("materialRowDeleteButtonTooltip")}
                            >
                                <LuTrash size={14} className={styles.icon}/>
                            </Button>
                        </>
                    }
                </div>
            </td>

        </tr>
    );
};

export default MaterialViewRow;