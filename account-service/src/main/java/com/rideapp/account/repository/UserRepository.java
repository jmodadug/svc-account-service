package com.rideapp.account.repository;

import com.rideapp.account.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByPhone(String phone);

    @Query("select count(u) > 0 from User u where lower(u.email) = lower(?1) and u.id <> ?2")
    boolean emailTakenByOther(String email, UUID userId);
}
