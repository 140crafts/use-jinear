import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {
    useChangeProjectIconAndIconColorMutation,
    useChangeProjectProfilePictureMutation,
    useRemoveProjectProfilePictureMutation
} from "@/store/api/projectApi";
import {popIconAndColorPickerModal} from "@/store/slice/modalSlice";
import {type ChangeEvent, useRef} from "react";
import {LuHouse} from "react-icons/lu";

export const useProjectIconAndImageEditor = (project: ProjectDto) => {
    const dispatch = useAppDispatch();
    const imageInputRef = useRef<HTMLInputElement>(null);
    const [changeProjectIconAndIconColor, {isLoading: isIconChangeLoading}] = useChangeProjectIconAndIconColorMutation();
    const [changeProjectProfilePicture, {isLoading: isImageChangeLoading}] = useChangeProjectProfilePictureMutation();
    const [removeProjectProfilePicture, {isLoading: isImageRemoveLoading}] = useRemoveProjectProfilePictureMutation();
    const {projectId} = project;

    const savePickedIconAndColor = ({icon, hexColorWithoutHash}: PickedIconAndColor) => {
        changeProjectIconAndIconColor({projectId, body: {icon, iconColor: hexColorWithoutHash}});
    };

    const popIconAndColorPicker = () => {
        dispatch(
            popIconAndColorPickerModal({
                visible: true,
                initiallyPickedIcon: project.icon,
                initiallyPickedHexColorWithoutHash: project.iconColor,
                iconShownWhenNoIconIsPicked: LuHouse,
                onSubmitPickedIconAndColor: savePickedIconAndColor
            })
        );
    };

    const openImagePicker = () => {
        imageInputRef.current?.click();
    };

    const uploadSelectedImage = (e: ChangeEvent<HTMLInputElement>) => {
        const selectedImage = e.target.files?.[0];
        // The browser sends no change event when the same file is picked again, unless the value is cleared.
        e.target.value = "";
        if (!selectedImage) {
            return;
        }
        const formData = new FormData();
        formData.append("file", selectedImage);
        changeProjectProfilePicture({projectId, formData});
    };

    const removeImage = () => {
        removeProjectProfilePicture({projectId});
    };

    return {
        hasImage: project.profilePicture != null,
        imageInputRef,
        popIconAndColorPicker,
        openImagePicker,
        uploadSelectedImage,
        removeImage,
        isIconChangeLoading,
        isImageChangeLoading,
        isImageRemoveLoading,
        isLoading: isIconChangeLoading || isImageChangeLoading || isImageRemoveLoading
    };
};
