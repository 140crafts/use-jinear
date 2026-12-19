import React, {useEffect} from "react";
import {useAppDispatch, useTypedSelector} from "@/store";
import {selectCurrentAccount} from "@/slice/accountSlice";
import {popPasswordChangeModal} from "@/slice/modalSlice";

interface ForcePasswordChangeCheckerProps {

}

const ForcePasswordChangeChecker: React.FC<ForcePasswordChangeCheckerProps> = ({}) => {
    const dispatch = useAppDispatch();
    const currentAccount = useTypedSelector(selectCurrentAccount);
    const passwordChangeRequired = currentAccount?.passwordChangeRequired;

    useEffect(() => {
        passwordChangeRequired && dispatch(popPasswordChangeModal({forced: true, visible: true}));
    }, [passwordChangeRequired, dispatch]);

    return null;
};

export default ForcePasswordChangeChecker;