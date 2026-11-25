package com.manacommunity.auth.kyc.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;

@Service
@ConditionalOnMissingBean(FileStorageService.class)
public class DefaultFileStorageService implements FileStorageService {
    @Override
    public StoredFileDto store(MultipartFile file, Long uploadedByUserId) {
        String filename = file != null ? file.getOriginalFilename() : "document";
        String dummyUrl = "/api/files/kyc/" + UUID.randomUUID() + "/" + filename;
        return new StoredFileDto(1L, dummyUrl, filename, file != null ? file.getContentType() : "application/octet-stream", file != null ? file.getSize() : 0L);
    }

    @Override
    public StoredFileDto store(MultipartFile file, Long uploadedByUserId, String customPath) {
        return store(file, uploadedByUserId);
    }

    @Override
    public void delete(Long fileId) {
    }

    @Override
    public boolean isS3() {
        return false;
    }
}
