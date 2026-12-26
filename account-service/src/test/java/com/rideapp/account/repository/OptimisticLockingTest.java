package com.rideapp.account.repository;

import com.rideapp.account.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Two people edit the same row: the second save, based on an old copy, must fail, not overwrite. */
@SpringBootTest
class OptimisticLockingTest {

    @Autowired
    UserRepository userRepository;

    @Test
    void staleSaveIsRefused() {
        String phone = "+1479" + ThreadLocalRandom.current().nextInt(1000000, 9999999);
        User saved = userRepository.save(User.builder().phone(phone).build());
        assertThat(saved.getVersion()).isZero();

        User first = userRepository.findById(saved.getId()).orElseThrow();
        User second = userRepository.findById(saved.getId()).orElseThrow();

        first.setFirstName("Ana");
        userRepository.save(first);                 // version 0 -> 1

        second.setFirstName("Bea");                 // still thinks version is 0
        assertThatThrownBy(() -> userRepository.save(second))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(userRepository.findById(saved.getId()).orElseThrow().getFirstName()).isEqualTo("Ana");
    }
}
