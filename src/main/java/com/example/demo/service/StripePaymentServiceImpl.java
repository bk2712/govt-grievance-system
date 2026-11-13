package com.example.demo.service;

import com.example.demo.config.properties.FrontendProperties;
import com.example.demo.config.properties.StripeProperties;
import com.example.demo.dao.GrievanceDetailsRepo;
import com.example.demo.dao.TransactionRepo;
import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.ProductRequestForStripe;
import com.example.demo.entity.StripeResponse;
import com.example.demo.entity.Transactions;
import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.PaymentMethod;
import com.example.demo.entity.enums.TransactionStatus;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class StripePaymentServiceImpl implements StripePaymentService {

    private final StripeProperties stripeProps;
    private final FrontendProperties frontendProps;
    private final GrievanceDetailsRepo grievanceDetailsRepo;
    private final TransactionRepo transactionRepo;
    private final OrderReceiptServiceImpl orderReceiptService;

    public StripePaymentServiceImpl(StripeProperties stripeProps,
                                    FrontendProperties frontendProps,
                                    GrievanceDetailsRepo grievanceDetailsRepo,
                                    TransactionRepo transactionRepo,
                                    OrderReceiptServiceImpl orderReceiptService) {
        this.stripeProps = stripeProps;
        this.frontendProps = frontendProps;
        this.grievanceDetailsRepo = grievanceDetailsRepo;
        this.transactionRepo = transactionRepo;
        this.orderReceiptService = orderReceiptService;
    }

    private static final Logger LOG = LoggerFactory.getLogger(StripePaymentServiceImpl.class);

    @Override
    public StripeResponse initiatePayment(ProductRequestForStripe productRequestForStripe) {
        Stripe.apiKey = stripeProps.secretKey();
        SessionCreateParams.LineItem.PriceData.ProductData productName = SessionCreateParams.LineItem.PriceData.ProductData.builder()
                .setName("Submit Grievance Form")
                .build();

        // WHY: 10000 paise = ₹100 (~$1.20). Stripe rejects anything below 50¢ USD equivalent,
        // and ₹10 (previous value, 1000 paise) converted to only ~$0.11 → "amount_too_small".
        SessionCreateParams.LineItem.PriceData productPrice = SessionCreateParams.LineItem.PriceData.builder()
                .setCurrency(stripeProps.currency())
                .setUnitAmount(10000L)
                .setProductData(productName)
                .build();

        SessionCreateParams.LineItem lineItem = SessionCreateParams.LineItem.builder()
                .setQuantity(1L)
                .setPriceData(productPrice)
                .build();

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(frontendProps.baseUrl() + "/payment/success?gid=" + productRequestForStripe.getGrievanceId())
                .setCancelUrl(frontendProps.baseUrl() + "/payment/cancel?gid=" + productRequestForStripe.getGrievanceId())
                .putMetadata("grievanceId", productRequestForStripe.getGrievanceId())
                .addLineItem(lineItem)
                .build();

        Session session= null;
        try{
            session = Session.create(params);
        } catch (StripeException e) {
            throw new RuntimeException(e);
        }
        StripeResponse stripeResponse= new StripeResponse();
        stripeResponse.setStatus("SUCCESS");
        stripeResponse.setMessage("Payment Session Created");
        stripeResponse.setSessionId(session.getId());
        stripeResponse.setSessionUrl(session.getUrl());
        LOG.info("Update status of transactions and all....   {}", productRequestForStripe.getGrievanceId());
        postPaymentSteps(productRequestForStripe.getGrievanceId(), 10000.0);
        return stripeResponse;
    }

    @Override
    @Transactional
    public ResponseEntity<?> postPaymentProcess(String payload, String sigHeader) {
        Event event;

        try {
            event = Webhook.constructEvent(payload, sigHeader, stripeProps.webhookSecret());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Invalid signature");
        }
        if ("checkout.session.completed".equals(event.getType())) {
            Session session = (Session) event.getDataObjectDeserializer()
                    .getObject()
                    .orElse(null);
            if (session != null) {
                String grievanceId = session.getMetadata().get("grievanceId");
                String sessionId = session.getId();
                LOG.info("Updating status of application: {}", grievanceId);

                //
//                grievanceDetailsRepo.updateApplicationStatus(UUID.fromString(grievanceId), "SUBMITTED");
            }
        }
        return ResponseEntity.ok("Status updated!");
    }

    public void postPaymentSteps(String grievanceId, Double amount){

        // insert entry in transaction table

        LOG.info("Goldy has updated the status of transaction:::");
        Transactions transactions= new Transactions();
        transactions.setStatus(TransactionStatus.COMPLETED);
        transactions.setAmount(amount);
        transactions.setTotalAmount(1000);
        GrievanceDetails gd= new GrievanceDetails();
        gd.setId(UUID.fromString(grievanceId));
        transactions.setApplicationId(gd);
        transactions.setOrderNo(generateOrderNo());
        transactions.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        transactions.setPaymentMethod(PaymentMethod.CARD);
        LOG.info("Transaction id: {}, order no: {}", transactions.getId(), transactions.getOrderNo());
        transactionRepo.save(transactions);

        // update application status
        grievanceDetailsRepo.updateApplicationStatus(UUID.fromString(grievanceId), ApplicationStatus.SUBMITTED);

    }

    private String generateOrderNo() {
        String timePart = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyMMddss"));
        return "GD_" + timePart;
    }

    @Override
    public byte[] generateOrderReceipt(String grievanceId){
        UUID transactionId= transactionRepo.getIdByApplicationId(UUID.fromString(grievanceId));
       return orderReceiptService.generateOrderReceipt(transactionId);
    }
}
