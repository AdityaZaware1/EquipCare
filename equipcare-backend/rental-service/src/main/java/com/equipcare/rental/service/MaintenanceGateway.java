package com.equipcare.rental.service;

import com.equipcare.rental.client.MaintenanceServiceClient;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.PostReturnRequest;
import com.equipcare.rental.dto.PostReturnResult;
import org.springframework.stereotype.Service;

/**
 * Every call to maintenance-service goes through here. If it refuses or is down, the error
 * (400 / 403 / 404 / 503) rolls back the caller's transaction (the receipt is not confirmed).
 */
@Service
public class MaintenanceGateway {

    private final MaintenanceServiceClient maintenanceServiceClient;
    private final RemoteErrorTranslator errorTranslator;

    public MaintenanceGateway(MaintenanceServiceClient maintenanceServiceClient, RemoteErrorTranslator errorTranslator) {
        this.maintenanceServiceClient = maintenanceServiceClient;
        this.errorTranslator = errorTranslator;
    }

    /** Opens (or finds again) the POST_RETURN ticket and sanitization request of a returned device. */
    public PostReturnResult createPostReturnChecks(PostReturnRequest request) {
        try {
            return maintenanceServiceClient.createPostReturnChecks(request);
        } catch (RuntimeException exception) {
            throw errorTranslator.translate(exception, "Asset", request.getAssetId(),
                    RentalConstants.MAINTENANCE_SERVICE_DOWN_MESSAGE);
        }
    }
}
