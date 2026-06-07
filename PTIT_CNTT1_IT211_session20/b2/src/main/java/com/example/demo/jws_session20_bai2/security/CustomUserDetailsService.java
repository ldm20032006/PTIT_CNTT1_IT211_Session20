package com.example.demo.jws_session20_bai2.security;

import com.example.demo.jws_session20_bai2.entity.Role;
import com.example.demo.jws_session20_bai2.repository.AccountRepository;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AccountRepository accountRepository;

    public CustomUserDetailsService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return accountRepository.findByUsername(username)
                .map(account -> {
                    List<GrantedAuthority> authorities = account.getRoles()
                            .stream()
                            .map(Role::getRoleName)
                            .map(roleName -> (GrantedAuthority) new SimpleGrantedAuthority(roleName))
                            .toList();

                    return User.builder()
                            .username(account.getUsername())
                            .password(account.getPassword())
                            .disabled(!account.isActive())
                            .authorities(authorities)
                            .build();
                })
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }
}
