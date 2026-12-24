package com.farmermanagement.repayment.repository;

import com.farmermanagement.repayment.entity.RepaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RepaymentAllocationRepository extends JpaRepository<RepaymentAllocation, UUID> {
    List<RepaymentAllocation> findByRepaymentId(UUID repaymentId);
    List<RepaymentAllocation> findByScheduleId(UUID scheduleId);
}
