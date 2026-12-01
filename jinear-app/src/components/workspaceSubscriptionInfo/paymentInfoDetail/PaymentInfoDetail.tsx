import Button from "@/components/button";
import type { SubscriptionPaymentInfoDto } from "@/model/be/jinear-core";
import { format } from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React, { useMemo } from "react";
import styles from "./PaymentInfoDetail.module.css";

interface PaymentInfoDetailProps {
  subscriptionPaymentInfo: SubscriptionPaymentInfoDto;
}

const PaymentInfoDetail: React.FC<PaymentInfoDetailProps> = ({ subscriptionPaymentInfo }) => {
  const { t } = useTranslation();

  const formattedDate = useMemo(() => {
    const eventTime = subscriptionPaymentInfo.parsedEventTime;
    try {
      return format(new Date(eventTime), t("dateFormat"));
    } catch (error) {
      console.error(error);
    }
    return "";
  }, [subscriptionPaymentInfo]);

  return (
    <div className={styles.container}>
      <div>{formattedDate}</div>
      <div className={styles.priceInfo}>{`${subscriptionPaymentInfo.saleGross} ${subscriptionPaymentInfo.currency}`}</div>
      <Button className={styles.receiptButton} href={subscriptionPaymentInfo.receiptUrl} target="_blank">
        {t("subscriptionReceiptUrlButtonLabel")}
      </Button>
    </div>
  );
};

export default PaymentInfoDetail;
