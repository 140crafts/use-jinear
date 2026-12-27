import Button from "@/components/button";
import {PICTURE_TYPES_THAT_THE_SERVER_ACCEPTS} from "@/util/constants";
import Logger from "@/util/logger";
import React, {type ChangeEvent, useEffect, useRef } from "react";
import { IoCamera } from "react-icons/io5";
import styles from "./NewWorkspaceLogoPicker.module.css";

interface NewWorkspaceLogoPickerProps {
  selectedFile: File | undefined;
  setSelectedFile: React.Dispatch<React.SetStateAction<File | undefined>>;
  selectedFilePreview: string | undefined;
  setSelectedFilePreview: React.Dispatch<React.SetStateAction<string | undefined>>;
}

const logger = Logger("NewWorkspaceLogoPicker");

const NewWorkspaceLogoPicker: React.FC<NewWorkspaceLogoPickerProps> = ({
  selectedFile,
  setSelectedFile,
  selectedFilePreview,
  setSelectedFilePreview,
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
      {selectedFile ? (
        <img src={selectedFilePreview} className={styles.profilePicture} onClick={pickPhoto} />
      ) : (
        <Button className={styles.profilePicture} onClick={pickPhoto}>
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

export default NewWorkspaceLogoPicker;
