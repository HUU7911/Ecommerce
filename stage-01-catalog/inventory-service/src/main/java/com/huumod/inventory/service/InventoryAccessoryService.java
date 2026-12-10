package com.huumod.inventory.service;

import com.huumod.contract.PageResponse;
import com.huumod.contract.constant.InventoryStatus;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.inventory.dto.request.*;
import com.huumod.inventory.dto.response.InventoryAccessoryResponse;
import com.huumod.inventory.entity.InventoryAccessory;
import com.huumod.inventory.mapper.InventoryAccessoryMapper;
import com.huumod.inventory.repository.InventoryAccessoryRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryAccessoryService {

    InventoryAccessoryRepository inventoryAccessoryRepository;
    InventoryAccessoryMapper mapper;

    // CREATE INVENTORY
    @Transactional
    public InventoryAccessoryResponse create(InventoryAccessoryRequest request) {

        if (inventoryAccessoryRepository.existsByProductId(request.getProductId())) {
            throw new AppException(ErrorCode.INVENTORY_EXSITED);
        }

        var inventory = InventoryAccessory.builder()
                .productId(request.getProductId())
                .quantity(0)
                .reservedQuantity(0)
                .lowStockThreshold(
                        Objects.isNull(request.getLowStockThreshold())
                                ? 5
                                : request.getLowStockThreshold()
                )
                .status(InventoryStatus.ACTIVE)
                .build();

        return mapper.toResponse(inventoryAccessoryRepository.save(inventory));
    }

    // GET INVENTORY BY ID
    @Transactional(readOnly = true)
    public InventoryAccessoryResponse getById(String id) {

        var inventory = inventoryAccessoryRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        return mapper.toResponse(inventory);
    }

    // GET INVENTORY BY PRODUCT ID
    @Transactional(readOnly = true)
    public InventoryAccessoryResponse getByProductId(String productId) {

        var inventory = inventoryAccessoryRepository.findByProductId(productId).orElseThrow(
                () -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        return mapper.toResponse(inventory);
    }

    // GET ALL INVENTORY
    @Transactional(readOnly = true)
    public PageResponse<InventoryAccessoryResponse> getAll(int page, int size, InventoryStatus status) {

        validatePagination(page, size);

        Sort sort = Sort.by("updatedAt").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        var pageData = Objects.isNull(status)
                ? inventoryAccessoryRepository.findAll(pageable)
                : inventoryAccessoryRepository.findAllByStatus(status, pageable);

        return toPageResponse(page, pageData);
    }

    // STOCK IN
    @Transactional
    public InventoryAccessoryResponse stockIn(String productId, StockInRequest request) {

        if (request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Stock-in quantity must be greater than zero");
        }

        var inventory = inventoryAccessoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (inventory.getStatus() != InventoryStatus.ACTIVE) {
            throw new IllegalStateException("Inventory is not active");
        }

        inventory.setQuantity(Math.addExact(inventory.getQuantity(), request.getQuantity()));

        return mapper.toResponse(inventoryAccessoryRepository.save(inventory));
    }

    // STOCK ADJUSTMENT
    @Transactional
    public InventoryAccessoryResponse adjust(String productId, StockAdjustmentRequest request) {
        var inventory = inventoryAccessoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (request.getActualQuantity() < 0) {
            throw new IllegalArgumentException("Actual quantity cannot be negative");
        }

        if (request.getActualQuantity() < inventory.getReservedQuantity()) {
            throw new IllegalArgumentException("Actual quantity cannot be less than reserved quantity");
        }

        inventory.setQuantity(request.getActualQuantity());

        return mapper.toResponse(inventoryAccessoryRepository.save(inventory));
    }

    // DEACTIVATE INVENTORY
    @Transactional
    public void deactivate(String productId) {

        var inventory = inventoryAccessoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (inventory.getReservedQuantity() > 0) {
            throw new IllegalStateException("Cannot deactivate inventory with active reservations");
        }

        inventory.setStatus(InventoryStatus.INACTIVE);

        inventoryAccessoryRepository.save(inventory);
    }

    // GET LOW STOCK INVENTORY
    @Transactional(readOnly = true)
    public PageResponse<InventoryAccessoryResponse> getLowStock(int page, int size, InventoryStatus status) {

        validatePagination(page, size);

        Sort sort = Sort.by("updatedAt").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        InventoryStatus effectiveStatus = Objects.isNull(status)
                ? InventoryStatus.ACTIVE
                : status;

        var pageData = inventoryAccessoryRepository.findLowStock(effectiveStatus, pageable);

        return toPageResponse(page, pageData);
    }

    // GET OUT OF STOCK INVENTORY
    @Transactional(readOnly = true)
    public PageResponse<InventoryAccessoryResponse> getOutOfStock(int page, int size, InventoryStatus status) {
        validatePagination(page, size);

        Sort sort = Sort.by("updatedAt").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        InventoryStatus effectiveStatus = Objects.isNull(status)
                ? InventoryStatus.ACTIVE
                : status;

        var pageData = inventoryAccessoryRepository.findOutOfStock(effectiveStatus, pageable);

        return toPageResponse(page, pageData);
    }

    // PAGINATION VALIDATION
    private void validatePagination(int page, int size) {

        if (page < 1) {
            throw new IllegalArgumentException(
                    "Page must be greater than or equal to 1"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }
    }

    // CONVERT PAGE RESPONSE
    private PageResponse<InventoryAccessoryResponse> toPageResponse(
            int page,
            org.springframework.data.domain.Page<InventoryAccessory> pageData
    ) {

        return PageResponse.<InventoryAccessoryResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPages(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.getContent()
                        .stream()
                        .map(mapper::toResponse)
                        .toList()
                ).build();
    }
}
