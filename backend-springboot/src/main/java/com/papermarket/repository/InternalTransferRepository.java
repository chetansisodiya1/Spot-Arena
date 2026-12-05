package com.papermarket.repository;

import com.papermarket.entity.InternalTransfer;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface InternalTransferRepository extends JpaRepository<InternalTransfer, UUID> {
    @EntityGraph(attributePaths = {"asset", "sender", "recipient"})
    @Query("select t from InternalTransfer t where t.sender.id = :userId or t.recipient.id = :userId order by t.createdAt desc")
    List<InternalTransfer> findForUser(@Param("userId") UUID userId);
}
