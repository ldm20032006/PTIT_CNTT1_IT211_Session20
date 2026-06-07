package com.example.demo.jws_session20_bai2.service;

import com.example.demo.jws_session20_bai2.dto.ArtworkDTO;
import com.example.demo.jws_session20_bai2.entity.Account;
import com.example.demo.jws_session20_bai2.entity.Artwork;
import com.example.demo.jws_session20_bai2.repository.AccountRepository;
import com.example.demo.jws_session20_bai2.repository.ArtworkRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArtworkService {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_ARTIST = "ROLE_ARTIST";

    private final ArtworkRepository artworkRepository;
    private final AccountRepository accountRepository;

    public ArtworkService(ArtworkRepository artworkRepository, AccountRepository accountRepository) {
        this.artworkRepository = artworkRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public List<ArtworkDTO> getVisibleArtworks() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Authentication is required");
        }

        Account currentAccount = accountRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Invalid account"));
        Set<String> authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        boolean admin = authorities.stream().anyMatch(ROLE_ADMIN::equals);
        boolean artist = authorities.stream().anyMatch(ROLE_ARTIST::equals);

        return artworkRepository.findAll()
                .stream()
                .filter(artwork -> canViewArtwork(artwork, currentAccount, admin, artist))
                .map(ArtworkDTO::from)
                .toList();
    }

    private boolean canViewArtwork(Artwork artwork, Account currentAccount, boolean admin, boolean artist) {
        if (admin) {
            return true;
        }

        return artist && (artwork.isPublished() || artwork.getOwner().getId().equals(currentAccount.getId()));
    }
}
