package com.equipcare.rental.enums;

/** Why a rented device comes back. AUTO_DUE_DATE is used by the Phase 7 scheduler. */
public enum ReturnType {
    CUSTOMER_REQUEST,
    HOSPITAL_RECALL,
    AUTO_DUE_DATE
}
