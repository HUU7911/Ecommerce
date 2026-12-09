package com.huumod.product.service;

import com.huumod.contract.PageResponse;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.file.service.FileService;
import com.huumod.inventory.dto.request.InventoryAccessoryRequest;
import com.huumod.inventory.service.InventoryAccessoryService;
import com.huumod.product.dto.request.AccessoryRequest;
import com.huumod.product.dto.request.AccessoryUpdateRequest;
import com.huumod.product.dto.response.AccessoryResponse;
import com.huumod.product.entity.Category;
import com.huumod.product.mapper.AccessoryMapper;
import com.huumod.product.repository.AccessoryRepository;
import com.huumod.product.repository.CategoryRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AccessoryService {

    FileService fileService;
    AccessoryMapper accessoryMapper;
    CategoryRepository categoryRepository;
    AccessoryRepository accessoryRepository;
    InventoryAccessoryService inventoryAccessoryService;

    public AccessoryResponse createAccessory(AccessoryRequest request, MultipartFile file)
            throws Exception {
        if (accessoryRepository.existsByName(request.getName()))
            throw new AppException(ErrorCode.ACCESSORY_EXISTED);

        var accessory = accessoryMapper.toAccessory(request);
        Set<Category> categories = new HashSet<>(
                categoryRepository.findAllById(request.getCategories()));
        accessory.setCategories(categories);

        var images = fileService.uploadFile(file);
        accessory.setImages(List.of(images.getUrl()));

        accessory = accessoryRepository.save(accessory);

        inventoryAccessoryService.create(InventoryAccessoryRequest.builder()
                .productId(accessory.getId())
                .lowStockThreshold(5)
                .build());

        return accessoryMapper.toAccessoryResponse(accessory);
    }

    public AccessoryResponse updateAccessory(String id, AccessoryUpdateRequest request, MultipartFile file) throws Exception {
        var accessory = accessoryRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.ACCESSORY_NOT_FOUND)
        );

        accessoryMapper.updateAccessory(accessory, request);
        Set<Category> categories = new HashSet<>(
                categoryRepository.findAllById(request.getCategories()));
        accessory.setCategories(categories);

        var images = fileService.uploadFile(file);
        accessory.setImages(List.of(images.getUrl()));

        accessory = accessoryRepository.save(accessory);

        return accessoryMapper.toAccessoryResponse(accessory);
    }

    public PageResponse<AccessoryResponse> getAll(int page, int size) {

        Sort sort = Sort.by("createdAt").descending();
        Pageable pageable = PageRequest.of(page-1, size, sort);
        var pageData = accessoryRepository.findAll(pageable);

        return PageResponse.<AccessoryResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPages(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.stream()
                        .map(accessoryMapper::toAccessoryResponse)
                        .toList()
                )
                .build();
    }

    public void deleteAccessory(String id) {
        accessoryRepository.deleteById(id);
    }
}
