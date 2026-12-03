package vn.edu.hust.nhom6.gym.feature.invoice.dto;

import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItemType;

/**
 * Dòng nội bộ, tuyệt đối không bind từ HTTP request. F12 đọc tên/giá từ products và kiểm trạng thái
 * sản phẩm trước khi gọi product(); F15 tính phí từ system_configs trước khi gọi transferFee().
 * PACKAGE luôn có quantity = 1 vì một dòng tương ứng một membership; giá được InvoiceService đọc lại.
 */
public record InvoiceLineDraft(InvoiceItemType type, Long packageId, Long productId,
        String description, Integer unitPrice, int quantity) {
    public InvoiceLineDraft {
        if (type == null || quantity <= 0) {
            throw new BusinessRuleException("Loại dòng và số lượng hóa đơn không hợp lệ.");
        }
        boolean valid = switch (type) {
            case PACKAGE -> packageId != null && packageId > 0 && productId == null
                && quantity == 1 && description == null && unitPrice == null;
            case PRODUCT -> productId != null && productId > 0 && packageId == null;
            case TRANSFER_FEE -> packageId == null && productId == null && quantity == 1;
        };
        if (!valid || (type != InvoiceItemType.PACKAGE && (description == null || description.isBlank()
                || description.length() > 255 || unitPrice == null || unitPrice < 0))) {
            throw new BusinessRuleException("Tham chiếu, mô tả hoặc giá dòng hóa đơn không hợp lệ.");
        }
    }

    public static InvoiceLineDraft packageLine(Long packageId) {
        return new InvoiceLineDraft(InvoiceItemType.PACKAGE, packageId, null, null, null, 1);
    }

    public static InvoiceLineDraft product(Long productId, String description, int unitPrice, int quantity) {
        return new InvoiceLineDraft(InvoiceItemType.PRODUCT, null, productId, description, unitPrice, quantity);
    }

    public static InvoiceLineDraft transferFee(String description, int serverCalculatedFee) {
        return new InvoiceLineDraft(InvoiceItemType.TRANSFER_FEE, null, null, description, serverCalculatedFee, 1);
    }
}
