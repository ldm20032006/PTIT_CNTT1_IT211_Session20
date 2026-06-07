package com.example.demo.jws_session20_bai1.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.jws_session20_bai1.entity.Employee;
import com.example.demo.jws_session20_bai1.entity.Token;
import com.example.demo.jws_session20_bai1.security.TokenType;

public interface TokenRepository extends JpaRepository<Token, Long> {

    Optional<Token> findByTokenValueAndTokenType(String tokenValue, TokenType tokenType);

    List<Token> findAllByEmployeeAndRevokedFalseAndExpiredFalse(Employee employee);
}
