package com.fashionchain.repository;

import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByIdAndEnabledTrue(Long id);

    List<User> findByBranchIdAndRoleInAndEnabledTrue(Long branchId, Collection<Role> roles);

    List<User> findByRoleAndEnabledTrue(Role role);

    List<User> findByRoleInAndEnabledTrue(Collection<Role> roles);

    long countByRole(Role role);

    long countByRoleIn(Collection<Role> roles);

    long countByBranchIdAndRoleIn(Long branchId, Collection<Role> roles);

    @EntityGraph(attributePaths = "branch")
    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:branchId is null or u.branch.id = :branchId)
              and (:roles is null or u.role in :roles)
              and (:kw is null or lower(u.fullName) like lower(concat('%', :kw, '%'))
                   or lower(u.email) like lower(concat('%', :kw, '%'))
                   or lower(coalesce(u.phone, '')) like lower(concat('%', :kw, '%')))
            order by u.createdAt desc, u.id desc
            """)
    Page<User> adminSearch(@Param("role") Role role, @Param("roles") Collection<Role> roles,
                           @Param("branchId") Long branchId, @Param("kw") String keyword, Pageable pageable);
}
