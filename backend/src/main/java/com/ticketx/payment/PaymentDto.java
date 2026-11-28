package com.ticketx.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public class PaymentDto {

    // ── Requests ──────────────────────────────────────────────────────────────

    /** User calls this after confirming booking to get a Razorpay order. */
    public record InitiatePaymentRequest(
            @NotNull Long bookingId
    ) {}

    /** User sends this after Razorpay JS SDK completes on the frontend. */
    public record VerifyPaymentRequest(
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature
    ) {}

    // ── Responses ─────────────────────────────────────────────────────────────

    /** Returned to frontend so it can open the Razorpay checkout. */
    public record PaymentOrderResponse(
            String razorpayOrderId,
            BigDecimal amount,          // INR
            String currency,            // "INR"
            String razorpayKeyId,       // public key — safe to send to client
            Long bookingId
    ) {}

    public record PaymentStatusResponse(
            Long    paymentId,
            Long    bookingId,
            String  razorpayOrderId,
            String  razorpayPaymentId,
            BigDecimal amount,
            String  status,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
