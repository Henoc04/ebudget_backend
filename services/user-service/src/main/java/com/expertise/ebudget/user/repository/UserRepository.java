package com.expertise.ebudget.user.repository;

import com.expertise.ebudget.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    List<User> findByActiveTrue();

    @Query("SELECT u FROM User u JOIN u.assignedCenterIds c WHERE c = :centerId")
    List<User> findByAssignedCenter(@Param("centerId") Long centerId);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findByRole(@Param("roleName") String roleName);

    @Query("SELECT u FROM User u WHERE u.primaryCenterId = :centerId")
    List<User> findByPrimaryCenterId(@Param("centerId") Long centerId);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    /**
     * Find all users created by a specific admin
     */
    List<User> findByCreatedBy(String createdBy);

    /**
     * Find all users belonging to a specific region
     */
    List<User> findByRegionId(Long regionId);

    /**
     * Find users by role within a specific region
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.regionId = :regionId")
    List<User> findByRoleAndRegionId(@Param("roleName") String roleName, @Param("regionId") Long regionId);

    /**
     * Find users by role name and created by a specific admin
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.createdBy = :createdBy")
    List<User> findByRoleAndCreatedBy(@Param("roleName") String roleName, @Param("createdBy") String createdBy);

    /**
     * Find users by role with no region assigned yet (available for region assignment)
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.regionId IS NULL")
    List<User> findByRoleAndRegionIdIsNull(@Param("roleName") String roleName);

    /**
     * Check if a user exists and was created by a specific admin
     */
    boolean existsByIdAndCreatedBy(Long id, String createdBy);
}
