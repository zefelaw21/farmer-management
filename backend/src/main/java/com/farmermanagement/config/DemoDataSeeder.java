package com.farmermanagement.config;

import com.farmermanagement.asset.entity.OtherAsset;
import com.farmermanagement.asset.repository.OtherAssetRepository;
import com.farmermanagement.audit.entity.AuditLog;
import com.farmermanagement.audit.entity.BackupRecord;
import com.farmermanagement.audit.entity.BackupStatus;
import com.farmermanagement.audit.repository.AuditLogRepository;
import com.farmermanagement.audit.repository.BackupRecordRepository;
import com.farmermanagement.auth.entity.Role;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.auth.entity.UserRole;
import com.farmermanagement.auth.repository.RoleRepository;
import com.farmermanagement.auth.repository.UserRoleRepository;
import com.farmermanagement.bank.entity.Bank;
import com.farmermanagement.bank.entity.BankBranch;
import com.farmermanagement.bank.entity.BankOfficerProfile;
import com.farmermanagement.bank.entity.BankOfficerType;
import com.farmermanagement.bank.repository.BankBranchRepository;
import com.farmermanagement.bank.repository.BankOfficerProfileRepository;
import com.farmermanagement.bank.repository.BankRepository;
import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.beekeeping.entity.HoneyProduction;
import com.farmermanagement.beekeeping.repository.BeehiveRepository;
import com.farmermanagement.beekeeping.repository.HoneyProductionRepository;
import com.farmermanagement.collateral.entity.CollateralAsset;
import com.farmermanagement.collateral.entity.CollateralAssetType;
import com.farmermanagement.collateral.entity.CollateralStatus;
import com.farmermanagement.collateral.entity.CollateralValueHistory;
import com.farmermanagement.collateral.repository.CollateralAssetRepository;
import com.farmermanagement.collateral.repository.CollateralValueHistoryRepository;
import com.farmermanagement.common.util.FarmerCodeUtil;
import com.farmermanagement.family.entity.FamilyMember;
import com.farmermanagement.family.repository.FamilyMemberRepository;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerContact;
import com.farmermanagement.farmer.entity.FarmerHistoryEntry;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.farmer.entity.FarmerStatus;
import com.farmermanagement.farmer.entity.Gender;
import com.farmermanagement.farmer.entity.MaritalStatus;
import com.farmermanagement.farmer.repository.FarmerContactRepository;
import com.farmermanagement.farmer.repository.FarmerHistoryRepository;
import com.farmermanagement.farmer.repository.FarmerHouseRepository;
import com.farmermanagement.farmer.repository.FarmerIdentifierRepository;
import com.farmermanagement.farmer.repository.FarmerRepository;
import com.farmermanagement.land.entity.LandCrop;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.land.repository.LandCropRepository;
import com.farmermanagement.land.repository.LandPlotRepository;
import com.farmermanagement.livestock.entity.Livestock;
import com.farmermanagement.livestock.entity.LivestockProduct;
import com.farmermanagement.livestock.entity.LivestockType;
import com.farmermanagement.livestock.repository.LivestockProductRepository;
import com.farmermanagement.livestock.repository.LivestockRepository;
import com.farmermanagement.livestock.repository.LivestockTypeRepository;
import com.farmermanagement.loan.entity.InstallmentStatus;
import com.farmermanagement.loan.entity.Loan;
import com.farmermanagement.loan.entity.LoanApplication;
import com.farmermanagement.loan.entity.LoanApplicationStatus;
import com.farmermanagement.loan.entity.LoanCollateral;
import com.farmermanagement.loan.entity.LoanCollateralStatus;
import com.farmermanagement.loan.entity.LoanRepaymentSchedule;
import com.farmermanagement.loan.entity.LoanStatus;
import com.farmermanagement.loan.repository.LoanApplicationRepository;
import com.farmermanagement.loan.repository.LoanCollateralRepository;
import com.farmermanagement.loan.repository.LoanRepaymentScheduleRepository;
import com.farmermanagement.loan.repository.LoanRepository;
import com.farmermanagement.location.entity.DaAssignment;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.entity.Region;
import com.farmermanagement.location.entity.Woreda;
import com.farmermanagement.location.entity.Zone;
import com.farmermanagement.location.repository.DaAssignmentRepository;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.location.repository.RegionRepository;
import com.farmermanagement.location.repository.WoredaRepository;
import com.farmermanagement.location.repository.ZoneRepository;
import com.farmermanagement.marketprice.entity.MarketPrice;
import com.farmermanagement.marketprice.entity.MarketPriceHistory;
import com.farmermanagement.marketprice.entity.PriceSuggestion;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import com.farmermanagement.marketprice.repository.MarketPriceHistoryRepository;
import com.farmermanagement.marketprice.repository.MarketPriceRepository;
import com.farmermanagement.marketprice.repository.PriceSuggestionRepository;
import com.farmermanagement.notification.entity.Announcement;
import com.farmermanagement.notification.entity.Notification;
import com.farmermanagement.notification.repository.AnnouncementRepository;
import com.farmermanagement.notification.repository.NotificationRepository;
import com.farmermanagement.production.entity.ProductionRecord;
import com.farmermanagement.production.repository.ProductionRecordRepository;
import com.farmermanagement.repayment.entity.Repayment;
import com.farmermanagement.repayment.entity.RepaymentAllocation;
import com.farmermanagement.repayment.repository.RepaymentAllocationRepository;
import com.farmermanagement.repayment.repository.RepaymentRepository;
import com.farmermanagement.sync.entity.SyncOperationType;
import com.farmermanagement.sync.entity.SyncRecord;
import com.farmermanagement.sync.entity.SyncStatus;
import com.farmermanagement.sync.repository.SyncRecordRepository;
import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import com.farmermanagement.transfer.repository.FarmerTransferRepository;
import com.farmermanagement.user.entity.User;
import com.farmermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Idempotent starter-data seeder around Bahir Dar (Amhara Region).
 * Populates 6 Kebeles with dedicated DAs, 30 farmers (5 per Kebele) owning all property categories,
 * 5 main banks (each with a main branch + 2 sub-branches and assigned officers),
 * loans, repayments, collateral locks, market prices, transfers, notifications, and audit/sync records.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "Demo@123";
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    private final RegionRepository regionRepository;
    private final ZoneRepository zoneRepository;
    private final WoredaRepository woredaRepository;
    private final KebeleRepository kebeleRepository;
    private final DaAssignmentRepository daAssignmentRepository;

    private final FarmerRepository farmerRepository;
    private final FarmerIdentifierRepository identifierRepository;
    private final FarmerContactRepository contactRepository;
    private final FarmerHouseRepository houseRepository;
    private final FarmerHistoryRepository historyRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final LandPlotRepository landPlotRepository;
    private final LandCropRepository landCropRepository;
    private final LivestockTypeRepository livestockTypeRepository;
    private final LivestockRepository livestockRepository;
    private final LivestockProductRepository livestockProductRepository;
    private final BeehiveRepository beehiveRepository;
    private final HoneyProductionRepository honeyProductionRepository;
    private final OtherAssetRepository otherAssetRepository;
    private final ProductionRecordRepository productionRecordRepository;
    private final CollateralAssetRepository collateralAssetRepository;
    private final CollateralValueHistoryRepository collateralValueHistoryRepository;

    private final BankRepository bankRepository;
    private final BankBranchRepository branchRepository;
    private final BankOfficerProfileRepository officerRepository;
    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanRepository loanRepository;
    private final LoanRepaymentScheduleRepository scheduleRepository;
    private final LoanCollateralRepository loanCollateralRepository;
    private final RepaymentRepository repaymentRepository;
    private final RepaymentAllocationRepository allocationRepository;

    private final MarketPriceRepository marketPriceRepository;
    private final MarketPriceHistoryRepository marketPriceHistoryRepository;
    private final PriceSuggestionRepository priceSuggestionRepository;
    private final FarmerTransferRepository transferRepository;
    private final NotificationRepository notificationRepository;
    private final AnnouncementRepository announcementRepository;
    private final BackupRecordRepository backupRecordRepository;
    private final SyncRecordRepository syncRecordRepository;
    private final AuditLogRepository auditLogRepository;

    private record KebeleSpec(String name, String code, String daUsername, String daFullName, String daPhone,
                              double baseLat, double baseLon) {}

    private record BankSpec(String name, String code, String address, String phone,
                            String sub1Name, String sub2Name, String shortUser) {}

    private record SeededKebele(Kebele kebele, User daUser, List<SeededFarmer> farmers) {}

    private record SeededFarmer(Farmer farmer, FarmerHouse house, LandPlot landPlot,
                                Livestock livestock, Beehive beehive, OtherAsset otherAsset,
                                List<CollateralAsset> collaterals) {}

    private record SeededBank(Bank bank, BankBranch mainBranch, User superOfficer,
                              List<BankBranch> subBranches, List<User> subOfficers) {}

    @Override
    @Transactional
    public void run(String... args) {
        if (kebeleRepository.findByKebeleCode("BDR-KB-01").isPresent()
                && bankRepository.findByBankCode("CBE").isPresent()) {
            return;
        }

        User superAdmin = userRepository.findByUsername("superadmin").orElse(null);
        Region amhara = findOrCreateRegion("Amhara");
        Zone westGojjam = findOrCreateZone(amhara, "West Gojjam");
        Woreda bahirDarZuria = findOrCreateWoreda(westGojjam, "Bahir Dar Zuria");
        List<LivestockType> livestockTypes = ensureLivestockTypes();

        List<SeededKebele> seededKebeles = seedKebelesDAsAndFarmers(bahirDarZuria, superAdmin, livestockTypes);
        List<SeededBank> seededBanks = seedBanksBranchesAndOfficers();

        seedLoansAndRepayments(seededKebeles, seededBanks, superAdmin);
        seedMarketPricesAndSuggestions(amhara, bahirDarZuria, seededKebeles, superAdmin);
        seedTransfersNotificationsAndAudits(seededKebeles, seededBanks, superAdmin);
    }

    private Region findOrCreateRegion(String name) {
        return regionRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> regionRepository.save(Region.builder().name(name).build()));
    }

    private Zone findOrCreateZone(Region region, String name) {
        return zoneRepository.findByRegionId(region.getId()).stream()
                .filter(z -> z.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> zoneRepository.save(Zone.builder().name(name).region(region).build()));
    }

    private Woreda findOrCreateWoreda(Zone zone, String name) {
        return woredaRepository.findByZoneId(zone.getId()).stream()
                .filter(w -> w.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> woredaRepository.save(Woreda.builder().name(name).zone(zone).build()));
    }

    private User findOrCreateUser(String username, String fullName, String phone, String email, RoleName roleName) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            String safePhone = (phone != null && !userRepository.existsByPhoneNumber(phone)) ? phone : null;
            User saved = userRepository.save(User.builder()
                    .fullName(fullName)
                    .username(username)
                    .password(passwordEncoder.encode(DEMO_PASSWORD))
                    .phoneNumber(safePhone)
                    .email(email)
                    .isActive(true)
                    .build());
            Role role = roleRepository.findByName(roleName).orElseThrow();
            userRoleRepository.save(UserRole.builder().user(saved).role(role).build());
            return saved;
        });
    }

    private List<LivestockType> ensureLivestockTypes() {
        String[][] specs = {
                {"Cattle", "Large Ruminant"},
                {"Oxen", "Draft Animal"},
                {"Sheep", "Small Ruminant"},
                {"Goat", "Small Ruminant"},
                {"Poultry", "Avian"}
        };
        List<LivestockType> types = new ArrayList<>();
        for (String[] s : specs) {
            LivestockType lt = livestockTypeRepository.findByNameIgnoreCase(s[0])
                    .orElseGet(() -> livestockTypeRepository.save(
                            LivestockType.builder().name(s[0]).category(s[1]).build()));
            types.add(lt);
        }
        return types;
    }

    private List<SeededKebele> seedKebelesDAsAndFarmers(Woreda woreda, User superAdmin, List<LivestockType> livestockTypes) {
        List<KebeleSpec> specs = List.of(
                new KebeleSpec("Zenzelma", "BDR-KB-01", "da_zenzelma", "Abebe Worku", "+251918100001", 11.618, 37.442),
                new KebeleSpec("Tis Abay", "BDR-KB-02", "da_tisabay", "Mekdes Alemu", "+251918100002", 11.488, 37.588),
                new KebeleSpec("Meshenti", "BDR-KB-03", "da_meshenti", "Dawit Tadesse", "+251918100003", 11.472, 37.295),
                new KebeleSpec("Sebatamit", "BDR-KB-04", "da_sebatamit", "Tigist Bekele", "+251918100004", 11.535, 37.401),
                new KebeleSpec("Yibab", "BDR-KB-05", "da_yibab", "Yohannes Kebede", "+251918100005", 11.572, 37.345),
                new KebeleSpec("Weramit", "BDR-KB-06", "da_weramit", "Selamawit Girma", "+251918100006", 11.622, 37.372)
        );

        String[][] farmerNames = {
                {"Tadesse", "Mulugeta", "Alemu"}, {"Almaz", "Getachew", "Kassa"}, {"Bekele", "Desta", "Fenta"},
                {"Tigist", "Tilahun", "Ayele"}, {"Getnet", "Assefa", "Bitew"},
                {"Habtamu", "Melese", "Shiferaw"}, {"Yeshi", "Demeke", "Gobezie"}, {"Alemayehu", "Tesfaye", "Kefale"},
                {"Meseret", "Girma", "Abate"}, {"Worku", "Negash", "Tegegne"},
                {"Kassahun", "Wubetu", "Mengistu"}, {"Hiwot", "Bizuayehu", "Zeleke"}, {"Berhanu", "Admasu", "Chanie"},
                {"Selam", "Fikadu", "Gebre"}, {"Mulu", "Amsalu", "Dessie"},
                {"Andualem", "Tarekegn", "Molalign"}, {"Aster", "Yilma", "Haile"}, {"Yonas", "Belay", "Awoke"},
                {"Meklit", "Fentahun", "Mekonnen"}, {"Gashaw", "Eniyew", "Lema"},
                {"Solomon", "Kassa", "Enyew"}, {"Rahel", "Wondimu", "Tessema"}, {"Teshome", "Gashu", "Birhan"},
                {"Birtukan", "Abera", "Moges"}, {"Desalegn", "Zewdu", "Wale"},
                {"Shimelis", "Alem", "Fetene"}, {"Etenesh", "Tsegaye", "Baye"}, {"Fekadu", "Nega", "Asmare"},
                {"Genet", "Tamiru", "Kiros"}, {"Moges", "Abebe", "Dagne"}
        };

        String[] cropsA = {"White Teff", "Maize", "Finger Millet", "Rice", "Red Teff", "Barley"};
        String[] cropsB = {"Haricot Bean", "Chickpea", "Mango", "Soybean", "Sesame", "Onion"};
        String[] otherAssetNames = {"Diesel Water Pump", "Solar Drip Kit", "Two-Wheel Tractor", "Grain Thresher", "Steel Storage Silo", "Ox-Drawn Plough Set"};
        String[] hiveTypes = {"MODERN", "TRANSITIONAL", "TRADITIONAL"};

        List<SeededKebele> result = new ArrayList<>();
        int globalIndex = 0;

        for (int kIdx = 0; kIdx < specs.size(); kIdx++) {
            KebeleSpec ks = specs.get(kIdx);
            User daUser = findOrCreateUser(ks.daUsername(), ks.daFullName(), ks.daPhone(),
                    ks.daUsername() + "@agrifin.et", RoleName.DA);

            Kebele kebele = kebeleRepository.findByKebeleCode(ks.code()).orElseGet(() ->
                    kebeleRepository.save(Kebele.builder()
                            .name(ks.name())
                            .kebeleCode(ks.code())
                            .woreda(woreda)
                            .currentDaUser(daUser)
                            .build()));

            if (daAssignmentRepository.findByKebeleIdAndIsCurrentTrue(kebele.getId()).isEmpty()) {
                daAssignmentRepository.save(DaAssignment.builder()
                        .daUser(daUser)
                        .kebele(kebele)
                        .assignedBy(superAdmin)
                        .startDate(LocalDate.now().minusMonths(14))
                        .isCurrent(true)
                        .build());
            }

            List<SeededFarmer> farmers = new ArrayList<>();
            long seq = identifierRepository.findMaxSequenceNumberByKebeleId(kebele.getId());

            for (int fIdx = 0; fIdx < 5; fIdx++) {
                String[] nm = farmerNames[globalIndex];
                Gender gender = (fIdx % 2 == 0) ? Gender.MALE : Gender.FEMALE;
                String primaryPhone = String.format("+25191820%04d", globalIndex + 1);
                String emergencyPhone = String.format("+25191830%04d", globalIndex + 1);

                Farmer farmer = farmerRepository.save(Farmer.builder()
                        .firstName(nm[0])
                        .middleName(nm[1])
                        .lastName(nm[2])
                        .gender(gender)
                        .dateOfBirth(LocalDate.of(1975 + (globalIndex % 22), (fIdx * 2) + 1, 10 + fIdx))
                        .maritalStatus(fIdx == 4 ? MaritalStatus.SINGLE : MaritalStatus.MARRIED)
                        .educationLevel(fIdx % 3 == 0 ? "Secondary" : (fIdx % 3 == 1 ? "Primary" : "Vocational"))
                        .occupation("Mixed Crop & Livestock Farmer")
                        .primaryPhone(primaryPhone)
                        .registrationDate(LocalDate.now().minusDays(180 - globalIndex * 3L))
                        .registeredBy(daUser)
                        .currentKebele(kebele)
                        .status(FarmerStatus.ACTIVE)
                        .build());

                seq++;
                String farmerCode = FarmerCodeUtil.formatFarmerCode(kebele.getKebeleCode(), seq);
                identifierRepository.save(FarmerIdentifier.builder()
                        .farmer(farmer)
                        .kebele(kebele)
                        .sequenceNumber(seq)
                        .farmerCode(farmerCode)
                        .status(FarmerIdentifierStatus.ACTIVE)
                        .issuedAt(LocalDateTime.now().minusDays(180 - globalIndex * 3L))
                        .isCurrent(true)
                        .build());

                contactRepository.save(FarmerContact.builder()
                        .farmer(farmer)
                        .phoneNumber(primaryPhone)
                        .contactOwnerName(nm[0] + " " + nm[1])
                        .relationship("Self")
                        .isPrimary(true)
                        .isRemoved(false)
                        .build());
                contactRepository.save(FarmerContact.builder()
                        .farmer(farmer)
                        .phoneNumber(emergencyPhone)
                        .contactOwnerName((gender == Gender.MALE ? "Aster " : "Girma ") + nm[1])
                        .relationship(fIdx == 4 ? "Sibling" : "Spouse")
                        .isPrimary(false)
                        .isRemoved(false)
                        .build());

                BigDecimal houseVal = new BigDecimal(180000 + (fIdx * 35000));
                FarmerHouse house = houseRepository.save(FarmerHouse.builder()
                        .farmer(farmer)
                        .houseType(fIdx % 2 == 0 ? "Corrugated Iron Roof Residence" : "Modern Concrete & Tin House")
                        .ownershipStatus("OWNED")
                        .description("Primary residential homestead in " + ks.name() + " Kebele")
                        .estimatedValue(houseVal)
                        .isRemoved(false)
                        .build());
                CollateralAsset houseCollateral = saveCollateral(farmer, CollateralAssetType.HOUSE, null, null, null, house, null, houseVal);

                familyMemberRepository.save(FamilyMember.builder()
                        .farmer(farmer)
                        .fullName((gender == Gender.MALE ? "Aster " : "Girma ") + nm[1])
                        .gender(gender == Gender.MALE ? Gender.FEMALE : Gender.MALE)
                        .dateOfBirth(LocalDate.of(1980 + (globalIndex % 18), 4, 15))
                        .relationship(fIdx == 4 ? "Sister" : "Spouse")
                        .phoneNumber(emergencyPhone)
                        .isAlive(true)
                        .build());
                familyMemberRepository.save(FamilyMember.builder()
                        .farmer(farmer)
                        .fullName((fIdx % 2 == 0 ? "Dawit " : "Hanna ") + nm[0])
                        .gender(fIdx % 2 == 0 ? Gender.MALE : Gender.FEMALE)
                        .dateOfBirth(LocalDate.of(2007 + (globalIndex % 10), 9, 12))
                        .relationship("Child")
                        .isAlive(true)
                        .build());

                BigDecimal area = BigDecimal.valueOf(1.25 + (fIdx * 0.45)).setScale(2, RoundingMode.HALF_UP);
                LandPlot plot = landPlotRepository.save(LandPlot.builder()
                        .farmer(farmer)
                        .landName(ks.name() + " Parcel #" + (fIdx + 1))
                        .areaSize(area)
                        .areaUnit("HECTARE")
                        .latitude(BigDecimal.valueOf(ks.baseLat() + fIdx * 0.004))
                        .longitude(BigDecimal.valueOf(ks.baseLon() + fIdx * 0.004))
                        .locationDescription("Fertile agricultural parcel near " + ks.name())
                        .ownershipType("CERTIFIED")
                        .currentStatus("ACTIVE")
                        .build());
                String cropMain = cropsA[(kIdx + fIdx) % cropsA.length];
                String cropSecond = cropsB[(kIdx + fIdx) % cropsB.length];
                landCropRepository.save(LandCrop.builder()
                        .landPlot(plot).cropName(cropMain).season("Meher 2026")
                        .startDate(LocalDate.now().minusMonths(4)).endDate(LocalDate.now().plusMonths(2)).build());
                landCropRepository.save(LandCrop.builder()
                        .landPlot(plot).cropName(cropSecond).season("Belg 2026")
                        .startDate(LocalDate.now().minusMonths(8)).endDate(LocalDate.now().minusMonths(5)).build());
                BigDecimal landVal = area.multiply(new BigDecimal("140000")).setScale(2, RoundingMode.HALF_UP);
                CollateralAsset landCollateral = saveCollateral(farmer, CollateralAssetType.LAND, plot, null, null, null, null, landVal);

                LivestockType lType = livestockTypes.get((kIdx + fIdx) % livestockTypes.size());
                long lQty = lType.getName().equals("Poultry") ? 28L + fIdx * 5L : (lType.getName().equals("Cattle") || lType.getName().equals("Oxen") ? 3L + fIdx : 6L + fIdx * 2L);
                BigDecimal lUnitVal = lType.getName().equals("Poultry") ? new BigDecimal("480")
                        : (lType.getName().equals("Cattle") || lType.getName().equals("Oxen") ? new BigDecimal("32000") : new BigDecimal("6500"));
                BigDecimal lTotalVal = lUnitVal.multiply(BigDecimal.valueOf(lQty)).setScale(2, RoundingMode.HALF_UP);
                Livestock livestock = livestockRepository.save(Livestock.builder()
                        .farmer(farmer)
                        .livestockType(lType)
                        .breed("Local Improved Fogera")
                        .purpose(lType.getName().equals("Oxen") ? "Draft Power" : "Dairy & Income")
                        .quantity(lQty)
                        .condition("HEALTHY")
                        .unitValue(lUnitVal)
                        .totalValue(lTotalVal)
                        .build());
                livestockProductRepository.save(LivestockProduct.builder()
                        .livestock(livestock)
                        .productType(lType.getName().equals("Poultry") ? "Eggs" : "Fresh Milk")
                        .quantity(new BigDecimal(lType.getName().equals("Poultry") ? 420 : 180 + fIdx * 25))
                        .unit(lType.getName().equals("Poultry") ? "PCS" : "LITER")
                        .build());
                CollateralAsset livestockCollateral = saveCollateral(farmer, CollateralAssetType.LIVESTOCK, null, livestock, null, null, null, lTotalVal);

                long hiveQty = 4L + (fIdx * 2L);
                BigDecimal hiveUnit = new BigDecimal("4500");
                BigDecimal hiveTotal = hiveUnit.multiply(BigDecimal.valueOf(hiveQty)).setScale(2, RoundingMode.HALF_UP);
                Beehive beehive = beehiveRepository.save(Beehive.builder()
                        .farmer(farmer)
                        .hiveType(hiveTypes[fIdx % hiveTypes.length])
                        .quantity(hiveQty)
                        .condition("ACTIVE")
                        .unitValue(hiveUnit)
                        .totalValue(hiveTotal)
                        .build());
                BigDecimal honeyKg = BigDecimal.valueOf(hiveQty * 16L);
                honeyProductionRepository.save(HoneyProduction.builder()
                        .beehive(beehive)
                        .quantity(honeyKg)
                        .unit("KG")
                        .productionDate(LocalDate.now().minusMonths(1))
                        .estimatedValue(honeyKg.multiply(new BigDecimal("850")))
                        .build());
                CollateralAsset beehiveCollateral = saveCollateral(farmer, CollateralAssetType.BEEHIVE, null, null, beehive, null, null, hiveTotal);

                String assetName = otherAssetNames[(kIdx + fIdx) % otherAssetNames.length];
                BigDecimal otherVal = new BigDecimal(24000 + fIdx * 9500);
                OtherAsset otherAsset = otherAssetRepository.save(OtherAsset.builder()
                        .farmer(farmer)
                        .assetName(assetName)
                        .category("EQUIPMENT")
                        .description("Operational farm equipment registered in " + ks.name())
                        .quantity(1L)
                        .estimatedValue(otherVal)
                        .condition("GOOD")
                        .build());
                CollateralAsset otherCollateral = saveCollateral(farmer, CollateralAssetType.OTHER, null, null, null, null, otherAsset, otherVal);

                BigDecimal cropCost = new BigDecimal(12000 + fIdx * 1500);
                BigDecimal cropRev = new BigDecimal(46000 + fIdx * 6500);
                productionRecordRepository.save(ProductionRecord.builder()
                        .farmer(farmer)
                        .landPlot(plot)
                        .productName(cropMain)
                        .productionType("CROP")
                        .quantity(new BigDecimal(16 + fIdx * 3))
                        .unit("QUINTAL")
                        .productionDate(LocalDate.now().minusDays(35 + fIdx))
                        .season("Meher 2026")
                        .totalCost(cropCost)
                        .totalRevenue(cropRev)
                        .profit(cropRev.subtract(cropCost))
                        .recordedBy(daUser)
                        .build());

                BigDecimal honeyCost = new BigDecimal("4200");
                BigDecimal honeyRev = honeyKg.multiply(new BigDecimal("850"));
                productionRecordRepository.save(ProductionRecord.builder()
                        .farmer(farmer)
                        .beehive(beehive)
                        .productName("White Honey")
                        .productionType("HONEY")
                        .quantity(honeyKg)
                        .unit("KG")
                        .productionDate(LocalDate.now().minusDays(20 + fIdx))
                        .season("Dry Harvest 2026")
                        .totalCost(honeyCost)
                        .totalRevenue(honeyRev)
                        .profit(honeyRev.subtract(honeyCost))
                        .recordedBy(daUser)
                        .build());

                historyRepository.save(FarmerHistoryEntry.builder()
                        .farmer(farmer)
                        .category("FARMER")
                        .entityId(farmer.getId())
                        .itemLabel(farmerCode)
                        .eventType("REGISTERED")
                        .reason("Baseline Bahir Dar Kebele farmer & multi-category asset verification")
                        .eventDate(farmer.getRegistrationDate())
                        .newSummary("All 5 property categories verified by " + ks.daFullName())
                        .recordedBy(daUser)
                        .build());

                farmers.add(new SeededFarmer(farmer, house, plot, livestock, beehive, otherAsset,
                        List.of(landCollateral, livestockCollateral, beehiveCollateral, houseCollateral, otherCollateral)));
                globalIndex++;
            }
            result.add(new SeededKebele(kebele, daUser, farmers));
        }
        return result;
    }

    private CollateralAsset saveCollateral(Farmer farmer, CollateralAssetType type,
                                           LandPlot landPlot, Livestock livestock, Beehive beehive,
                                           FarmerHouse house, OtherAsset otherAsset, BigDecimal value) {
        return collateralAssetRepository.save(CollateralAsset.builder()
                .farmer(farmer)
                .assetType(type)
                .landPlot(landPlot)
                .livestock(livestock)
                .beehive(beehive)
                .house(house)
                .otherAsset(otherAsset)
                .estimatedValue(value)
                .currentValue(value)
                .status(CollateralStatus.FREE)
                .isRemoved(false)
                .build());
    }

    private List<SeededBank> seedBanksBranchesAndOfficers() {
        List<BankSpec> bankSpecs = List.of(
                new BankSpec("Commercial Bank of Ethiopia", "CBE", "Piazza Road, Bahir Dar", "+251582200101",
                        "Tana Sub-Branch", "Abay Mado Sub-Branch", "cbe"),
                new BankSpec("Amhara Bank", "AMB", "Giorgis Avenue, Bahir Dar", "+251582200202",
                        "Kebele 14 Sub-Branch", "Zenzelma Sub-Branch", "amb"),
                new BankSpec("Bank of Abyssinia", "BOA", "Belay Zeleke St, Bahir Dar", "+251582200303",
                        "Bezawit Sub-Branch", "Tis Abay Sub-Branch", "boa"),
                new BankSpec("Awash Bank", "AWB", "Fasilo Square, Bahir Dar", "+251582200404",
                        "Ginbot 20 Sub-Branch", "Meshenti Sub-Branch", "awb"),
                new BankSpec("Dashen Bank", "DSH", "Blue Nile Road, Bahir Dar", "+251582200505",
                        "Papyrus Sub-Branch", "Sebatamit Sub-Branch", "dsh")
        );

        List<SeededBank> result = new ArrayList<>();
        for (int i = 0; i < bankSpecs.size(); i++) {
            BankSpec bs = bankSpecs.get(i);
            int idx = i + 1;
            Bank bank = bankRepository.findByBankCode(bs.code()).orElseGet(() ->
                    bankRepository.save(Bank.builder()
                            .bankName(bs.name())
                            .bankCode(bs.code())
                            .address(bs.address())
                            .phoneNumber(bs.phone())
                            .isActive(true)
                            .build()));

            BankBranch mainBranch = findOrCreateBranch(bank, bs.name() + " - Main HQ Branch",
                    bs.code() + "-MAIN", bs.address(), String.format("+25158221%04d", idx * 10));
            BankBranch sub1 = findOrCreateBranch(bank, bs.sub1Name(),
                    bs.code() + "-SUB-01", "Bahir Dar " + bs.sub1Name(), String.format("+25158221%04d", idx * 10 + 1));
            BankBranch sub2 = findOrCreateBranch(bank, bs.sub2Name(),
                    bs.code() + "-SUB-02", "Bahir Dar " + bs.sub2Name(), String.format("+25158221%04d", idx * 10 + 2));

            User superOfficer = findOrCreateUser(bs.shortUser() + "_super",
                    bs.code() + " Regional Manager",
                    String.format("+25192010%04d", idx),
                    bs.shortUser() + ".super@agrifin.et",
                    RoleName.BANK_SUPER_OFFICER);
            ensureOfficerProfile(superOfficer, bank, mainBranch, BankOfficerType.SUPER_OFFICER);

            User subOfficer1 = findOrCreateUser(bs.shortUser() + "_sub1",
                    bs.sub1Name() + " Credit Officer",
                    String.format("+25192020%04d", idx * 2 - 1),
                    bs.shortUser() + ".sub1@agrifin.et",
                    RoleName.BANK_SUB_OFFICER);
            ensureOfficerProfile(subOfficer1, bank, sub1, BankOfficerType.SUB_OFFICER);

            User subOfficer2 = findOrCreateUser(bs.shortUser() + "_sub2",
                    bs.sub2Name() + " Credit Officer",
                    String.format("+25192020%04d", idx * 2),
                    bs.shortUser() + ".sub2@agrifin.et",
                    RoleName.BANK_SUB_OFFICER);
            ensureOfficerProfile(subOfficer2, bank, sub2, BankOfficerType.SUB_OFFICER);

            result.add(new SeededBank(bank, mainBranch, superOfficer,
                    List.of(sub1, sub2), List.of(subOfficer1, subOfficer2)));
        }
        return result;
    }

    private BankBranch findOrCreateBranch(Bank bank, String name, String code, String address, String phone) {
        return branchRepository.findByBankId(bank.getId()).stream()
                .filter(b -> code.equals(b.getBranchCode()))
                .findFirst()
                .orElseGet(() -> branchRepository.save(BankBranch.builder()
                        .bank(bank)
                        .branchName(name)
                        .branchCode(code)
                        .address(address)
                        .phoneNumber(phone)
                        .isActive(true)
                        .build()));
    }

    private void ensureOfficerProfile(User user, Bank bank, BankBranch branch, BankOfficerType officerType) {
        if (officerRepository.findByUserIdAndIsActiveTrue(user.getId()).isEmpty()) {
            officerRepository.save(BankOfficerProfile.builder()
                    .user(user)
                    .bank(bank)
                    .branch(branch)
                    .officerType(officerType)
                    .isActive(true)
                    .build());
        }
    }

    private void seedLoansAndRepayments(List<SeededKebele> kebeles, List<SeededBank> banks, User superAdmin) {
        List<SeededFarmer> allFarmers = kebeles.stream()
                .flatMap(k -> k.farmers().stream())
                .toList();

        // 10 ACTIVE loans (2 per bank, rotating across sub-branches and farmers 0..9)
        for (int i = 0; i < 10; i++) {
            SeededFarmer sf = allFarmers.get(i * 2); // spread across kebeles
            SeededBank sb = banks.get(i % banks.size());
            int subIdx = i % 2;
            BankBranch branch = sb.subBranches().get(subIdx);
            User officer = sb.subOfficers().get(subIdx);

            BigDecimal principal = new BigDecimal(45000 + (i * 8000));
            BigDecimal rate = new BigDecimal("11.5000");
            int term = (i % 2 == 0) ? 6 : 12;
            LocalDate disbursed = LocalDate.now().minusMonths(2);

            Loan loan = createLoanWithSchedule(sf, sb.bank(), branch, officer,
                    principal, rate, term, disbursed, LoanStatus.ACTIVE,
                    sf.collaterals().get(0), // LAND collateral locked
                    "Seasonal fertilizer, improved seeds & irrigation working capital");

            // Pay first 2 installments cleanly
            recordInstallmentPayments(loan, branch, officer, 2, "BANK_TRANSFER", "TXN-ACT-" + (i + 1));

            // Add a valuation history record for first few active loans
            if (i < 4) {
                CollateralAsset col = sf.collaterals().get(0);
                BigDecimal oldVal = col.getCurrentValue();
                BigDecimal newVal = oldVal.add(new BigDecimal("15000")).setScale(2, RoundingMode.HALF_UP);
                col.setCurrentValue(newVal);
                collateralAssetRepository.save(col);
                collateralValueHistoryRepository.save(CollateralValueHistory.builder()
                        .collateralAsset(col)
                        .oldValue(oldVal)
                        .newValue(newVal)
                        .changedBy(superAdmin != null ? superAdmin : officer)
                        .changeDate(LocalDateTime.now().minusDays(15))
                        .reason("Re-appraised Lake Tana basin agricultural land value")
                        .build());
            }
        }

        // 3 PAID loans (farmers 1, 7, 13 -> collaterals released back to FREE)
        int[] paidIndices = {1, 7, 13};
        for (int i = 0; i < paidIndices.length; i++) {
            SeededFarmer sf = allFarmers.get(paidIndices[i]);
            SeededBank sb = banks.get(i % banks.size());
            BankBranch branch = sb.subBranches().get(0);
            User officer = sb.subOfficers().get(0);

            Loan loan = createLoanWithSchedule(sf, sb.bank(), branch, officer,
                    new BigDecimal("30000"), new BigDecimal("10.0000"), 4,
                    LocalDate.now().minusMonths(6), LoanStatus.PAID,
                    sf.collaterals().get(1), // LIVESTOCK collateral (will be released)
                    "Short-term fattening & livestock feed loan");
            recordInstallmentPayments(loan, branch, officer, 4, "CASH", "TXN-PAID-" + (i + 1));
            loan.setStatus(LoanStatus.PAID);
            loanRepository.save(loan);

            CollateralAsset col = sf.collaterals().get(1);
            col.setStatus(CollateralStatus.FREE);
            collateralAssetRepository.save(col);
            List<LoanCollateral> lockedCols = loanCollateralRepository.findByLoanId(loan.getId());
            for (LoanCollateral lc : lockedCols) {
                lc.setStatus(LoanCollateralStatus.RELEASED);
                lc.setReleasedAt(LocalDateTime.now().minusDays(10));
                loanCollateralRepository.save(lc);
            }
        }

        // 2 DEFAULTED loans (farmers 3, 19 -> overdue past schedules)
        int[] defaultedIndices = {3, 19};
        for (int i = 0; i < defaultedIndices.length; i++) {
            SeededFarmer sf = allFarmers.get(defaultedIndices[i]);
            SeededBank sb = banks.get((i + 2) % banks.size());
            BankBranch branch = sb.subBranches().get(1);
            User officer = sb.subOfficers().get(1);

            Loan loan = createLoanWithSchedule(sf, sb.bank(), branch, officer,
                    new BigDecimal("52000"), new BigDecimal("12.0000"), 4,
                    LocalDate.now().minusMonths(7), LoanStatus.DEFAULTED,
                    sf.collaterals().get(3), // HOUSE collateral locked
                    "Storage warehouse & honey processing equipment credit");
            recordInstallmentPayments(loan, branch, officer, 1, "MOBILE_MONEY", "TXN-DEF-" + (i + 1));

            List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loan.getId());
            for (LoanRepaymentSchedule s : schedules) {
                if (s.getStatus() == InstallmentStatus.PENDING) {
                    s.setStatus(InstallmentStatus.OVERDUE);
                    scheduleRepository.save(s);
                }
            }
        }

        // 5 PENDING applications (1 per bank) for live approval testing
        int[] pendingIndices = {5, 11, 17, 23, 29};
        for (int i = 0; i < pendingIndices.length; i++) {
            SeededFarmer sf = allFarmers.get(pendingIndices[i]);
            SeededBank sb = banks.get(i);
            BankBranch branch = sb.subBranches().get(i % 2);
            loanApplicationRepository.save(LoanApplication.builder()
                    .farmer(sf.farmer())
                    .bank(sb.bank())
                    .branch(branch)
                    .requestedAmount(new BigDecimal(40000 + i * 7500))
                    .purpose("Solar irrigation pump & improved seed package")
                    .applicationDate(LocalDate.now().minusDays(3 + i))
                    .status(LoanApplicationStatus.PENDING)
                    .build());
        }

        // 2 REJECTED applications
        int[] rejectedIndices = {9, 25};
        for (int i = 0; i < rejectedIndices.length; i++) {
            SeededFarmer sf = allFarmers.get(rejectedIndices[i]);
            SeededBank sb = banks.get((i + 1) % banks.size());
            BankBranch branch = sb.subBranches().get(0);
            loanApplicationRepository.save(LoanApplication.builder()
                    .farmer(sf.farmer())
                    .bank(sb.bank())
                    .branch(branch)
                    .requestedAmount(new BigDecimal("250000"))
                    .purpose("Heavy machinery acquisition")
                    .applicationDate(LocalDate.now().minusDays(20 + i))
                    .status(LoanApplicationStatus.REJECTED)
                    .reviewedBy(sb.subOfficers().get(0))
                    .reviewedAt(LocalDateTime.now().minusDays(18 + i))
                    .rejectionReason("Requested amount exceeds branch collateral threshold")
                    .build());
        }
    }

    private Loan createLoanWithSchedule(SeededFarmer sf, Bank bank, BankBranch branch, User officer,
                                        BigDecimal principal, BigDecimal annualRate, int termMonths,
                                        LocalDate disbursementDate, LoanStatus status,
                                        CollateralAsset collateral, String purpose) {
        LoanApplication app = loanApplicationRepository.save(LoanApplication.builder()
                .farmer(sf.farmer())
                .bank(bank)
                .branch(branch)
                .requestedAmount(principal)
                .purpose(purpose)
                .applicationDate(disbursementDate.minusDays(5))
                .status(LoanApplicationStatus.APPROVED)
                .reviewedBy(officer)
                .reviewedAt(disbursementDate.minusDays(2).atTime(10, 30))
                .build());

        BigDecimal totalInterest = principal
                .multiply(annualRate.divide(HUNDRED, 8, RoundingMode.HALF_UP))
                .multiply(BigDecimal.valueOf(termMonths))
                .divide(TWELVE, 2, RoundingMode.HALF_UP);
        BigDecimal totalPayable = principal.add(totalInterest).setScale(2, RoundingMode.HALF_UP);

        Loan loan = loanRepository.save(Loan.builder()
                .application(app)
                .farmer(sf.farmer())
                .bank(bank)
                .originatingBranch(branch)
                .approvedAmount(principal.setScale(2, RoundingMode.HALF_UP))
                .interestRate(annualRate)
                .loanTermMonths(termMonths)
                .disbursementDate(disbursementDate)
                .dueDate(disbursementDate.plusMonths(termMonths))
                .totalPayable(totalPayable)
                .paidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .outstandingBalance(totalPayable)
                .status(status)
                .approvedBy(officer)
                .build());

        BigDecimal basePrincipal = principal.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
        BigDecimal baseInterest = totalInterest.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
        BigDecimal remPrincipal = principal;
        BigDecimal remInterest = totalInterest;

        for (int m = 1; m <= termMonths; m++) {
            BigDecimal instP = (m == termMonths) ? remPrincipal : basePrincipal;
            BigDecimal instI = (m == termMonths) ? remInterest : baseInterest;
            remPrincipal = remPrincipal.subtract(instP);
            remInterest = remInterest.subtract(instI);

            scheduleRepository.save(LoanRepaymentSchedule.builder()
                    .loan(loan)
                    .installmentNumber(m)
                    .dueDate(disbursementDate.plusMonths(m))
                    .principalAmount(instP)
                    .interestAmount(instI)
                    .totalAmount(instP.add(instI))
                    .paidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .status(InstallmentStatus.PENDING)
                    .build());
        }

        collateral.setStatus(CollateralStatus.LOCKED);
        collateralAssetRepository.save(collateral);
        loanCollateralRepository.save(LoanCollateral.builder()
                .loan(loan)
                .collateralAsset(collateral)
                .lockedValue(collateral.getCurrentValue())
                .lockedAt(disbursementDate.atTime(14, 0))
                .status(LoanCollateralStatus.LOCKED)
                .build());

        return loan;
    }

    private void recordInstallmentPayments(Loan loan, BankBranch branch, User officer,
                                           int paidInstallments, String method, String refPrefix) {
        List<LoanRepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loan.getId());
        int count = Math.min(paidInstallments, schedules.size());
        BigDecimal totalPaid = loan.getPaidAmount();

        for (int i = 0; i < count; i++) {
            LoanRepaymentSchedule sch = schedules.get(i);
            BigDecimal amt = sch.getTotalAmount();
            Repayment rep = repaymentRepository.save(Repayment.builder()
                    .loan(loan)
                    .receivedAtBranch(branch)
                    .acceptedBy(officer)
                    .amount(amt)
                    .paymentDate(sch.getDueDate().atTime(11, 15))
                    .paymentMethod(method)
                    .referenceNumber(refPrefix + "-M" + sch.getInstallmentNumber())
                    .notes("Scheduled installment #" + sch.getInstallmentNumber() + " collected")
                    .build());

            allocationRepository.save(RepaymentAllocation.builder()
                    .repayment(rep)
                    .schedule(sch)
                    .allocatedAmount(amt)
                    .build());

            sch.setPaidAmount(amt);
            sch.setStatus(InstallmentStatus.PAID);
            scheduleRepository.save(sch);
            totalPaid = totalPaid.add(amt);
        }

        loan.setPaidAmount(totalPaid);
        BigDecimal outstanding = loan.getTotalPayable().subtract(totalPaid);
        loan.setOutstandingBalance(outstanding.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : outstanding);
        loanRepository.save(loan);
    }

    private void seedMarketPricesAndSuggestions(Region region, Woreda woreda,
                                                List<SeededKebele> kebeles, User superAdmin) {
        if (!marketPriceRepository.findByWoredaId(woreda.getId()).isEmpty()) {
            return;
        }
        String[][] priceSpecs = {
                {"White Teff", "CROP", "QUINTAL", "11800"},
                {"Maize", "CROP", "QUINTAL", "5400"},
                {"Finger Millet", "CROP", "QUINTAL", "6200"},
                {"Rice (Fogera)", "CROP", "QUINTAL", "9600"},
                {"White Honey", "HONEY", "KG", "880"},
                {"Local Ox", "LIVESTOCK", "HEAD", "34500"},
                {"Dairy Cow (Crossbred)", "LIVESTOCK", "HEAD", "48000"},
                {"Sheep", "LIVESTOCK", "HEAD", "6800"},
                {"Layer Chicken", "LIVESTOCK", "BIRD", "520"},
                {"Modern Beehive", "EQUIPMENT", "UNIT", "4600"}
        };

        for (int i = 0; i < priceSpecs.length; i++) {
            String[] p = priceSpecs[i];
            BigDecimal currentPrice = new BigDecimal(p[3]).setScale(2, RoundingMode.HALF_UP);
            MarketPrice mp = marketPriceRepository.save(MarketPrice.builder()
                    .itemName(p[0])
                    .category(p[1])
                    .unit(p[2])
                    .price(currentPrice)
                    .currency("ETB")
                    .region(region)
                    .woreda(woreda)
                    .updatedBy(superAdmin)
                    .build());

            if (i < 4) {
                BigDecimal oldPrice = currentPrice.subtract(new BigDecimal("450"));
                marketPriceHistoryRepository.save(MarketPriceHistory.builder()
                        .marketPrice(mp)
                        .oldPrice(oldPrice)
                        .newPrice(currentPrice)
                        .changedBy(superAdmin)
                        .changedAt(LocalDateTime.now().minusDays(12 - i))
                        .reason("Bahir Dar weekly market survey adjustment")
                        .build());
            }
        }

        // Price suggestions from DAs
        SeededKebele k1 = kebeles.get(0);
        SeededKebele k2 = kebeles.get(1);
        SeededKebele k3 = kebeles.get(2);
        SeededKebele k4 = kebeles.get(3);

        priceSuggestionRepository.save(PriceSuggestion.builder()
                .itemName("White Teff").category("CROP").unit("QUINTAL")
                .suggestedPrice(new BigDecimal("12400.00"))
                .suggestedBy(k1.daUser()).kebele(k1.kebele())
                .status(PriceSuggestionStatus.PENDING)
                .build());
        priceSuggestionRepository.save(PriceSuggestion.builder()
                .itemName("White Honey").category("HONEY").unit("KG")
                .suggestedPrice(new BigDecimal("950.00"))
                .suggestedBy(k2.daUser()).kebele(k2.kebele())
                .status(PriceSuggestionStatus.PENDING)
                .build());
        priceSuggestionRepository.save(PriceSuggestion.builder()
                .itemName("Rice (Fogera)").category("CROP").unit("QUINTAL")
                .suggestedPrice(new BigDecimal("9600.00"))
                .suggestedBy(k3.daUser()).kebele(k3.kebele())
                .status(PriceSuggestionStatus.APPROVED)
                .adminComment("Verified at Bahir Dar regional market")
                .reviewedBy(superAdmin).reviewedAt(LocalDateTime.now().minusDays(5))
                .build());
        priceSuggestionRepository.save(PriceSuggestion.builder()
                .itemName("Local Ox").category("LIVESTOCK").unit("HEAD")
                .suggestedPrice(new BigDecimal("55000.00"))
                .suggestedBy(k4.daUser()).kebele(k4.kebele())
                .status(PriceSuggestionStatus.REJECTED)
                .adminComment("Above seasonal ceiling; keep standard 34,500 ETB")
                .reviewedBy(superAdmin).reviewedAt(LocalDateTime.now().minusDays(7))
                .build());
    }

    private void seedTransfersNotificationsAndAudits(List<SeededKebele> kebeles, List<SeededBank> banks, User superAdmin) {
        SeededKebele zenzelma = kebeles.get(0);
        SeededKebele tisAbay = kebeles.get(1);
        SeededKebele meshenti = kebeles.get(2);
        SeededKebele sebatamit = kebeles.get(3);
        SeededKebele yibab = kebeles.get(4);

        // 1 Pending transfer request (keeps farmer in Zenzelma until approved -> 5 farmers per Kebele)
        Farmer pendingFarmer = zenzelma.farmers().get(4).farmer();
        transferRepository.save(FarmerTransfer.builder()
                .farmer(pendingFarmer)
                .oldKebele(zenzelma.kebele())
                .newKebele(yibab.kebele())
                .oldDa(zenzelma.daUser())
                .newDa(yibab.daUser())
                .requestedBy(zenzelma.daUser())
                .requestDate(LocalDateTime.now().minusDays(2))
                .status(TransferStatus.PENDING)
                .reason("Farmer requested transfer closer to Yibab irrigation canal")
                .build());

        // 1 Rejected transfer request (shows transfer history while preserving 5 farmers per Kebele)
        Farmer rejectedTransferFarmer = sebatamit.farmers().get(4).farmer();
        transferRepository.save(FarmerTransfer.builder()
                .farmer(rejectedTransferFarmer)
                .oldKebele(sebatamit.kebele())
                .newKebele(meshenti.kebele())
                .oldDa(sebatamit.daUser())
                .newDa(meshenti.daUser())
                .requestedBy(sebatamit.daUser())
                .approvedBy(superAdmin)
                .requestDate(LocalDateTime.now().minusDays(12))
                .approvalDate(LocalDateTime.now().minusDays(10))
                .status(TransferStatus.REJECTED)
                .reason("Farmer still holds active loan collateral registered under Sebatamit")
                .build());

        // Announcements
        announcementRepository.save(Announcement.builder()
                .title("Bahir Dar Meher 2026 Farmer Data Drive")
                .message("All 6 Bahir Dar Zuria Kebeles have completed initial digital registration and collateral verification.")
                .createdBy(superAdmin)
                .startDate(LocalDateTime.now().minusDays(14))
                .endDate(LocalDateTime.now().plusDays(45))
                .isDeleted(false)
                .build());
        announcementRepository.save(Announcement.builder()
                .title("DA Weekly Market Price Verification")
                .message("Development Agents should submit updated Teff, Maize, and Honey prices every Friday before 4:00 PM.")
                .createdBy(superAdmin)
                .targetRole(RoleName.DA)
                .targetKebele(zenzelma.kebele())
                .startDate(LocalDateTime.now().minusDays(5))
                .endDate(LocalDateTime.now().plusDays(30))
                .isDeleted(false)
                .build());
        announcementRepository.save(Announcement.builder()
                .title("Seasonal Agricultural Loan Appraisal Policy")
                .message("Sub-branch credit officers should lock verified Land or Livestock collateral before disbursing working capital loans.")
                .createdBy(superAdmin)
                .targetRole(RoleName.BANK_SUB_OFFICER)
                .targetBankId(banks.get(0).bank().getId())
                .startDate(LocalDateTime.now().minusDays(3))
                .endDate(LocalDateTime.now().plusDays(60))
                .isDeleted(false)
                .build());

        // Notifications
        if (superAdmin != null) {
            notificationRepository.save(Notification.builder()
                    .user(superAdmin)
                    .title("Pending Kebele Transfer Request")
                    .message("DA Abebe Worku requested transfer of a farmer from Zenzelma to Yibab.")
                    .notificationType("TRANSFER_REQUEST")
                    .relatedEntityType("FARMER")
                    .relatedEntityId(pendingFarmer.getId())
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            notificationRepository.save(Notification.builder()
                    .user(superAdmin)
                    .title("New Market Price Suggestions")
                    .message("2 new price suggestions from Zenzelma and Tis Abay are awaiting review.")
                    .notificationType("PRICE_SUGGESTION")
                    .isRead(false)
                    .isDeleted(false)
                    .build());
        }
        for (SeededKebele sk : kebeles) {
            notificationRepository.save(Notification.builder()
                    .user(sk.daUser())
                    .title("Kebele Portfolio Ready")
                    .message("5 farmers with complete Land, Livestock, Beehive, House, and Equipment records are active in " + sk.kebele().getName() + ".")
                    .notificationType("SYSTEM_INFO")
                    .isRead(false)
                    .isDeleted(false)
                    .build());
        }
        for (SeededBank sb : banks) {
            notificationRepository.save(Notification.builder()
                    .user(sb.superOfficer())
                    .title("Pending Agricultural Loan Application")
                    .message("A new farmer loan application at " + sb.bank().getBankName() + " is ready for branch review.")
                    .notificationType("LOAN_APPLICATION")
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            for (User sub : sb.subOfficers()) {
                notificationRepository.save(Notification.builder()
                        .user(sub)
                        .title("Active Sub-Branch Loan Portfolio")
                        .message("Active loan schedules and repayment tracking are live for your sub-branch.")
                        .notificationType("LOAN_UPDATE")
                        .isRead(true)
                        .isDeleted(false)
                        .build());
            }
        }

        // Backup, Sync & Audit sample records
        backupRecordRepository.save(BackupRecord.builder()
                .fileName("agrifin-bahirdar-seed-2026-12.sql")
                .filePath("/backups/agrifin-bahirdar-seed-2026-12.sql")
                .backupType("FULL_SNAPSHOT")
                .backupSize(2489100L)
                .createdBy(superAdmin)
                .status(BackupStatus.COMPLETED)
                .isDeleted(false)
                .build());

        Map<String, Object> syncPayload = new LinkedHashMap<>();
        syncPayload.put("kebeleCode", tisAbay.kebele().getKebeleCode());
        syncPayload.put("farmersSynced", 5);
        syncRecordRepository.save(SyncRecord.builder()
                .user(tisAbay.daUser())
                .deviceId("ANDROID-TABLET-BDR-02")
                .operationType(SyncOperationType.CREATE)
                .entityName("Farmer")
                .entityId(tisAbay.farmers().get(0).farmer().getId())
                .payload(syncPayload)
                .status(SyncStatus.SYNCED)
                .retryCount(0)
                .syncedAt(LocalDateTime.now().minusHours(4))
                .build());

        Map<String, Object> auditValues = new LinkedHashMap<>();
        auditValues.put("kebeles", 6);
        auditValues.put("farmers", 30);
        auditValues.put("banks", 5);
        auditValues.put("branches", 15);
        auditLogRepository.save(AuditLog.builder()
                .user(superAdmin)
                .action("DEMO_SEED")
                .entityName("SystemPortfolio")
                .newValues(auditValues)
                .ipAddress("127.0.0.1")
                .isDeleted(false)
                .build());
    }
}
