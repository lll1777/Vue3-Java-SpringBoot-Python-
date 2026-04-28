package com.campus.repair.repository;

import com.campus.repair.entity.User;
import com.campus.repair.entity.WorkType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    List<User> findByRoles_Name(String roleName);
    
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.enabled = true")
    List<User> findByRoleNameEnabled(@Param("roleName") String roleName);
    
    @Query("SELECT u FROM User u JOIN u.roles r JOIN u.workTypes wt WHERE r.name = :roleName")
    List<User> findByRoleNameWithWorkTypes(@Param("roleName") String roleName);
    
    @Query("SELECT u FROM User u JOIN u.workTypes wt WHERE wt.code IN :codes")
    List<User> findByWorkTypeCodes(@Param("codes") Set<String> codes);
    
    @Query("SELECT u FROM User u JOIN u.workTypes wt WHERE wt = :workType")
    List<User> findByWorkType(@Param("workType") WorkType workType);
    
    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.name = :roleName")
    long countByRoleName(@Param("roleName") String roleName);
    
    @Query("SELECT u FROM User u JOIN u.workTypes wt WHERE u.id = :userId")
    Optional<User> findByIdWithWorkTypes(@Param("userId") Long userId);
}
