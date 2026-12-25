package com.spendy.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Query("select u from User u where lower(u.email) = lower(?1)")
    Optional<User> findByEmailLower(String email);

    @Query("select count(u) > 0 from User u where lower(u.email) = lower(?1)")
    boolean existsByEmailLower(String email);

    /** Member search for group creation: name or email contains the query, excluding the caller. */
    @Query("""
        select u from User u
        where u.id <> :excludeId
          and (lower(u.email) like concat('%', :q, '%')
               or lower(u.displayName) like concat('%', :q, '%'))
        order by u.displayName asc
        """)
    List<User> searchUsers(@Param("q") String q, @Param("excludeId") UUID excludeId);
}
