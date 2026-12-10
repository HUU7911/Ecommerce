package com.huumod.inventory.service;

import com.huumod.contract.PageResponse;
import com.huumod.contract.constant.InventoryStatus;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.inventory.dto.request.*;
import com.huumod.inventory.dto.response.InventoryPhoneResponse;
import com.huumod.inventory.entity.InventoryPhone;
import com.huumod.inventory.mapper.InventoryPhoneMapper;
import com.huumod.inventory.repository.InventoryPhoneRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InventoryPhoneService {

    InventoryPhoneRepository inventoryPhoneRepository;
    InventoryPhoneMapper mapper;

    @Transactional
    public InventoryPhoneResponse create(InventoryPhoneRequest request) {
        if (inventoryPhoneRepository.existsByProductId(request.getProductId()))
            throw new AppException(ErrorCode.INVENTORY_EXSITED);

        var inventory = InventoryPhone.builder()
                .productId(request.getProductId())
                .quantity(0)
                .reservedQuantity(0)
                .lowStockThreshold(request.getLowStockThreshold() == null ? 5 : request.getLowStockThreshold())
                .status(InventoryStatus.ACTIVE)
                .build();

        return mapper.toResponse(inventoryPhoneRepository.save(inventory));
    }

    @Transactional(readOnly = true)
    public InventoryPhoneResponse getById(String id) {
        var inventory = inventoryPhoneRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        return mapper.toResponse(inventory);
    }

    @Transactional(readOnly = true)
    public InventoryPhoneResponse getByProductId(String productId) {
        var inventory = inventoryPhoneRepository.findByProductId(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        return mapper.toResponse(inventory);
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryPhoneResponse> getAll(int page, int size, InventoryStatus status) {
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("updatedAt").descending());
        var pageData = status == null
                ? inventoryPhoneRepository.findAll(pageable)
                : inventoryPhoneRepository.findAllByStatus(status, pageable);

        return buildPageResponse(page, pageData);
    }

    @Transactional
    public InventoryPhoneResponse stockIn(String productId, StockInRequest request) {
        if (request.getQuantity() <= 0)
            throw new IllegalArgumentException("Stock-in quantity must be greater than zero");

        var inventory = inventoryPhoneRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (inventory.getStatus() != InventoryStatus.ACTIVE)
            throw new IllegalStateException("Inventory is inactive");

        inventory.setQuantity(Math.addExact(inventory.getQuantity(), request.getQuantity()));

        return mapper.toResponse(inventoryPhoneRepository.save(inventory));
    }

    @Transactional
    public InventoryPhoneResponse adjust(String productId, StockAdjustmentRequest request) {
        if (request.getActualQuantity() < 0)
            throw new IllegalArgumentException("Actual quantity cannot be negative");

        var inventory = inventoryPhoneRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (request.getActualQuantity() < inventory.getReservedQuantity())
            throw new IllegalArgumentException("Actual quantity cannot be less than reserved quantity");

        inventory.setQuantity(request.getActualQuantity());

        return mapper.toResponse(inventoryPhoneRepository.save(inventory));
    }

    @Transactional
    public void deactivate(String productId) {
        var inventory = inventoryPhoneRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        if (inventory.getReservedQuantity() > 0)
            throw new IllegalStateException("Cannot deactivate inventory with active reservations");

        inventory.setStatus(InventoryStatus.INACTIVE);
        inventoryPhoneRepository.save(inventory);
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryPhoneResponse> getLowStock(int page, int size) {
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("updatedAt").descending());
        var pageData = inventoryPhoneRepository.findLowStock(InventoryStatus.ACTIVE, pageable);

        return buildPageResponse(page, pageData);
    }

    private void validatePagination(int page, int size) {
        if (page < 1 || size < 1 || size > 100)
            throw new IllegalArgumentException("Invalid pagination parameters");
    }

    private PageResponse<InventoryPhoneResponse> buildPageResponse(int page, org.springframework.data.domain.Page<InventoryPhone> pageData) {
        return PageResponse.<InventoryPhoneResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPages(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.getContent().stream().map(mapper::toResponse).toList())
                .build();
    }
}
