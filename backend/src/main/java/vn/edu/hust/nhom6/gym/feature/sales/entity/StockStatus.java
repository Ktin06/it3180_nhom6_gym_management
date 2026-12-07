package vn.edu.hust.nhom6.gym.feature.sales.entity;

/** Tình trạng tồn kho tính lúc xem (BR-F12-07). */
public enum StockStatus {
    OK,
    LOW,
    OUT;

    public static StockStatus of(int quantity, int minQuantity) {
        if (quantity == 0) {
            return OUT;
        }
        if (quantity < minQuantity) {
            return LOW;
        }
        return OK;
    }
}
