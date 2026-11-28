package com.ticketx.payment;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.ticketx.booking.Booking;
import com.ticketx.booking.BookingRepository;
import com.ticketx.payment.PaymentDto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final BookingRepository bookingRepo;

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    // ── Step 1: Create Razorpay order ─────────────────────────────────────────

    @Transactional
    public PaymentOrderResponse initiatePayment(Long bookingId, Long userId) {
        ensureRazorpayConfigured();
        Booking booking = bookingRepo.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Only CONFIRMED bookings can be paid. Current status: " + booking.getStatus());
        }

        // Idempotent — return existing order if already created
        return paymentRepo.findByBookingId(bookingId)
                .filter(p -> p.getStatus() == Payment.PaymentStatus.CREATED)
                .map(p -> new PaymentOrderResponse(
                        p.getRazorpayOrderId(), p.getAmount(), "INR", keyId, bookingId))
                .orElseGet(() -> createNewOrder(booking));
    }

    private void ensureRazorpayConfigured() {
        boolean invalidKey = keyId == null || keyId.isBlank()
                || keyId.contains("placeholder") || keyId.contains("replace_me");
        boolean invalidSecret = keySecret == null || keySecret.isBlank()
                || keySecret.contains("placeholder") || keySecret.contains("replace_with");
        if (invalidKey || invalidSecret) {
            throw new PaymentConfigurationException(
                    "Razorpay is not configured. Add your Razorpay Test Key ID and Key Secret to the project .env file, then restart the backend.");
        }
    }

    private PaymentOrderResponse createNewOrder(Booking booking) {
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            // Razorpay expects amount in paise (₹1 = 100 paise)
            int amountPaise = booking.getTotalAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .intValue();

            JSONObject options = new JSONObject();
            options.put("amount",   amountPaise);
            options.put("currency", "INR");
            options.put("receipt", "txn_" + booking.getId());
            options.put("payment_capture", 1); // auto-capture

            Order order = client.orders.create(options);
            String razorpayOrderId = order.get("id");

            Payment payment = Payment.builder()
                    .booking(booking)
                    .razorpayOrderId(razorpayOrderId)
                    .amount(booking.getTotalAmount())
                    .status(Payment.PaymentStatus.CREATED)
                    .build();
            paymentRepo.save(payment);

            log.info("Created Razorpay order {} for booking {}", razorpayOrderId, booking.getId());
            return new PaymentOrderResponse(razorpayOrderId, booking.getTotalAmount(),
                    "INR", keyId, booking.getId());

        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw new RuntimeException("Payment gateway error. Please try again.", e);
        }
    }

    // ── Step 2: Webhook — Razorpay calls this after payment ───────────────────

    /**
     * Razorpay sends a POST to /api/v1/payments/webhook with the raw body
     * and an X-Razorpay-Signature header.
     * We verify HMAC-SHA256 before trusting the payload.
     */
    @Transactional
    public void handleWebhook(String rawBody, String razorpaySignature) {
        // Verify signature
        if (!isSignatureValid(rawBody, razorpaySignature)) {
            log.warn("Invalid Razorpay webhook signature — ignoring");
            throw new SecurityException("Invalid webhook signature");
        }

        JSONObject payload = new JSONObject(rawBody);
        String event = payload.optString("event");

        if ("payment.captured".equals(event)) {
            JSONObject paymentEntity = payload
                    .getJSONObject("payload")
                    .getJSONObject("payment")
                    .getJSONObject("entity");

            String razorpayOrderId   = paymentEntity.getString("order_id");
            String razorpayPaymentId = paymentEntity.getString("id");

            paymentRepo.findByRazorpayOrderId(razorpayOrderId).ifPresentOrElse(payment -> {
                payment.setStatus(Payment.PaymentStatus.SUCCESS);
                payment.setRazorpayPaymentId(razorpayPaymentId);
                payment.setRazorpaySignature(razorpaySignature);
                paymentRepo.save(payment);

                // Mark booking as PAID
                Booking booking = payment.getBooking();
                booking.setStatus(Booking.BookingStatus.PAID);
                bookingRepo.save(booking);

                log.info("Payment {} captured for booking {}", razorpayPaymentId, booking.getId());

            }, () -> log.warn("No payment record found for Razorpay order {}", razorpayOrderId));

        } else if ("payment.failed".equals(event)) {
            JSONObject paymentEntity = payload
                    .getJSONObject("payload")
                    .getJSONObject("payment")
                    .getJSONObject("entity");

            String razorpayOrderId = paymentEntity.getString("order_id");

            paymentRepo.findByRazorpayOrderId(razorpayOrderId).ifPresent(payment -> {
                payment.setStatus(Payment.PaymentStatus.FAILED);
                paymentRepo.save(payment);
                log.info("Payment failed for Razorpay order {}", razorpayOrderId);
            });
        }
    }

    // ── Step 3: Client-side verify (frontend calls after Razorpay JS success) ─

    @Transactional
    public PaymentStatusResponse verifyAndConfirm(VerifyPaymentRequest req, Long userId) {
        Payment payment = paymentRepo.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        if (!payment.getBooking().getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Payment does not belong to this user");
        }

        // Build the message Razorpay signed: orderId + "|" + paymentId
        String message = req.razorpayOrderId() + "|" + req.razorpayPaymentId();
        if (!isHmacValid(message, req.razorpaySignature())) {
            throw new SecurityException("Invalid payment signature");
        }

        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setRazorpayPaymentId(req.razorpayPaymentId());
        payment.setRazorpaySignature(req.razorpaySignature());
        paymentRepo.save(payment);

        Booking booking = payment.getBooking();
        booking.setStatus(Booking.BookingStatus.PAID);
        bookingRepo.save(booking);

        return toStatus(payment);
    }

    // ── Status ────────────────────────────────────────────────────────────────

    public PaymentStatusResponse getStatus(Long bookingId, Long userId) {
        Booking booking = bookingRepo.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        Payment payment = paymentRepo.findByBookingId(booking.getId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for booking"));
        return toStatus(payment);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Webhook signature: HMAC-SHA256 of rawBody using the webhook secret.
     * (Razorpay uses the webhook secret, not the API key secret, for webhooks.)
     */
    private boolean isSignatureValid(String rawBody, String signature) {
        return isHmacValid(rawBody, signature);
    }

    private boolean isHmacValid(String data, String expectedHex) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String computed = bytesToHex(hash);
            return computed.equalsIgnoreCase(expectedHex);
        } catch (Exception e) {
            log.error("HMAC computation failed", e);
            return false;
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private PaymentStatusResponse toStatus(Payment p) {
        return new PaymentStatusResponse(
                p.getId(), p.getBooking().getId(),
                p.getRazorpayOrderId(), p.getRazorpayPaymentId(),
                p.getAmount(), p.getStatus().name(),
                p.getCreatedAt(), p.getUpdatedAt());
    }
}
