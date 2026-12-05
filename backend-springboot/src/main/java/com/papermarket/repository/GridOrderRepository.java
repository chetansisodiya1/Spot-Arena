package com.papermarket.repository;

import com.papermarket.entity.GridOrder;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GridOrderRepository extends JpaRepository<GridOrder, UUID> {
    List<GridOrder> findByBot_IdAndStatus(UUID botId, String status);
}
