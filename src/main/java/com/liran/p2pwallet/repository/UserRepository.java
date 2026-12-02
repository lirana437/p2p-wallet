package com.liran.p2pwallet.repository;

import com.liran.p2pwallet.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;

public interface UserRepository extends JpaRepository<User,Long> {

    public boolean existsByEmail(String email);

    Optional<User> findByEmail(String userEmail);
}
