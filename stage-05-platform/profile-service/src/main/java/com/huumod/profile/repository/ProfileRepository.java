package com.huumod.profile.repository;

import com.huumod.profile.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProfileRepository extends JpaRepository<Profile, String> {
    boolean existsByUserid(String userId);

    void deleteByUserid(String userId);

    @Query("SELECT p FROM Profile p WHERE p.userId = :userId")
    Profile findByUserId(@Param("userId") String userId);
}
