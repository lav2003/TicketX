package com.ticketx.payment;

import com.ticketx.payment.PaymentDto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Payment endpoints.
 *
 * POST /api/v1/payments/initiate          → create Razorpay order (needs JWT)
 * POST /api/v1/payments/verify            → verify after Razorpay JS callback (needs JWT)
 * GET  /api/v1/payments/status/{bookingId}→ check payment status (needs JWT)
 * POST /api/v1/payments/webhook           → Razorpay server callback (NO auth — Razorpay calls this)
 */
@Tag(name = "Payments", description = "Razorpay payment integration")
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;
    private final com.ticketx.repository.UserRepository userRepo;

    @PostMapping("/initiate")
    public PaymentOrderResponse initiate(
            @RequestBody @Valid InitiatePaymentRequest req,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.initiatePayment(req.bookingId(), userId(principal));
    }

    @PostMapping("/verify")
    public PaymentStatusResponse verify(
            @RequestBody @Valid VerifyPaymentRequest req,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.verifyAndConfirm(req, userId(principal));
    }

    @GetMapping("/status/{bookingId}")
    public PaymentStatusResponse status(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.getStatus(bookingId, userId(principal));
    }

    /**
     * Razorpay webhook — must be PUBLIC (no JWT).
     * We verify the HMAC-SHA256 signature inside PaymentService instead.
     * SecurityConfig adds /api/v1/payments/webhook to the permitAll list.
     */
    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.OK)
    public void webhook(
            @RequestBody String rawBody,
            @RequestHeader("X-Razorpay-Signature") String signature
    ) {
        service.handleWebhook(rawBody, signature);
    }

    private Long userId(UserDetails principal) {
        return userRepo.findByEmail(principal.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
    }
}
