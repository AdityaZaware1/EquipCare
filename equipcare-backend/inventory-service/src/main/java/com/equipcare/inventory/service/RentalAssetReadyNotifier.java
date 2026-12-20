package com.equipcare.inventory.service;

import com.equipcare.inventory.client.RentalServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Phase 6 "asset ready again" hook: tells rental-service that a RENTAL_POOL asset became AVAILABLE, so a
 * return waiting for its maintenance + sanitization checks can be finished automatically.
 *
 * Why AFTER_COMMIT? rental-service reads the asset back from us to check it. Before our commit it would
 * still see the old status. Why fire-and-forget? The readiness update is already saved and correct;
 * if rental-service is down we only log a warning (the Hospital Manager has a "Complete return" button).
 */
@Component
public class RentalAssetReadyNotifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(RentalAssetReadyNotifier.class);

    private final RentalServiceClient rentalServiceClient;

    public RentalAssetReadyNotifier(RentalServiceClient rentalServiceClient) {
        this.rentalServiceClient = rentalServiceClient;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRentalAssetReady(RentalAssetReadyEvent event) {
        try {
            rentalServiceClient.notifyAssetReady(event.assetId());
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not tell rental-service that {} is ready again: {}", event.assetId(),
                    exception.getMessage());
        }
    }
}
