package com.papermarket.repository;

import com.papermarket.entity.Badge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BadgeRepository extends JpaRepository<Badge, UUID> {
    Optional<Badge> findByCode(String code);

    List<Badge> findAllByOrderByCodeAsc();
}
