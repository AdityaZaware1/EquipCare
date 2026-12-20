package com.equipcare.rental.service;

import com.equipcare.rental.client.LogisticsServiceClient;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.LogisticsJobRequest;
import com.equipcare.rental.dto.LogisticsJobSummary;
import org.springframework.stereotype.Service;

/**
 * Every call to logistics-service goes through here. If logistics-service refuses or is down, the error
 * (400 / 403 / 404 / 503) rolls back the caller's transaction: no approval, return or recall without its job.
 */
@Service
public class LogisticsGateway {

    private final LogisticsServiceClient logisticsServiceClient;
    private final RemoteErrorTranslator errorTranslator;

    public LogisticsGateway(LogisticsServiceClient logisticsServiceClient, RemoteErrorTranslator errorTranslator) {
        this.logisticsServiceClient = logisticsServiceClient;
        this.errorTranslator = errorTranslator;
    }

    /** Returns the new job's id. */
    public String createJob(LogisticsJobRequest request) {
        try {
            LogisticsJobSummary job = logisticsServiceClient.createJob(request);
            if (job == null) {
                return null;
            }
            return job.getJobId();
        } catch (RuntimeException exception) {
            throw errorTranslator.translate(exception, "Rental", request.getRentalId(),
                    RentalConstants.LOGISTICS_SERVICE_DOWN_MESSAGE);
        }
    }
}
