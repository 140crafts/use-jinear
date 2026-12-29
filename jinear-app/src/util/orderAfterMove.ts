export const retrieveOrderAfterMove = (order: number, currentOrderOfMovedItem: number, newOrderOfMovedItem: number) => {
    if (order == currentOrderOfMovedItem) {
        return newOrderOfMovedItem;
    }
    if (order > currentOrderOfMovedItem && order <= newOrderOfMovedItem) {
        return order - 1;
    }
    if (order < currentOrderOfMovedItem && order >= newOrderOfMovedItem) {
        return order + 1;
    }
    return order;
};
