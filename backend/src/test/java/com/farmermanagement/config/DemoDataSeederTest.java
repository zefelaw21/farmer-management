package com.farmermanagement.config;

import com.farmermanagement.asset.repository.OtherAssetRepository;
import com.farmermanagement.audit.repository.AuditLogRepository;
import com.farmermanagement.audit.repository.BackupRecordRepository;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.repository.RoleRepository;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.beekeeping.repository.BeehiveRepository;
import com.farmermanagement.beekeeping.repository.HoneyProductionRepository;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.collateral.repository.CollateralValueHistoryRepository;
import com.farmermanagement.family.repository.FamilyMemberRepository;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerHistoryRepository;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.land.repository.LandCropRepository;
import com.farmermanagement.land.repository.LandPlotRepository;
import com.farmermanagement.livestock.entity.LivestockType;
import com.farmermanagement.livestock.repository.LivestockProductRepository;
import com.farmermanagement.livestock.repository.LivestockRepository;
import com.farmermanagement.livestock.repository.LivestockTypeRepository;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanRepaymentSchedule;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanCollateralRepository;
import com.farmermanagement.loan.repository.LoanRepaymentScheduleRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.entity.Region;
import com.farmermanagement.location.entity.Woreda;
import com.farmermanagement.location.entity.Zone;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.location.repository.RegionRepository;
import com.farmermanagement.location.repository.WoredaRepository;
import com.farmermanagement.location.repository.ZoneRepository;
import com.farmermanagement.marketprice.repository.MarketPriceHistoryRepository;
import com.farmermanagement.marketprice.repository.MarketPriceRepository;
import com.farmermanagement.marketprice.repository.PriceSuggestionRepository;
import com.farmermanagement.notification.repository.AnnouncementRepository;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.production.repository.ProductionRecordRepository;
import com.farmermanagement.repayment.repository.RepaymentAllocationRepository;
import com.farmermanagement.repayment.repository.RepaymentRepository;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DemoDataSeederTest {

    @Mock private RoleRepository roleRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @Mock private RegionRepository regionRepository;
    @Mock private ZoneRepository zoneRepository;
    @Mock private WoredaRepository woredaRepository;
    @Mock private KebeleRepository kebeleRepository;
    @Mock private DaAssignmentRepository daAssignmentRepository;

    @Mock private FarmerRepository farmerRepository;
    @Mock private FarmerIdentifierRepository identifierRepository;
    @Mock private FarmerContactRepository contactRepository;
    @Mock private FarmerHouseRepository houseRepository;
    @Mock private FarmerHistoryRepository historyRepository;
    @Mock private FamilyMemberRepository familyMemberRepository;
    @Mock private LandPlotRepository landPlotRepository;
    @Mock private LandCropRepository landCropRepository;
    @Mock private LivestockTypeRepository livestockTypeRepository;
    @Mock private LivestockRepository livestockRepository;
    @Mock private LivestockProductRepository livestockProductRepository;
    @Mock private BeehiveRepository beehiveRepository;
    @Mock private HoneyProductionRepository honeyProductionRepository;
    @Mock private OtherAssetRepository otherAssetRepository;
    @Mock private ProductionRecordRepository productionRecordRepository;
    @Mock private CollateralAssetRepository collateralAssetRepository;
    @Mock private CollateralValueHistoryRepository collateralValueHistoryRepository;

    @Mock private BankRepository bankRepository;
    @Mock private BankBranchRepository branchRepository;
    @Mock private BankOfficerProfileRepository officerRepository;
    @Mock private LoanApplicationRepository loanApplicationRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private LoanRepaymentScheduleRepository scheduleRepository;
    @Mock private LoanCollateralRepository loanCollateralRepository;
    @Mock private RepaymentRepository repaymentRepository;
    @Mock private RepaymentAllocationRepository allocationRepository;

    @Mock private MarketPriceRepository marketPriceRepository;
    @Mock private MarketPriceHistoryRepository marketPriceHistoryRepository;
    @Mock private PriceSuggestionRepository priceSuggestionRepository;
    @Mock private FarmerTransferRepository transferRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AnnouncementRepository announcementRepository;
    @Mock private BackupRecordRepository backupRecordRepository;
    @Mock private SyncRecordRepository syncRecordRepository;
    @Mock private AuditLogRepository auditLogRepository;

    @InjectMocks
    private DemoDataSeeder seeder;

    @Test
    void run_skipsWhenDemoDataAlreadyExists() {
        when(kebeleRepository.findByKebeleCode("BDR-KB-01")).thenReturn(Optional.of(new Kebele()));
        when(bankRepository.findByBankCode("CBE")).thenReturn(Optional.of(new Bank()));

        seeder.run();

        verify(farmerRepository, never()).save(any());
        verify(bankRepository, never()).save(any());
    }

    @Test
    void run_seedsBahirDarKebelesFarmersPropertiesBanksAndLoans() {
        List<Kebele> savedKebeles = new ArrayList<>();
        List<Farmer> savedFarmers = new ArrayList<>();
        List<Bank> savedBanks = new ArrayList<>();
        List<BankBranch> savedBranches = new ArrayList<>();
        List<BankOfficerProfile> savedOfficers = new ArrayList<>();
        List<LoanApplication> savedApps = new ArrayList<>();
        List<Loan> savedLoans = new ArrayList<>();
        List<LoanRepaymentSchedule> savedSchedules = new ArrayList<>();
        List<CollateralAsset> savedCollaterals = new ArrayList<>();

        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "encoded:" + inv.getArgument(0));
        when(roleRepository.findByName(any())).thenAnswer(inv -> {
            RoleName rn = inv.getArgument(0);
            return Optional.of(Role.builder().id(UUID.randomUUID()).name(rn).build());
        });

        User superAdmin = User.builder().id(UUID.randomUUID()).username("superadmin").fullName("Admin").build();
        when(userRepository.findByUsername("superadmin")).thenReturn(Optional.of(superAdmin));
        when(userRepository.findByUsername(anyString())).thenAnswer(inv ->
                "superadmin".equals(inv.getArgument(0)) ? Optional.of(superAdmin) : Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(userRoleRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        when(regionRepository.save(any(Region.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(zoneRepository.save(any(Zone.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(woredaRepository.save(any(Woreda.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(kebeleRepository.save(any(Kebele.class))).thenAnswer(inv -> {
            Kebele k = assignId(inv.getArgument(0));
            savedKebeles.add(k);
            return k;
        });
        when(daAssignmentRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        when(identifierRepository.findMaxSequenceNumberByKebeleId(any())).thenReturn(0L);
        when(farmerRepository.save(any(Farmer.class))).thenAnswer(inv -> {
            Farmer f = assignId(inv.getArgument(0));
            savedFarmers.add(f);
            return f;
        });
        when(identifierRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(contactRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(houseRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(familyMemberRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(landPlotRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(landCropRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(livestockTypeRepository.save(any(LivestockType.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(livestockRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(livestockProductRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(beehiveRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(honeyProductionRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(otherAssetRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(productionRecordRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(historyRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        when(collateralAssetRepository.save(any(CollateralAsset.class))).thenAnswer(inv -> {
            CollateralAsset ca = assignId(inv.getArgument(0));
            if (!savedCollaterals.contains(ca)) {
                savedCollaterals.add(ca);
            }
            return ca;
        });
        when(collateralValueHistoryRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        when(bankRepository.save(any(Bank.class))).thenAnswer(inv -> {
            Bank b = assignId(inv.getArgument(0));
            savedBanks.add(b);
            return b;
        });
        when(branchRepository.save(any(BankBranch.class))).thenAnswer(inv -> {
            BankBranch br = assignId(inv.getArgument(0));
            savedBranches.add(br);
            return br;
        });
        when(officerRepository.save(any(BankOfficerProfile.class))).thenAnswer(inv -> {
            BankOfficerProfile op = assignId(inv.getArgument(0));
            savedOfficers.add(op);
            return op;
        });

        when(loanApplicationRepository.save(any(LoanApplication.class))).thenAnswer(inv -> {
            LoanApplication la = assignId(inv.getArgument(0));
            savedApps.add(la);
            return la;
        });
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = assignId(inv.getArgument(0));
            if (!savedLoans.contains(l)) {
                savedLoans.add(l);
            }
            return l;
        });
        when(scheduleRepository.save(any(LoanRepaymentSchedule.class))).thenAnswer(inv -> {
            LoanRepaymentSchedule s = assignId(inv.getArgument(0));
            if (!savedSchedules.contains(s)) {
                savedSchedules.add(s);
            }
            return s;
        });
        when(scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(any())).thenAnswer(inv -> {
            UUID loanId = inv.getArgument(0);
            return savedSchedules.stream().filter(s -> s.getLoan().getId().equals(loanId)).toList();
        });
        when(loanCollateralRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(repaymentRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(allocationRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        when(marketPriceRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(marketPriceHistoryRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(priceSuggestionRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(transferRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(notificationRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(announcementRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(backupRecordRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(syncRecordRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));
        when(auditLogRepository.save(any())).thenAnswer(inv -> assignId(inv.getArgument(0)));

        seeder.run();

        assertEquals(6, savedKebeles.size());
        assertEquals(30, savedFarmers.size());
        assertEquals(150, savedCollaterals.size());
        assertEquals(5, savedBanks.size());
        assertEquals(15, savedBranches.size());
        assertEquals(5, savedOfficers.stream().filter(o -> o.getOfficerType() == BankOfficerType.SUPER_OFFICER).count());
        assertEquals(10, savedOfficers.stream().filter(o -> o.getOfficerType() == BankOfficerType.SUB_OFFICER).count());
        assertEquals(15, savedLoans.size());
        assertEquals(10, savedLoans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count());
        assertEquals(3, savedLoans.stream().filter(l -> l.getStatus() == LoanStatus.PAID).count());
        assertEquals(2, savedLoans.stream().filter(l -> l.getStatus() == LoanStatus.DEFAULTED).count());
        assertEquals(5, savedApps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.PENDING).count());
        assertEquals(2, savedApps.stream().filter(a -> a.getStatus() == LoanApplicationStatus.REJECTED).count());
    }

    private static <T> T assignId(T entity) {
        try {
            Field f = entity.getClass().getDeclaredField("id");
            f.setAccessible(true);
            if (f.get(entity) == null) {
                f.set(entity, UUID.randomUUID());
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return entity;
    }
}
