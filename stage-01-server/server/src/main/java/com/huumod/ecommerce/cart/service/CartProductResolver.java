package com.huumod.ecommerce.cart.service;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.entity.ResolvedCartProduct;
import com.huumod.ecommerce.contract.constant.InventoryStatus;
import com.huumod.ecommerce.contract.constant.ProductType;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.inventory.repository.InventoryAccessoryRepository;
import com.huumod.ecommerce.inventory.repository.InventoryPhoneRepository;
import com.huumod.ecommerce.product.entity.AccessoryOption;
import com.huumod.ecommerce.product.entity.PhoneOption;
import com.huumod.ecommerce.product.repository.AccessoryRepository;
import com.huumod.ecommerce.product.repository.PhoneRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CartProductResolver {

    PhoneRepository phoneRepository;
    AccessoryRepository accessoryRepository;
    InventoryPhoneRepository inventoryPhoneRepository;
    InventoryAccessoryRepository inventoryAccessoryRepository;

    public ResolvedCartProduct resolve(AddCartItemRequest request) {
        return switch (request.getProductType()) {
            case PHONE -> resolvePhone(request);
            case ACCESSORY -> resolveAccessory(request);
        };
    }

    private ResolvedCartProduct resolvePhone(AddCartItemRequest request) {
        var phone = phoneRepository.findById(request.getProductId())
                .orElseThrow(() -> new AppException(ErrorCode.PHONE_NOT_FOUND));

        if (!StringUtils.hasText(request.getOptionColor()))
            throw new IllegalArgumentException("Phone color is required");

        PhoneOption option = phone.getOptions().stream()
                .filter(item -> Objects.equals(normalize(item.getType()), normalize(request.getOptionType()))
                        && Objects.equals(normalize(item.getColor()), normalize(request.getOptionColor())))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Phone option not found"));

        var inventory = inventoryPhoneRepository.findByProductId(request.getProductId())
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        validateInventory(inventory.getStatus(), inventory.getAvailableQuantity(), request.getQuantity());

        return ResolvedCartProduct.builder()
                .productType(ProductType.PHONE)
                .productId(phone.getId())
                .productName(phone.getName())
                .productImage(phone.getImages() == null || phone.getImages().isEmpty()
                        ? null : phone.getImages().getFirst())
                .optionType(option.getType())
                .optionColor(option.getColor())
                .optionKey(buildOptionKey(ProductType.PHONE, option.getType(), option.getColor()))
                .unitPrice(option.getPrice())
                .build();
    }

    private ResolvedCartProduct resolveAccessory(AddCartItemRequest request) {
        var accessory = accessoryRepository.findById(request.getProductId())
                .orElseThrow(() -> new AppException(ErrorCode.ACCESSORY_NOT_FOUND));

        AccessoryOption option = accessory.getAccessoryOptions().stream()
                .filter(item -> Objects.equals(normalize(item.getType()), normalize(request.getOptionType())))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Accessory option not found"));

        var inventory = inventoryAccessoryRepository.findByProductId(request.getProductId())
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        validateInventory(inventory.getStatus(), inventory.getAvailableQuantity(), request.getQuantity());

        BigDecimal price;
        try {
            price = new BigDecimal(option.getPrice());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalStateException("Invalid accessory option price");
        }

        return ResolvedCartProduct.builder()
                .productType(ProductType.ACCESSORY)
                .productId(accessory.getId())
                .productName(accessory.getName())
                .productImage(accessory.getImages() == null || accessory.getImages().isEmpty()
                        ? null : accessory.getImages().getFirst())
                .optionType(option.getType())
                .optionColor(null)
                .optionKey(buildOptionKey(ProductType.ACCESSORY, option.getType(), null))
                .unitPrice(price)
                .build();
    }

    private void validateInventory(InventoryStatus status, Integer availableQuantity, Integer requestedQuantity) {
        if (status != InventoryStatus.ACTIVE)
            throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);

        if (availableQuantity == null || availableQuantity < requestedQuantity)
            throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);
    }

    private String buildOptionKey(ProductType productType, String optionType, String optionColor) {
        return productType.name() + ":" + normalize(optionType) + ":"
                + (StringUtils.hasText(optionColor) ? normalize(optionColor) : "");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    public void validateStock(ProductType productType, String productId, Integer quantity) {
        Integer availableQuantity;

        if (productType == ProductType.PHONE) {
            var inventory = inventoryPhoneRepository.findByProductId(productId)
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            if (inventory.getStatus() != InventoryStatus.ACTIVE)
                throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);

            availableQuantity = inventory.getAvailableQuantity();
        } else {
            var inventory = inventoryAccessoryRepository.findByProductId(productId)
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            if (inventory.getStatus() != InventoryStatus.ACTIVE)
                throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);

            availableQuantity = inventory.getAvailableQuantity();
        }

        if (availableQuantity == null || availableQuantity < quantity)
            throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);
    }
}