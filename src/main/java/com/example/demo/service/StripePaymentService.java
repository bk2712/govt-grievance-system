package com.example.demo.service;

import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.ProductRequestForStripe;
import com.example.demo.entity.StripeResponse;
import org.springframework.http.ResponseEntity;

public interface StripePaymentService {
    StripeResponse initiatePayment(ProductRequestForStripe productRequestForStripe);

    ResponseEntity<?> postPaymentProcess(String payload, String sigHeader);

    byte[] generateOrderReceipt(String grievanceId);
}
