import {useChangeProjectCoverImageMutation, useRemoveProjectCoverImageMutation} from "@/store/api/projectApi";
import {type ChangeEvent, useRef} from "react";

export const useProjectCoverImageEditor = (projectId: string) => {
    const coverImageInputRef = useRef<HTMLInputElement>(null);
    const [changeProjectCoverImage, {isLoading: isCoverImageChangeLoading}] = useChangeProjectCoverImageMutation();
    const [removeProjectCoverImage, {isLoading: isCoverImageRemoveLoading}] = useRemoveProjectCoverImageMutation();

    const openCoverImagePicker = () => {
        coverImageInputRef.current?.click();
    };

    const uploadSelectedCoverImage = (e: ChangeEvent<HTMLInputElement>) => {
        const selectedCoverImage = e.target.files?.[0];
        // The browser sends no change event when the same file is picked again, unless the value is cleared.
        e.target.value = "";
        if (!selectedCoverImage) {
            return;
        }
        const formData = new FormData();
        formData.append("file", selectedCoverImage);
        changeProjectCoverImage({projectId, formData});
    };

    const removeCoverImage = () => {
        removeProjectCoverImage({projectId});
    };

    return {
        coverImageInputRef,
        openCoverImagePicker,
        uploadSelectedCoverImage,
        removeCoverImage,
        isCoverImageLoading: isCoverImageChangeLoading || isCoverImageRemoveLoading
    };
};
