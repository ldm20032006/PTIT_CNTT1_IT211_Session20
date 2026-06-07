package com.example.demo.jws_session20_bai2.repository;

import com.example.demo.jws_session20_bai2.entity.Account;
import com.example.demo.jws_session20_bai2.entity.TokenSession;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenSessionRepository extends JpaRepository<TokenSession, Long> {

    Optional<TokenSession> findByRefreshTokenValue(String refreshTokenValue);

    List<TokenSession> findByAccount(Account account);
}
