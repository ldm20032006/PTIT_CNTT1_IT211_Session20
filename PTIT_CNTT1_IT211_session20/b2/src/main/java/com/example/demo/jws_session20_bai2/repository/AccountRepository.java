package com.example.demo.jws_session20_bai2.repository;

import com.example.demo.jws_session20_bai2.entity.Account;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUsername(String username);
}
