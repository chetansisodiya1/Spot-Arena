package com.papermarket.repository;

import com.papermarket.entity.Friendship;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendshipRepository extends JpaRepository<Friendship, UUID> {
    @EntityGraph(attributePaths = {"requester", "addressee"})
    @Query("select f from Friendship f where f.requester.id = :userId or f.addressee.id = :userId order by f.createdAt desc")
    List<Friendship> findForUser(@Param("userId") UUID userId);

    Optional<Friendship> findByIdAndRequester_IdOrIdAndAddressee_Id(
            UUID id1, UUID requesterId, UUID id2, UUID addresseeId);

    @EntityGraph(attributePaths = {"requester", "addressee"})
    @Query("select f from Friendship f where (f.requester.id = :a and f.addressee.id = :b) or (f.requester.id = :b and f.addressee.id = :a)")
    Optional<Friendship> findBetween(@Param("a") UUID a, @Param("b") UUID b);

    @EntityGraph(attributePaths = {"requester", "addressee"})
    Optional<Friendship> findById(UUID id);

    void deleteByRequester_IdOrAddressee_Id(UUID requesterId, UUID addresseeId);
}
