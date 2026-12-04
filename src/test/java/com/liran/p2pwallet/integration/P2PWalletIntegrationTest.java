package com.liran.p2pwallet.integration;

import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.CreateUserRequest;
import com.liran.p2pwallet.dto.request.CreateWalletRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.request.LoginRequest;
import com.liran.p2pwallet.dto.response.AuthResponse;
import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import java.util.UUID;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
public class P2PWalletIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @BeforeEach
    void cleanDatabase() {
        idempotencyKeyRepository.deleteAll();
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        walletRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void unauthenticatedRequest_ToProtectedEndpoint_IsRejected() throws Exception {
        mockMvc.perform(get("/api/wallets/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullUserJourney_RegisterLoginDepositTransferAndIdorProtection() throws Exception {
        CreateUserRequest aliceRegister = new CreateUserRequest("alice@test.com", "Password123!", "Alice");
        MvcResult aliceRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aliceRegister)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email", is("alice@test.com")))
                .andReturn();

        LoginRequest aliceLogin = new LoginRequest("alice@test.com","Password123!");
        MvcResult aliceLogResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aliceLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email",is("alice@test.com")))
                .andReturn();
        AuthResponse aliceAuth = objectMapper.readValue(
                aliceLogResult.getResponse().getContentAsString(), AuthResponse.class);
        String aliceToken = "Bearer " + aliceAuth.getToken();

        CreateUserRequest bobRegister= new CreateUserRequest("bob@test.com", "Password1234!", "Bob");
        MvcResult bobRegResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bobRegister)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email",is("bob@test.com")))
                .andReturn();
        AuthResponse bobAuth = objectMapper.readValue(
                bobRegResult.getResponse().getContentAsString(), AuthResponse.class);
        String bobToken= "Bearer " + bobAuth.getToken();
        CreateWalletRequest aliceWallet = new CreateWalletRequest(aliceAuth.getUserId(),Currency.ILS);
        MvcResult createAliceWallet = mockMvc.perform(post("/api/wallets")
                        .header("Authorization", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aliceWallet)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency",is("ILS")))
                .andExpect(jsonPath("$.balance",is(0)))
                .andReturn();
        WalletResponse aliceWalletResponse = objectMapper.readValue(
                createAliceWallet.getResponse().getContentAsString(),WalletResponse.class);
        CreateWalletRequest bobWallet = new CreateWalletRequest(bobAuth.getUserId(),Currency.ILS);
        MvcResult createBobWallet = mockMvc.perform(post("/api/wallets")
                        .header("Authorization", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bobWallet)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency",is("ILS")))
                .andExpect(jsonPath("$.balance",is(0)))
                .andReturn();
        WalletResponse bobWalletResponse = objectMapper.readValue(
                createBobWallet.getResponse().getContentAsString(),WalletResponse.class);
        DepositRequest aliceDeposit = new DepositRequest(aliceWalletResponse.getId(), new BigDecimal(1000),Currency.ILS);
       mockMvc.perform(post("/api/transfers/deposit")
                .header("Authorization",aliceToken).header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(aliceDeposit)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetWalletId",is(aliceDeposit.getTargetWalletId().intValue())))
                .andExpect(jsonPath("$.amount",is(1000)))
                .andExpect(jsonPath("$.currency",is("ILS")))
                .andExpect(jsonPath("$.sourceWalletId",is(nullValue())))
                .andExpect(jsonPath("$.status",is("COMPLETED")));

        CreateTransferRequest transferAliceToBob = new CreateTransferRequest(aliceWalletResponse.getId(),bobWalletResponse.getId(),new BigDecimal(500),Currency.ILS);
        mockMvc.perform(post("/api/transfers")
                .header("Authorization",aliceToken).header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(transferAliceToBob)))
                .andExpect(jsonPath("$.sourceWalletId",is(aliceWalletResponse.getId().intValue())))
                .andExpect(jsonPath("$.targetWalletId",is(bobWalletResponse.getId().intValue())))
                .andExpect(jsonPath("$.amount",is(500)))
                .andExpect(jsonPath("$.currency", is("ILS")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status",is("COMPLETED")));

        mockMvc.perform(get("/api/wallets/"+aliceWalletResponse.getId())
                .header("Authorization",aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance",is(500.0)))
                .andExpect(jsonPath("$.id", is(aliceWalletResponse.getId().intValue())))
                .andExpect(jsonPath("$.currency",is("ILS")))
                .andExpect(jsonPath("$.userId",is(aliceAuth.getUserId().intValue())));

        mockMvc.perform(get("/api/wallets/"+bobWalletResponse.getId())
                        .header("Authorization",bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance",is(500.0)))
                .andExpect(jsonPath("$.id", is(bobWalletResponse.getId().intValue())))
                .andExpect(jsonPath("$.currency",is("ILS")))
                .andExpect(jsonPath("$.userId",is(bobAuth.getUserId().intValue())));

        mockMvc.perform(get("/api/wallets/"+aliceWalletResponse.getId())
                .header("Authorization",bobToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/wallets/"+bobWalletResponse.getId())
                        .header("Authorization",aliceToken))
                .andExpect(status().isForbidden());

        CreateTransferRequest aliceToBobFromBob = new CreateTransferRequest(aliceWalletResponse.getId(),bobWalletResponse.getId(),new BigDecimal(100),Currency.ILS);
        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aliceToBobFromBob))
                        .header("Authorization" , bobToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                        .andExpect(status().isForbidden());



    }
}
