package vn.edu.hust.nhom6.gym.feature.sales.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.feature.sales.dto.CreateProductRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.ProductDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.UpdateProductRequest;
import vn.edu.hust.nhom6.gym.feature.sales.service.ProductService;

/** API quản lý danh mục sản phẩm dùng chung toàn chuỗi (F12, UC-F12.1). */
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "F12 – Sản phẩm và kho")
@Validated
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi tạo sản phẩm mới (UC-F12.1)")
    @ApiResponse(responseCode = "201", description = "Đã tạo sản phẩm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu hoặc mã sản phẩm không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "409", description = "Mã sản phẩm đã tồn tại")
    @ApiResponse(responseCode = "422", description = "Giá bán ngoài khoảng 0–100.000.000")
    public ResponseEntity<ProductDto> create(@Valid @RequestBody CreateProductRequest request) {
        ProductDto created = productService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/products/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi sửa thông tin sản phẩm (UC-F12.1)")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật sản phẩm")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @ApiResponse(responseCode = "422", description = "Giá bán ngoài khoảng 0–100.000.000")
    public ProductDto update(
            @PathVariable @Positive(message = "Mã sản phẩm phải lớn hơn 0.") Long id,
            @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi ngừng bán sản phẩm (UC-F12.1)")
    @ApiResponse(responseCode = "200", description = "Đã ngừng bán sản phẩm")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @ApiResponse(responseCode = "422", description = "Sản phẩm đã ở trạng thái này")
    public ProductDto deactivate(@PathVariable @Positive(message = "Mã sản phẩm phải lớn hơn 0.") Long id) {
        return productService.deactivate(id);
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi mở bán lại sản phẩm (UC-F12.1)")
    @ApiResponse(responseCode = "200", description = "Đã mở bán sản phẩm")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm")
    @ApiResponse(responseCode = "422", description = "Sản phẩm đã ở trạng thái này")
    public ProductDto activate(@PathVariable @Positive(message = "Mã sản phẩm phải lớn hơn 0.") Long id) {
        return productService.activate(id);
    }
}
