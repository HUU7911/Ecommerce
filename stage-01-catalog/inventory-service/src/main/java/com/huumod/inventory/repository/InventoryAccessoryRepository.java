package com.huumod.inventory.repository;

import com.huumod.contract.constant.InventoryStatus;
import com.huumod.inventory.entity.InventoryAccessory;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryAccessoryRepository extends JpaRepository<InventoryAccessory, String> {

    boolean existsByProductId(String productId);

    Optional<InventoryAccessory> findByProductId(String productId);

    // Khóa bản ghi khi cập nhật tồn kho
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT i
        FROM InventoryAccessory i
        WHERE i.productId = :productId
    """)
    Optional<InventoryAccessory> findByProductIdForUpdate(@Param("productId") String productId);

    // Tìm kiếm theo trạng thái
    Page<InventoryAccessory> findAllByStatus(InventoryStatus status, Pageable pageable);

    // Danh sách sản phẩm tồn kho thấp
    @Query("""
        SELECT i
        FROM InventoryAccessory i
        WHERE i.status = :status
        AND (i.quantity - i.reservedQuantity) <= i.lowStockThreshold
    """)
    Page<InventoryAccessory> findLowStock(@Param("status") InventoryStatus status, Pageable pageable);
    // Danh sách sản phẩm hết hàng
    @Query("""
        SELECT i
        FROM InventoryAccessory i
        WHERE i.status = :status
        AND i.quantity = i.reservedQuantity
    """)
    Page<InventoryAccessory> findOutOfStock(@Param("status") InventoryStatus status, Pageable pageable);
}
