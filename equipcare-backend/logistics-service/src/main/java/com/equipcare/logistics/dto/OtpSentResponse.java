package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Answer of POST /api/logistics/deliveries/{deliveryId}/resend-otp. Only the time, never the OTP. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpSentResponse {

    private LocalDateTime sentAt;
}
