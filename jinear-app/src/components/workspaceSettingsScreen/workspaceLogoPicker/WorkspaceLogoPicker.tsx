import Button, { ButtonVariants } from "@/components/button";
import {PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} from "@/util/constants";
import Logger from "@/util/logger";
import React, {type ChangeEvent, useEffect, useRef } from "react";
import { FaPen } from "react-icons/fa";
import { IoCamera } from "react-icons/io5";
import cn from "classnames";
import styles from "./WorkspaceLogoPicker.module.css";

interface WorkspaceLogoPickerProps {
  disabled?: boolean;
  isUploading: boolean;
  currentPhotoPath?: string;
  selectedFile: File | undefined;
  setSelectedFile: React.Dispatch<React.SetStateAction<File | undefined>>;
  selectedFilePreview: string | undefined;
  setSelectedFilePreview: React.Dispatch<React.SetStateAction<string | undefined>>;
}

const logger = Logger("WorkspaceLogoPickerPicker");

const WorkspaceLogoPicker: React.FC<WorkspaceLogoPickerProps> = ({
                                                                   disabled = false,
                                                                   isUploading,
                                                                   currentPhotoPath,
                                                                   selectedFile,
                                                                   setSelectedFile,
                                                                   selectedFilePreview,
                                                                   setSelectedFilePreview
                                                                 }) => {
  const photoPickerButtonRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!selectedFile) {
      setSelectedFilePreview(undefined);
      return;
    }
    const objectUrl = URL.createObjectURL(selectedFile);
    setSelectedFilePreview(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [selectedFile]);

  const pickPhoto = () => {
    if (disabled || isUploading) {
      return;
    }
    logger.log({ selectedFilePreview });
    setSelectedFile(undefined);
    if (photoPickerButtonRef.current) {
      photoPickerButtonRef.current.value = "";
      photoPickerButtonRef.current.click();
    }
  };

  const onSelectFile = (event: ChangeEvent<HTMLInputElement>) => {
    const target = event.target as HTMLInputElement;
    if (target.files && target.files.length) {
      const file = event.target?.files?.[0];
      setSelectedFile(file);
      return;
    }
    setSelectedFile(undefined);
  };

  return (
    <>
      {selectedFile || currentPhotoPath ? (
        <div className={styles.photoContainer}>
          <img
            alt={"Workspace logo"}
            src={selectedFilePreview ? selectedFilePreview : currentPhotoPath}
            className={cn(styles.profilePicture, isUploading && styles.uploadingPicture)}
            onClick={pickPhoto}
          />
          <Button disabled={disabled || isUploading} loading={isUploading} className={styles.changeLabel}
                  variant={ButtonVariants.filled2} onClick={pickPhoto}>
            <FaPen />
          </Button>
        </div>
      ) : (
        <Button disabled={disabled} className={styles.profilePicture} onClick={pickPhoto}>
          <IoCamera size={32} />
        </Button>
      )}
      <input
        ref={photoPickerButtonRef}
        id={"photo-picker"}
        type="file"
        accept={PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS}
        className={styles.photoInput}
        onChange={onSelectFile}
      />
    </>
  );
};

export default WorkspaceLogoPicker;
