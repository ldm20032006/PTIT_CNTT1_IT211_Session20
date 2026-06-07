package com.example.demo.jws_session20_bai3.repository;

import com.example.demo.jws_session20_bai3.entity.PurchaseOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    @Query("""
            select distinct orderEntity
            from PurchaseOrder orderEntity
            left join fetch orderEntity.items item
            left join fetch item.product
            where orderEntity.user.id = :userId
            """)
    List<PurchaseOrder> findAllByUserIdWithItems(@Param("userId") Long userId);
}
