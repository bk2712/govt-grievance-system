package com.example.demo.controller;

import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.ProductRequestForStripe;
import com.example.demo.entity.StripeResponse;
import com.example.demo.service.StripePaymentService;
import com.stripe.model.Event;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("api/v1")
public class PaymentController {

    @Autowired
    StripePaymentService stripePaymentService;

    @PostMapping("/checkout")
    public StripeResponse checkout(@RequestBody ProductRequestForStripe productRequestForStripe){
        return stripePaymentService.initiatePayment(productRequestForStripe);
    }

    @PostMapping("/webhook")
    public ResponseEntity<?> postPaymentProcess(@RequestBody String payload,
                                                @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader){
        if (sigHeader == null) {
            System.out.println("⚠️ Stripe-Signature header missing!");
            return ResponseEntity.badRequest().body("Stripe-Signature header missing");
        }
        return stripePaymentService.postPaymentProcess(payload, sigHeader);
    }

    @GetMapping("/{applicationId}/receipt")
    public ResponseEntity<byte[]> downloadOrderReceipt(
            @PathVariable("applicationId") String grievanceId) {

        byte[] pdfBytes = stripePaymentService.generateOrderReceipt(grievanceId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData(
                "attachment",
                "order-receipt-" + grievanceId + ".pdf"
        );

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
