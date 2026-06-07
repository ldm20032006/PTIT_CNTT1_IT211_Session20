package com.example.demo.jws_session20_bai2.config;

import com.example.demo.jws_session20_bai2.entity.Account;
import com.example.demo.jws_session20_bai2.entity.Artwork;
import com.example.demo.jws_session20_bai2.entity.Role;
import com.example.demo.jws_session20_bai2.repository.AccountRepository;
import com.example.demo.jws_session20_bai2.repository.ArtworkRepository;
import com.example.demo.jws_session20_bai2.repository.RoleRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    public ApplicationRunner seedGalleryData(
            RoleRepository roleRepository,
            AccountRepository accountRepository,
            ArtworkRepository artworkRepository,
            PasswordEncoder passwordEncoder
    ) {
        return arguments -> {
            Role adminRole = roleRepository.findByRoleName("ROLE_ADMIN")
                    .orElseGet(() -> roleRepository.save(new Role("ROLE_ADMIN")));
            Role artistRole = roleRepository.findByRoleName("ROLE_ARTIST")
                    .orElseGet(() -> roleRepository.save(new Role("ROLE_ARTIST")));

            Account admin = accountRepository.findByUsername("admin")
                    .orElseGet(() -> {
                        Account account = new Account("admin", passwordEncoder.encode("admin123"), true);
                        account.addRole(adminRole);
                        return accountRepository.save(account);
                    });
            Account alice = accountRepository.findByUsername("alice")
                    .orElseGet(() -> {
                        Account account = new Account("alice", passwordEncoder.encode("artist123"), true);
                        account.addRole(artistRole);
                        return accountRepository.save(account);
                    });
            Account bob = accountRepository.findByUsername("bob")
                    .orElseGet(() -> {
                        Account account = new Account("bob", passwordEncoder.encode("artist123"), true);
                        account.addRole(artistRole);
                        return accountRepository.save(account);
                    });

            if (artworkRepository.count() == 0) {
                artworkRepository.save(new Artwork(
                        "Morning Gallery",
                        "Public watercolor by Alice",
                        true,
                        alice
                ));
                artworkRepository.save(new Artwork(
                        "Private Sketchbook",
                        "Unpublished study owned by Alice",
                        false,
                        alice
                ));
                artworkRepository.save(new Artwork(
                        "Open Marble",
                        "Public sculpture by Bob",
                        true,
                        bob
                ));
                artworkRepository.save(new Artwork(
                        "Closed Installation",
                        "Unpublished installation owned by Bob",
                        false,
                        bob
                ));
                artworkRepository.save(new Artwork(
                        "Curator Draft",
                        "Unpublished admin catalog note",
                        false,
                        admin
                ));
            }
        };
    }
}
