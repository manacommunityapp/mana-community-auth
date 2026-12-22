package com.manacommunity.auth.kyc.storage;

public record StoredFileDto(
        Long id,
        String url,
        String originalName,
        String contentType,
        Long sizeBytes
) {}
