package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItem;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceSource;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.ApplyPromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.CreatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.InvoiceDiscountDto;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.PromotionDto;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.UpdatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;
import vn.edu.hust.nhom6.gym.feature.promotion.repository.PromotionRepository;
import vn.edu.hust.nhom6.gym.feature.promotion.service.InvoicePromotionService;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionCodes;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionScope;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionService;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionUsageService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/** Kiểm thử đơn vị cho PromotionCodes, PromotionScope, PromotionUsageService, PromotionService và InvoicePromotionService. */
class PromotionServiceUnitTest {

    PromotionRepository promotions;
    StaffService staffService;
    BranchLookupService branchLookup;
    AuditLogService auditLogs;
    InvoiceService invoiceService;
    VnTime vnTime;
    PromotionScope scope;
    PromotionUsageService usageService;
    PromotionService promotionService;
    InvoicePromotionService invoicePromotionService;
    Validator validator;

    @BeforeEach
    void setUp() {
        promotions = mock(PromotionRepository.class);
        staffService = mock(StaffService.class);
        branchLookup = mock(BranchLookupService.class);
        auditLogs = mock(AuditLogService.class);
        invoiceService = mock(InvoiceService.class);
        vnTime = new VnTime(new MutableClock(Instant.parse("2026-12-05T03:00:00Z")));
        scope = new PromotionScope(staffService, branchLookup);
        usageService = new PromotionUsageService(promotions);
        promotionService = new PromotionService(promotions, scope, branchLookup, auditLogs, vnTime);
        invoicePromotionService = new InvoicePromotionService(invoiceService, promotions, usageService, auditLogs, vnTime);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("PromotionCodes: chuẩn hóa trim+uppercase và chặn mã sai định dạng 400")
    void promotionCodeNormalization() {
        assertThat(PromotionCodes.normalizeAndValidate(" he-2026 ")).isEqualTo("HE-2026");
        assertThatThrownBy(() -> PromotionCodes.normalizeAndValidate("AB")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> PromotionCodes.normalizeAndValidate("HE 2026")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> PromotionCodes.normalizeAndValidate("GIẢM")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> PromotionCodes.normalizeAndValidate("A".repeat(51))).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    @DisplayName("PromotionService: tạo mã ghi audit CREATE; sửa kiểm version/usedCount/endAt; quản lý sửa mã toàn chuỗi -> 403")
    void createUpdateAndScopeGuards() {
        when(staffService.requireBranchId(10L)).thenReturn(1L);
        when(branchLookup.listAll()).thenReturn(List.of(new BranchOptionRow(1L, "CN01", "Bách Khoa", "ACTIVE")));
        when(promotions.existsByCode("HE2026")).thenReturn(false);
        when(promotions.saveAndFlush(any(Promotion.class))).thenAnswer(inv -> {
            Promotion p = inv.getArgument(0);
            if (p.getId() == null) {
                ReflectionTestUtils.setField(p, "id", 7L);
                ReflectionTestUtils.setField(p, "version", 0);
            }
            return p;
        });

        CurrentUser manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);
        PromotionDto created = promotionService.create(manager, new CreatePromotionRequest(
            "he2026", PromotionType.PERCENT, 10, 150_000, 500_000,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 100, 2L));

        assertThat(created.code()).isEqualTo("HE2026");
        assertThat(created.branchId()).isEqualTo(1L);
        verify(auditLogs).record(eq(AuditLogService.CREATE), eq("promotions"), eq(7L), eq(1L), isNull(), any(Map.class));

        // Quản lý sửa mã toàn chuỗi -> 403
        Promotion chainPromo = Promotion.create(null, "ALL1", PromotionType.FIXED, 50_000, null, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 10);
        ReflectionTestUtils.setField(chainPromo, "id", 9L);
        ReflectionTestUtils.setField(chainPromo, "version", 1);
        when(promotions.findById(9L)).thenReturn(Optional.of(chainPromo));

        assertThatThrownBy(() -> promotionService.update(manager, 9L, new UpdatePromotionRequest(
            PromotionType.FIXED, 50_000, null, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 20, 1)))
            .isInstanceOf(ForbiddenException.class);

        // Chủ chuỗi gửi sai version -> 409
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThatThrownBy(() -> promotionService.update(owner, 9L, new UpdatePromotionRequest(
            PromotionType.FIXED, 50_000, null, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 20, 0)))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("InvoicePromotionService & PromotionUsageService: áp/gỡ mã, trả lượt không âm và bỏ qua trường discount lạ")
    void applyRemoveAndReleaseUsage() {
        CurrentUser receptionist = new CurrentUser(20L, UserRole.RECEPTIONIST);
        InvoiceItem item = InvoiceItem.forProduct(1L, "Whey", 2_000_000, 1);
        ReflectionTestUtils.setField(item, "id", 101L);
        Invoice invoice = Invoice.pendingWithItems("HD000088", 1L, null, 20L, InvoiceSource.COUNTER, List.of(item));
        ReflectionTestUtils.setField(invoice, "id", 88L);

        Promotion promo = Promotion.create(1L, "HE2026", PromotionType.PERCENT, 10, 150_000, 500_000,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 100);
        ReflectionTestUtils.setField(promo, "id", 7L);

        when(invoiceService.getInScope(88L, receptionist)).thenReturn(invoice);
        when(promotions.findByCodeForUpdate("HE2026")).thenReturn(Optional.of(promo));
        when(promotions.findByIdForUpdate(7L)).thenReturn(Optional.of(promo));
        when(invoiceService.saveDiscount(invoice)).thenReturn(invoice);
        when(promotions.saveAndFlush(promo)).thenReturn(promo);

        InvoiceDiscountDto applied = invoicePromotionService.apply(receptionist, 88L, " he2026 ");
        assertThat(applied.discount()).isEqualTo(150_000);
        assertThat(applied.total()).isEqualTo(1_850_000);
        assertThat(promo.getUsedCount()).isEqualTo(1);

        org.mockito.Mockito.clearInvocations(invoiceService, promotions);
        InvoiceDiscountDto removed = invoicePromotionService.remove(receptionist, 88L);
        assertThat(removed.discount()).isZero();
        assertThat(removed.total()).isEqualTo(2_000_000);
        assertThat(promo.getUsedCount()).isZero();

        // Kiểm tra thứ tự khóa invoices -> promotions và chỉ khóa promotions đúng 1 lần trong remove()
        var order = inOrder(invoiceService, promotions);
        order.verify(invoiceService).saveDiscount(invoice);
        order.verify(promotions, times(1)).findByIdForUpdate(7L);
        order.verify(promotions, times(1)).saveAndFlush(promo);

        // release lần nữa không giảm xuống số âm
        usageService.release(7L);
        assertThat(promo.getUsedCount()).isZero();

        // JSON ApplyPromotionRequest bỏ qua discount/total gửi kèm (S7)
        ApplyPromotionRequest parsed = JsonMapper.builder().build().readValue(
            """
            {"code":"HE2026","discount":2000000,"total":0}""", ApplyPromotionRequest.class);
        assertThat(parsed.code()).isEqualTo("HE2026");
        assertThat(validator.validate(parsed)).isEmpty();
    }

    @Test
    @DisplayName("InvoicePromotionService: hóa đơn dưới minAmount trả đúng câu tiếng Việt định dạng dấu chấm hàng nghìn")
    void minAmountErrorMessageFormattedInVietnamese() {
        CurrentUser receptionist = new CurrentUser(20L, UserRole.RECEPTIONIST);
        InvoiceItem item = InvoiceItem.forProduct(1L, "Nước", 499_999, 1);
        ReflectionTestUtils.setField(item, "id", 102L);
        Invoice invoice = Invoice.pendingWithItems("HD000089", 1L, null, 20L, InvoiceSource.COUNTER, List.of(item));
        ReflectionTestUtils.setField(invoice, "id", 89L);

        Promotion promo = Promotion.create(1L, "MIN500", PromotionType.FIXED, 50_000, null, 500_000,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), null);
        ReflectionTestUtils.setField(promo, "id", 8L);

        when(invoiceService.getInScope(89L, receptionist)).thenReturn(invoice);
        when(promotions.findByCodeForUpdate("MIN500")).thenReturn(Optional.of(promo));

        assertThatThrownBy(() -> invoicePromotionService.apply(receptionist, 89L, "MIN500"))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Hóa đơn chưa đạt giá trị tối thiểu 500.000 đ để dùng mã này.");
    }

    @Test
    @DisplayName("PromotionScope: chủ chuỗi tạo mã trên chi nhánh INACTIVE hoặc không tồn tại đều bị chặn 422")
    void ownerCannotCreatePromotionOnInactiveBranch() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        when(branchLookup.isActive(1L)).thenReturn(true);
        when(branchLookup.isActive(2L)).thenReturn(false);

        assertThat(scope.branchForCreate(owner, 1L)).isEqualTo(1L);
        assertThat(scope.branchForCreate(owner, null)).isNull();
        assertThatThrownBy(() -> scope.branchForCreate(owner, 2L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Chi nhánh không tồn tại trên hệ thống.");
    }
}
