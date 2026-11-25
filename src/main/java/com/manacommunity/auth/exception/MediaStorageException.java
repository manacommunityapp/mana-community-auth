package com.manacommunity.auth.exception;

import com.manacommunity.common.exception.ManaCommunityException;
import org.springframework.http.HttpStatus;

public class MediaStorageException extends ManaCommunityException {
    public MediaStorageException(String message) {
        super(message, HttpStatus.BAD_GATEWAY, "MEDIA_STORAGE_ERROR");
    }

    public MediaStorageException(String message, Throwable cause) {
        super(message, HttpStatus.BAD_GATEWAY, "MEDIA_STORAGE_ERROR", cause);
    }
}
