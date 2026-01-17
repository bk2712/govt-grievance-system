package com.example.demo.service;

import net.sf.jasperreports.engine.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderReceiptServiceImpl {

    @Autowired
    private DataSource dataSource;

    public byte[] generateOrderReceipt(UUID orderId) {
        Connection connection = null;

        try {
            ClassPathResource resource =
                    new ClassPathResource("reports/orderReceipt.jrxml");
            InputStream headerImage = getClass().getResourceAsStream("/static/receipt_header.png");
            InputStream jrxmlInputStream = resource.getInputStream();

            JasperReport jasperReport =
                    JasperCompileManager.compileReport(jrxmlInputStream);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("ORDER_ID", orderId);
            parameters.put("HEADER_IMAGE", headerImage);

            connection = dataSource.getConnection();

            JasperPrint jasperPrint =
                    JasperFillManager.fillReport(
                            jasperReport,
                            parameters,
                            connection
                    );

            return JasperExportManager.exportReportToPdf(jasperPrint);

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate order receipt", e);
        } finally {
            try {
                if (connection != null) connection.close();
            } catch (Exception ignored) {
            }
        }
    }
}
