package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;

/**
 * Small shared checks "is this rental / return in the status this step needs?".
 * A wrong status always gives the same 400 message, for example
 * "Rental RNT-000001 is AWAITING_DISPATCH, so it cannot be extended".
 */
public final class RentalStateChecks {

    private RentalStateChecks() {
    }

    /** @param action what the caller wants to do, used in the message ("extended", "recalled" ...) */
    public static void checkRentalStatus(Rental rental, RentalStatus expectedStatus, String action) {
        if (rental.getStatus() != expectedStatus) {
            throw new BusinessException(String.format(RentalConstants.RENTAL_WRONG_STATUS_MESSAGE,
                    rental.getRentalId(), rental.getStatus(), action));
        }
    }

    public static void checkReturnStatus(ReturnRequest returnRequest, ReturnStatus expectedStatus, String action) {
        if (returnRequest.getStatus() != expectedStatus) {
            throw new BusinessException(String.format(RentalConstants.RETURN_WRONG_STATUS_MESSAGE,
                    returnRequest.getReturnId(), returnRequest.getStatus(), action));
        }
    }
}
