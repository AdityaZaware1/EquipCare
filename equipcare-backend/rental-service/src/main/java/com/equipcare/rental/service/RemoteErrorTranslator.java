package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Turns a failed Feign call to logistics-service or maintenance-service into the same clear errors:
 *   400 -> 400 with the other service's message, 403 -> 403 (its message), 404 -> 404,
 *   anything else (service down, timeout, 5xx) -> 503 with the given "service down" message.
 * Our callers run inside @Transactional methods, so the error also rolls back our own changes.
 */
@Component
public class RemoteErrorTranslator {

    private static final Logger LOGGER = LoggerFactory.getLogger(RemoteErrorTranslator.class);
    private static final String MESSAGE_FIELD = "message";

    private final ObjectMapper objectMapper;

    public RemoteErrorTranslator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RuntimeException translate(RuntimeException exception, String resourceName, String resourceId,
                                      String serviceDownMessage) {
        if (exception instanceof FeignException.NotFound) {
            return new ResourceNotFoundException(resourceName, resourceId);
        }
        if (exception instanceof FeignException.Forbidden forbidden) {
            return new ForbiddenException(readMessage(forbidden, forbidden.getMessage()));
        }
        if (exception instanceof FeignException.BadRequest badRequest) {
            return new BusinessException(readMessage(badRequest, badRequest.getMessage()));
        }
        return new ServiceUnavailableException(serviceDownMessage, exception);
    }

    /** Our services answer errors as ApiErrorResponse JSON; we pass its "message" on to React. */
    private String readMessage(FeignException exception, String fallbackMessage) {
        try {
            JsonNode body = objectMapper.readTree(exception.contentUTF8());
            if (body != null && body.hasNonNull(MESSAGE_FIELD)) {
                return body.get(MESSAGE_FIELD).asText();
            }
        } catch (Exception parseError) {
            LOGGER.warn("Could not read the error message of another service: {}", parseError.getMessage());
        }
        return fallbackMessage;
    }
}
