package com.farmermanagement.family.repository;

import com.farmermanagement.family.entity.FamilyMemberEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FamilyMemberEventRepository extends JpaRepository<FamilyMemberEvent, UUID> {
    List<FamilyMemberEvent> findByFamilyMemberId(UUID familyMemberId);
}
