package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.logistics.client.RentalServiceClient;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.RentalCallbackRequest;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.JobType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Every callback to rental-service goes through here, so failures always become the same clear errors:
 *   rental 400 -> 400 with rental's message, 403 -> 403, 404 -> 404,
 *   anything else (service down, timeout, 5xx) -> 503.
 *
 * The callers run inside a @Transactional method, so any of these errors also ROLLS BACK our own change
 * (for example the driver assignment): logistics and rental never disagree about a delivery.
 */
@Service
public class RentalGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(RentalGateway.class);
    private static final String MESSAGE_FIELD = "message";

    private final RentalServiceClient rentalServiceClient;
    private final ObjectMapper objectMapper;

    public RentalGateway(RentalServiceClient rentalServiceClient, ObjectMapper objectMapper) {
        this.rentalServiceClient = rentalServiceClient;
        this.objectMapper = objectMapper;
    }

    /** A driver was assigned to this job. */
    public void notifyDispatched(LogisticsJob job) {
        try {
            rentalServiceClient.rentalDispatched(job.getRentalId(), callbackBody(job));
        } catch (RuntimeException exception) {
            throw translate(exception, job.getRentalId());
        }
    }

    /** The receiver's OTP was verified: delivery -> rental "delivered", return pickup -> return "arrived". */
    public void notifyHandoverDone(LogisticsJob job) {
        try {
            if (job.getJobType() == JobType.RENTAL_DELIVERY) {
                rentalServiceClient.rentalDelivered(job.getRentalId(), callbackBody(job));
            } else {
                rentalServiceClient.returnArrived(job.getReturnId(), callbackBody(job));
            }
        } catch (RuntimeException exception) {
            throw translate(exception, job.getRentalId());
        }
    }

    private RentalCallbackRequest callbackBody(LogisticsJob job) {
        return new RentalCallbackRequest(job.getReturnId());
    }

    private RuntimeException translate(RuntimeException exception, String rentalId) {
        if (exception instanceof FeignException.NotFound) {
            return new ResourceNotFoundException("Rental", rentalId);
        }
        if (exception instanceof FeignException.Forbidden forbidden) {
            return new ForbiddenException(readMessage(forbidden, forbidden.getMessage()));
        }
        if (exception instanceof FeignException.BadRequest badRequest) {
            return new BusinessException(readMessage(badRequest, badRequest.getMessage()));
        }
        return new ServiceUnavailableException(LogisticsConstants.RENTAL_SERVICE_DOWN_MESSAGE, exception);
    }

    /** rental-service answers errors as ApiErrorResponse JSON; we pass its "message" on to React. */
    private String readMessage(FeignException exception, String fallbackMessage) {
        try {
            JsonNode body = objectMapper.readTree(exception.contentUTF8());
            if (body != null && body.hasNonNull(MESSAGE_FIELD)) {
                return body.get(MESSAGE_FIELD).asText();
            }
        } catch (Exception parseError) {
            LOGGER.warn("Could not read the error message from rental-service: {}", parseError.getMessage());
        }
        return fallbackMessage;
    }
}
