package com.example.demo.controller;

import com.example.demo.dao.TransactionRepo;
import com.example.demo.entity.ProductRequestForStripe;
import com.example.demo.entity.StripeResponse;
import com.example.demo.service.StripePaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "payment", description = "Stripe checkout + webhook + PDF receipt")
public class PaymentController {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentController.class);

    private final StripePaymentService stripePaymentService;
    private final TransactionRepo transactionRepo;

    public PaymentController(StripePaymentService stripePaymentService, TransactionRepo transactionRepo) {
        this.stripePaymentService = stripePaymentService;
        this.transactionRepo = transactionRepo;
    }

    @Operation(summary = "Payment status for a grievance — used by the UI to pick Pay-now vs Download-receipt")
    @SecurityRequirement(name = "bearer-jwt")
    @GetMapping("/grievance/{grievanceId}/payment-status")
    public Map<String, Object> paymentStatus(@PathVariable("grievanceId") String grievanceId) {
        boolean paid = transactionRepo.existsByApplicationId(UUID.fromString(grievanceId));
        return Map.of("paid", paid, "grievanceId", grievanceId);
    }

    @Operation(summary = "Create a Stripe checkout session for the given grievance")
    @SecurityRequirement(name = "bearer-jwt")
    @PostMapping("/checkout")
    public StripeResponse checkout(@RequestBody ProductRequestForStripe productRequestForStripe) {
        return stripePaymentService.initiatePayment(productRequestForStripe);
    }

    @Operation(summary = "Stripe webhook — signed by Stripe, do NOT send Bearer token")
    @PostMapping("/webhook")
    public ResponseEntity<?> postPaymentProcess(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader) {
        if (sigHeader == null) {
            LOG.warn("Stripe webhook received without Stripe-Signature header");
            return ResponseEntity.badRequest().body("Stripe-Signature header missing");
        }
        return stripePaymentService.postPaymentProcess(payload, sigHeader);
    }

    @Operation(summary = "Download PDF receipt (JasperReports) for a paid grievance")
    @SecurityRequirement(name = "bearer-jwt")
    @GetMapping("/{applicationId}/receipt")
    public ResponseEntity<byte[]> downloadOrderReceipt(@PathVariable("applicationId") String grievanceId) {
        byte[] pdfBytes = stripePaymentService.generateOrderReceipt(grievanceId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "receipt-" + grievanceId + ".pdf");
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
