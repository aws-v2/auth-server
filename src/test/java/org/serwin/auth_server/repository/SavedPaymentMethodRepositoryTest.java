package org.serwin.auth_server.repository;

import org.junit.jupiter.api.Test;
import org.serwin.auth_server.entities.SavedPaymentMethod;
import org.serwin.auth_server.entities.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class SavedPaymentMethodRepositoryTest {

    @Autowired
    private SavedPaymentMethodRepository paymentMethodRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void createsPaymentMethodsTableAndGeneratesUuidId() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("billing@example.com");
        user.setPassword("hashed-password");
        userRepository.saveAndFlush(user);

        SavedPaymentMethod paymentMethod = new SavedPaymentMethod();
        paymentMethod.setUser(user);
        paymentMethod.setStripePmId("pm_test_123");
        paymentMethod.setBrand("visa");
        paymentMethod.setLast4("4242");
        paymentMethod.setExpMonth(12);
        paymentMethod.setExpYear(2030);

        SavedPaymentMethod saved = paymentMethodRepository.saveAndFlush(paymentMethod);

        assertThat(saved.getId()).isNotNull();
        assertThat(paymentMethodRepository.count()).isEqualTo(1);
    }
}
