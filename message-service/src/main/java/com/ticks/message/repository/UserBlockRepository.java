package com.ticks.message.repository;

import com.ticks.message.entity.UserBlockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserBlockRepository extends JpaRepository<UserBlockEntity, UUID> {

    boolean existsByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

    List<UserBlockEntity> findByBlockerId(UUID blockerId);

    void deleteByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN TRUE ELSE FALSE END
        FROM UserBlockEntity b
        WHERE (b.blockerId = :userA AND b.blockedId = :userB)
           OR (b.blockerId = :userB AND b.blockedId = :userA)
        """)
    boolean existsBlockBetween(@Param("userA") UUID userA, @Param("userB") UUID userB);
}
