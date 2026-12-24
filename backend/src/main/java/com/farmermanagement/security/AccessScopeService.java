package com.farmermanagement.security;

import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.ForbiddenOperationException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccessScopeService {

    private final SecurityUtils securityUtils;
    private final KebeleRepository kebeleRepository;
    private final DaAssignmentRepository daAssignmentRepository;

    public UUID requireAssignedKebeleForCurrentDa() {
        UUID daUserId = securityUtils.currentUserId();
        return daAssignmentRepository.findByDaUserIdAndIsCurrentTrue(daUserId)
                .map(a -> a.getKebele().getId())
                .or(() -> kebeleRepository.findByCurrentDaUserId(daUserId).map(Kebele::getId))
                .orElseThrow(() -> new ForbiddenOperationException("DA has no active Kebele assignment"));
    }

    public void assertCanManageKebele(UUID kebeleId) {
        if (securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            return;
        }
        if (securityUtils.hasRole(RoleName.DA)) {
            UUID assignedKebeleId = requireAssignedKebeleForCurrentDa();
            if (!assignedKebeleId.equals(kebeleId)) {
                throw new ForbiddenOperationException("DA can manage farmers only in the assigned Kebele");
            }
            return;
        }
        throw new ForbiddenOperationException("Operation allowed only for Super Admin or assigned DA");
    }

    public void assertCanManageFarmer(Farmer farmer) {
        assertCanManageKebele(farmer.getCurrentKebele().getId());
    }

    public void assertCanViewFarmer(Farmer farmer) {
        if (securityUtils.hasRole(RoleName.DA) && !securityUtils.hasRole(RoleName.SUPER_ADMIN)) {
            assertCanManageFarmer(farmer);
        }
    }

    public Kebele requireKebele(UUID kebeleId) {
        return kebeleRepository.findById(kebeleId)
                .orElseThrow(() -> new ResourceNotFoundException("Kebele not found: " + kebeleId));
    }
}
