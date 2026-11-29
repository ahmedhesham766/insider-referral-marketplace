package com.insider.referral.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByGoogleSub(String googleSub);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    boolean existsByLinkedinUrl(String linkedinUrl);
    boolean existsByRole(Role role);

    @Query("""
           select u from User u
           where (:role is null or u.role = :role)
             and (:status is null or u.status = :status)
             and (:q is null or lower(u.email) like lower(concat('%', cast(:q as string), '%'))
                  or u.phone like concat('%', cast(:q as string), '%')
                  or lower(u.linkedinUrl) like lower(concat('%', cast(:q as string), '%')))
           order by u.createdAt desc
           """)
    Page<User> search(String q, Role role, User.Status status, Pageable page);

    @Query("select u.role, u.status, count(u) from User u group by u.role, u.status")
    List<Object[]> countByRoleAndStatus();
}
