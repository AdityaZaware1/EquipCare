package com.equipcare.inventory.enums;

/** Which pool an asset belongs to. Decides who may use it (own hospital only, shared between hospitals, or rented out). */
public enum PoolType {
    FIXED_RESERVE,
    INTERNAL_SHARING,
    RENTAL_POOL
}
