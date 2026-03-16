package com.microtest.PaymentService.controller;

import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.PaymentStatusEvent;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

@WebMvcTest(
        properties = "spring.cloud.config.enabled=false"
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    public void test_findOrderForProductExist_true() throws Exception {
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
    public void test_findOrderForProductExist_false() throws Exception {
        //GIVEN
        String productId = "check1";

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
                .andExpect(MockMvcResultMatchers.content().string("false"));

    }


    @Test
    public void test_getPaymentStatus() throws Exception {
        //GIVEN
        Long orderId = 1L;

        PaymentStatusEvent result = PaymentStatusEvent.builder()
                .OrderId(1L)
                .reason("SUCCESS")
                .build();

        Mockito.when(paymentService.getPaymentStatus(Mockito.anyLong()))
                .thenReturn(result);
        //WHEN /THEN
        mockMvc.perform(MockMvcRequestBuilders
                        .get("/internal/v1/payment/{orderId}/status", orderId)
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
                .andExpect(MockMvcResultMatchers.jsonPath("OrderId").exists());

        Mockito.verify(paymentService, Mockito.timeout(1))
                .getPaymentStatus(Mockito.anyLong());
    }

}
