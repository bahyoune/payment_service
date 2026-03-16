package com.microtest.PaymentService.integration;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.repository.PaymentRepository;
import com.microtest.PaymentService.support.TestEventFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;

@SpringBootTest(
        properties = "spring.cloud.config.enabled=false"
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    public void test_role_user_status_401() throws Exception {
        //GIVEN
        String productId = "check";

        //WHEN /THEN
        mockMvc.perform(MockMvcRequestBuilders
                        .get("/internal/v1/payment/{productId}/availability", productId)
                        .contentType(MediaType.APPLICATION_JSON)

                )
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());

    }

    @Test
    public void test_role_user_status_403() throws Exception {
        //GIVEN
        String productId = "check";

        //WHEN /THEN
        mockMvc.perform(MockMvcRequestBuilders
                        .get("/internal/v1/payment/{productId}/availability", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .jwt(jwt -> jwt
                                        .claim("role", "ADMIN")
                                        .subject("tester")
                                )
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                        )
                )
                .andExpect(MockMvcResultMatchers.status().isForbidden());

    }

    @Test
    public void test_role_user_status_200() throws Exception {
        //GIVEN
        String productId = "check";

        //WHEN /THEN
        mockMvc.perform(MockMvcRequestBuilders
                        .get("/internal/v1/payment/{productId}/availability", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .jwt(jwt -> jwt
                                        .claim("role", "USER")
                                        .subject("tester")
                                )
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                        )
                )
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.content().string("true"));

    }

    @Test
    public void test_getPaymentStatus() throws Exception {
        //GIVEN
        Payment saved = TestEventFactory.payment_create();
        paymentRepository.save(saved);

        Long orderId = 1L;

        //WHEN /THEN
        mockMvc.perform(MockMvcRequestBuilders
                        .get("/internal/v1/payment/{orderId}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .jwt(jwt -> jwt
                                        .claim("roles", List.of("USER"))
                                        .subject("tester")
                                )
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                        )
                )
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("OrderId").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("reason").value("SUCCESS"));

    }


}
