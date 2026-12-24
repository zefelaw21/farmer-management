package com.farmermanagement.family.repository;

import com.farmermanagement.family.entity.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, UUID> {
    List<FamilyMember> findByFarmerId(UUID farmerId);
}
