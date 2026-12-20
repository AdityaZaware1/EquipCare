package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.DeliveryResponse;
import org.springframework.stereotype.Service;

/**
 * POST /deliveries/{id}/verify-otp, in two steps (port of completeDeliveryWithOtp in shared/rental-ui.js):
 *
 *   1. OtpService checks the OTP in its own small transaction. A wrong OTP is COUNTED and saved,
 *      then we answer 400 "Incorrect OTP (N attempts left)".
 *   2. A right OTP: DeliveryCompletionService finishes the delivery in a second transaction
 *      (stage DELIVERED, job COMPLETED, driver AVAILABLE, rental-service callback).
 *
 * Why not one transaction? A 400 would roll back the wrong-try counter, and the lock could never trigger.
 * This class is deliberately NOT @Transactional.
 */
@Service
public class DeliveryVerificationService {

    private final OtpService otpService;
    private final DeliveryCompletionService completionService;

    public DeliveryVerificationService(OtpService otpService, DeliveryCompletionService completionService) {
        this.otpService = otpService;
        this.completionService = completionService;
    }

    public DeliveryResponse verifyOtp(String deliveryId, String typedOtp) {
        boolean otpIsCorrect = otpService.checkOtpAndCountWrongTries(deliveryId, typedOtp);
        if (!otpIsCorrect) {
            int attemptsLeft = otpService.attemptsLeft(deliveryId);
            throw new BusinessException(String.format(LogisticsConstants.WRONG_OTP_MESSAGE, attemptsLeft));
        }
        return completionService.completeDelivery(deliveryId);
    }
}
