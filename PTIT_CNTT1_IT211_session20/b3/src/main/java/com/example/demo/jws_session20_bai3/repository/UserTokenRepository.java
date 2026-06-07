package com.example.demo.jws_session20_bai3.repository;

import com.example.demo.jws_session20_bai3.entity.UserToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    @Query("""
            select token
            from UserToken token
            join fetch token.user
            where token.refreshToken = :refreshToken
              and token.revoked = false
              and token.expired = false
            """)
    Optional<UserToken> findActiveByRefreshTokenWithUser(@Param("refreshToken") String refreshToken);

    @Query("""
            select token
            from UserToken token
            join fetch token.user
            where token.id = :tokenId
              and token.user.id = :userId
              and token.revoked = false
              and token.expired = false
            """)
    Optional<UserToken> findActiveByIdAndUserIdWithUser(
            @Param("tokenId") Long tokenId,
            @Param("userId") Long userId
    );

    List<UserToken> findByUser_IdAndRevokedFalseAndExpiredFalse(Long userId);
}
