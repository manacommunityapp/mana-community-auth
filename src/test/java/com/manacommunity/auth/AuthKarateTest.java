package com.manacommunity.auth;

import com.intuit.karate.junit5.Karate;
import com.manacommunity.auth.kyc.storage.FileStorageService;
import com.manacommunity.common.email.EmailService;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.security.JwtTokenProvider;
import com.manacommunity.common.transaction.TransactionClient;
import com.manacommunity.common.user.model.AppUser;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.thymeleaf.ITemplateEngine;

import java.time.LocalDate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "app.security.jwt.secret=test-auth-secret-key-0123456789abcdef0123456789abcdef",
        "app.security.jwt.issuer=mana-community",
        "app.cors.allowed-origins=http://localhost:3000",
        "mana.kyc.id-pepper=test-kyc-pepper"
})
class AuthKarateTest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private EmailService emailService;

    @MockitoBean
    private ITemplateEngine templateEngine;

    @MockitoBean
    private FileStorageService fileStorageService;

    @MockitoBean
    private TransactionClient transactionClient;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private EntityManager em;

    @Autowired
    private TransactionTemplate tx;

    @Karate.Test
    Karate authApi() {
        long ts = System.nanoTime() % 1_000_000_000L;
        AppUser[] usersOut = new AppUser[2];
        tx.executeWithoutResult(status -> {
            Community own = Community.builder().type("APARTMENT").active(true).name("Auth Society " + ts).build();
            em.persist(own);
            AppUser resident = AppUser.builder()
                    .email("res_" + ts + "@auth.test").fullName("Auth Resident").role("MEMBER")
                    .phone("924" + (ts % 10000000L)).passwordHash("x").dateOfBirth(LocalDate.of(1992, 1, 1))
                    .gender("OTHER").isActive(true).community(own).build();
            AppUser admin = AppUser.builder()
                    .email("adm_" + ts + "@auth.test").fullName("Auth Admin").role("ADMIN")
                    .phone("824" + (ts % 10000000L)).passwordHash("x").dateOfBirth(LocalDate.of(1990, 1, 1))
                    .gender("OTHER").isActive(true).community(own).build();
            em.persist(resident);
            em.persist(admin);
            em.flush();
            usersOut[0] = resident;
            usersOut[1] = admin;
        });

        System.setProperty("karate.baseUrl", "http://localhost:" + port);
        System.setProperty("karate.residentToken", jwtTokenProvider.generateToken(usersOut[0]));
        System.setProperty("karate.adminToken", jwtTokenProvider.generateToken(usersOut[1]));
        return Karate.run("classpath:karate/auth.feature");
    }
}
