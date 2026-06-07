package com.example.demo.jws_session20_bai2.dto;

import com.example.demo.jws_session20_bai2.entity.Artwork;

public record ArtworkDTO(
        Long id,
        String title,
        String description,
        boolean published,
        Long ownerId,
        String ownerUsername
) {

    public static ArtworkDTO from(Artwork artwork) {
        return new ArtworkDTO(
                artwork.getId(),
                artwork.getTitle(),
                artwork.getDescription(),
                artwork.isPublished(),
                artwork.getOwner().getId(),
                artwork.getOwner().getUsername()
        );
    }
}
