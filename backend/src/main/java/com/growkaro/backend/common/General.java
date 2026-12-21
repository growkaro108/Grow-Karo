package com.growkaro.backend.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.growkaro.backend.DRO.ReceiveSchemeData;
import com.growkaro.backend.DRO.UserRegister;
import com.growkaro.backend.DTO.CustomerIdCodec;
import com.growkaro.backend.DTO.Payee;
import com.growkaro.backend.DTO.UserRequest;
import com.growkaro.backend.entity.BankDetails;
import com.growkaro.backend.entity.DailyDeposit;
import com.growkaro.backend.entity.Recipient;
import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.Transaction;
import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.UserScheme;
import com.growkaro.backend.entity.UserSchemeProfitLedger;
import com.growkaro.backend.entity.UserSchemeReedemLedger;
import com.growkaro.backend.entity.UserSchemeReedemLedger.RedeemType;
import com.growkaro.backend.entity.UserSchemeReedemLedger.ReedeemStatus;
import com.growkaro.backend.enums.UserSchemeStatus;
import com.growkaro.backend.repository.ReedemLedgerRepository;
import com.growkaro.backend.repository.SchemeRepository;
import com.growkaro.backend.repository.UserRepository;
import com.growkaro.backend.security.JwtService;
import com.growkaro.backend.service.RedisService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class General {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Set<RedeemType> PENSION_PRINCIPAL_REDEMPTION_TYPES = EnumSet.of(
            RedeemType.FULL_REDEEM,
            RedeemType.PARTIAL_REDEEM,
            RedeemType.PREMATURE_WITHDRAWAL,
            RedeemType.MATURITY_WITHDRAWAL);
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final int DEFAULT_PAGE_SIZE = 5;
    @Value("${frontend.url}")
    private String baseUrl;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReedemLedgerRepository reedemLedgerRepository;

    @Autowired
    private SchemeRepository schemeRepository;

    public boolean isValidId(String id) {
        Pattern idPattern = Pattern.compile("^GKUSID\\d{14}$");
        Pattern newidPattern = Pattern.compile("^GKUID\\d{14}$");
        if (id == null) {
            return false;
        }
        return idPattern.matcher(id).matches() || newidPattern.matcher(id).matches();
    }

    public boolean validateEmail(String email) {
        return email != null && !email.trim().isEmpty() && email.length() <= 100
                && EMAIL_PATTERN.matcher(email).matches();
    }

    public boolean validatePassword(String password) {
        // password should be at least 8 characters long and at most 64 characters long
        // password should contain at least one uppercase letter
        // password should contain at least one lowercase letter
        // password should contain at least one digit
        // password should contain at least one special character
        // password should not contain any whitespace
        Pattern PASSWORD_PATTERN = Pattern
                .compile("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*(),.?\":{}|<>])(?=\\S+$).{8,64}$");
        return password != null && PASSWORD_PATTERN.matcher(password).matches();
    }

    public boolean isValidSchemeId(String schemeId) {
        Pattern pattern = Pattern.compile("^GKSID\\d{14}$");
        return pattern.matcher(schemeId).matches();

    }

    public boolean isValidUserSchemeId(String userSchemeId) {
        Pattern pattern = Pattern.compile("^GKUSID\\d{14}$");
        return pattern.matcher(userSchemeId).matches();

    }

    @Cacheable(value = "schemes", key = "#p0")
    public Scheme getSchemeById(String schemeId) {
        if (schemeId == null || schemeId.isBlank() || !isValidSchemeId(schemeId)) {
            return null;
        }
        return schemeRepository.findById(schemeId).orElse(null);
    }

    @Cacheable(value = "users", key = "#p0")
    public User getUserById(String userId) {
        if (userId == null || userId.isBlank() || !isValidId(userId)) {
            return null;
        }
        return userRepository.findById(userId).orElse(null);
    }

    // generate exactly 6 digit otp
    public String generate6DigitOTP() {
        Random rand = new Random();
        int number = 100000 + rand.nextInt(900000);
        return String.valueOf(number);
    }

    private final java.util.concurrent.atomic.AtomicLong lastIdTimestamp = new java.util.concurrent.atomic.AtomicLong(
            0);

    public synchronized String generateUserId() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        LocalDateTime currentTime = LocalDateTime.now(zone);
        long now = currentTime.toEpochSecond(zone.getRules().getOffset(currentTime));
        long idTimestamp = lastIdTimestamp.updateAndGet(previous -> Math.max(now, previous + 1));
        LocalDateTime idTime = LocalDateTime.ofInstant(Instant.ofEpochSecond(idTimestamp), zone);
        return "GKUID" + idTime.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }

    public LocalDate parseDob(String dobStr) {
        if (dobStr == null || dobStr.isBlank()) {
            return null;
        }
        dobStr = dobStr.trim();
        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE, // yyyy-MM-dd
                DateTimeFormatter.ofPattern("dd-MM-yyyy"),
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d-M-yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy"));
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(dobStr, formatter);
            } catch (Exception ignored) {
            }
        }
        throw new IllegalArgumentException(
                "Invalid date format for DOB: " + dobStr + ". Expected YYYY-MM-DD or DD-MM-YYYY");
    }

    public UserRegister toUserRegister(Map<String, Object> payload) {
        String name = stringValue(payload.get("name"));
        if (name == null) {
            String firstName = stringValue(payload.get("firstName"));
            String lastName = stringValue(payload.get("lastName"));
            name = String.join(" ", firstName == null ? "" : firstName, lastName == null ? "" : lastName).trim();
            if (name.isBlank()) {
                name = null;
            }
        }

        String passwordHash = stringValue(payload.get("passwordHash"));
        if (passwordHash == null) {
            passwordHash = stringValue(payload.get("password"));
        }

        Map<String, Object> guardian = asMap(payload.get("guardian"));
        if (guardian == null) {
            String gName = stringValue(payload.get("guardian.name"));
            if (gName == null)
                gName = stringValue(payload.get("guardianName"));
            String gRel = stringValue(payload.get("guardian.relation"));
            if (gRel == null)
                gRel = stringValue(payload.get("guardianRelation"));
            if (gName != null || gRel != null) {
                guardian = new LinkedHashMap<>();
                if (gName != null)
                    guardian.put("name", gName);
                if (gRel != null)
                    guardian.put("relation", gRel);
            }
        }

        Map<String, Object> address = asMap(payload.get("address"));
        if (address == null) {
            String street = stringValue(payload.get("address.street"));
            if (street == null)
                street = stringValue(payload.get("street"));
            String village = stringValue(payload.get("address.village"));
            if (village == null)
                village = stringValue(payload.get("village"));
            String city = stringValue(payload.get("address.city"));
            if (city == null)
                city = stringValue(payload.get("city"));
            String state = stringValue(payload.get("address.state"));
            if (state == null)
                state = stringValue(payload.get("state"));
            String pincode = stringValue(payload.get("address.pincode"));
            if (pincode == null)
                pincode = stringValue(payload.get("pincode"));
            if (street != null || village != null || city != null || state != null || pincode != null) {
                address = new LinkedHashMap<>();
                if (street != null)
                    address.put("street", street);
                if (village != null)
                    address.put("village", village);
                if (city != null)
                    address.put("city", city);
                if (state != null)
                    address.put("state", state);
                if (pincode != null)
                    address.put("pincode", pincode);
            }
        }

        Object addressValue = payload.get("address");
        String fullAddress = addressValue instanceof String ? stringValue(addressValue) : null;
        if (fullAddress == null && address != null) {
            List<String> addressParts = new ArrayList<>();
            for (String key : List.of("street", "village", "city", "state", "pincode")) {
                String part = stringValue(address.get(key));
                if (part != null) {
                    addressParts.add(part);
                }
            }
            fullAddress = String.join(", ", addressParts);
        }

        Map<String, Object> nominee = asMap(payload.get("nominee"));
        if (nominee == null) {
            String nName = stringValue(payload.get("nominee.name"));
            if (nName == null)
                nName = stringValue(payload.get("nomineeName"));
            String nAadhar = stringValue(payload.get("nominee.aadharNo"));
            if (nAadhar == null)
                nAadhar = stringValue(payload.get("nomineeAadharNo"));
            String nPhone = stringValue(payload.get("nominee.mobileNo"));
            if (nPhone == null)
                nPhone = stringValue(payload.get("nomineeMobileNo"));
            if (nPhone == null)
                nPhone = stringValue(payload.get("nominee.phone"));
            String nRel = stringValue(payload.get("nominee.relation"));
            if (nRel == null)
                nRel = stringValue(payload.get("nomineeRelation"));
            if (nName != null || nAadhar != null || nPhone != null || nRel != null) {
                nominee = new LinkedHashMap<>();
                if (nName != null)
                    nominee.put("name", nName);
                if (nAadhar != null)
                    nominee.put("aadharNo", nAadhar);
                if (nPhone != null)
                    nominee.put("mobileNo", nPhone);
                if (nRel != null)
                    nominee.put("relation", nRel);
            }
        }

        return new UserRegister(
                name,
                stringValue(payload.get("email")),
                stringValue(payload.get("phone")),
                passwordHash,
                stringValue(payload.get("dob")),
                stringValue(payload.get("maritalStatus")),
                stringValue(payload.get("aadharNo")),
                guardian,
                address,
                nominee,
                stringValue(payload.get("bankName")),
                stringValue(payload.get("accountHolderName")),
                stringValue(payload.get("accountNumber")),
                stringValue(payload.get("ifscCode")),
                fullAddress);
    }

    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> converted = new LinkedHashMap<>();
            map.forEach((key, val) -> converted.put(String.valueOf(key), val));
            return converted;
        }
        return null;
    }

    public String stringValue(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }

    public Integer intValue(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : Integer.parseInt(text);
    }

    public Map<String, Object> response(String status, String message, Object data) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", status);
        response.put("message", message);
        response.put("data", data != null ? data : Map.of());
        return response;
    }

    public Scheme toScheme(ReceiveSchemeData schemeData) {
        Scheme scheme = new Scheme();
        scheme.setSchemeName(schemeData.schemeName());
        scheme.setSchemeCategory(schemeData.schemeCategory().toUpperCase(Locale.ROOT));
        scheme.setSchemeDetails(schemeData.schemeDetails());
        scheme.setPayoutFrequency(schemeData.payoutFrequency());

        String planType = schemeData.planType();
        boolean usesMonthTenure = "SIP".equalsIgnoreCase(planType)
                || "PENSION".equalsIgnoreCase(planType)
                || "DAILY_DEPOSIT".equalsIgnoreCase(planType);
        Integer tenureMonths = schemeData.tenureMonths();

        if (usesMonthTenure && tenureMonths != null) {
            // Use the scheme start date, or today if it is not provided
            LocalDate start = schemeData.startDate() != null
                    ? schemeData.startDate()
                    : LocalDate.now();
            int tenureDays = (int) ChronoUnit.DAYS.between(start, start.plusMonths(tenureMonths));
            scheme.setTenure(tenureDays);
            scheme.setTenureMonths(tenureMonths);
        } else {
            scheme.setTenure(schemeData.tenure());
        }

        scheme.setStartDate(schemeData.startDate());
        scheme.setEndDate(schemeData.endDate());
        scheme.setMinimumAmount(schemeData.minimumAmount());
        scheme.setMaximumAmount(schemeData.maximumAmount());
        scheme.setStatus(schemeData.status());
        scheme.setRiskLevel(schemeData.riskLevel());
        scheme.setProfitPercentage(schemeData.profitPercentage());
        scheme.setMaxInvestorsAllowed(schemeData.maxInvestorsAllowed());
        scheme.setTerms(new ArrayList<>(schemeData.terms()));
        scheme.setPlanType(schemeData.planType());
        scheme.setSipFrequency(schemeData.sipFrequency());
        scheme.setSipAmount(schemeData.sipAmount());
        scheme.setCreatedBy(adminName());
        return scheme;
    }

    public <T> void applyIfChanged(T newValue, T oldValue, Consumer<T> setter) {
        if (newValue != null && !newValue.equals(oldValue)) {
            setter.accept(newValue);
        }
    }

    public LocalDate calculateMaturityDate(LocalDateTime startDate, int tenure) {
        LocalDate date = startDate.toLocalDate();

        if (tenure == 730 || tenure == 731) {
            return date.plusYears(2);
        } else if (tenure == 365 || tenure == 366) {
            return date.plusYears(1);
        } else if (tenure >= 180 && tenure <= 183) {
            return date.plusMonths(6);
        } else if (tenure == 90) {
            return date.plusMonths(3);
        } else
            return date.plusDays(tenure);

    }

    public BigDecimal calculateProfit(BigDecimal paidAmount, Double profitpercentage, BigDecimal minimumAmount) {
        if (paidAmount == null || paidAmount.compareTo(minimumAmount) < 0) {
            throw new IllegalArgumentException("Paid amount must be greater than or equal to minimum amount");
        }
        if (profitpercentage == null || profitpercentage < 0) {
            throw new IllegalArgumentException("Profit percentage must be zero or greater");
        }
        BigDecimal profit = paidAmount.multiply(BigDecimal.valueOf(profitpercentage / 100));
        return profit.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculatePensionMonthlyInterestAmount(BigDecimal principal, Double monthlyInterestPercentage) {
        if (principal == null || principal.signum() < 0 || monthlyInterestPercentage == null
                || !Double.isFinite(monthlyInterestPercentage) || monthlyInterestPercentage < 0) {
            throw new IllegalArgumentException("Valid principal and monthly interest percentage are required");
        }
        return principal.multiply(BigDecimal.valueOf(monthlyInterestPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculatePensionInterestAmount(
            BigDecimal principal,
            Double monthlyInterestPercentage,
            int months) {
        if (months < 0) {
            throw new IllegalArgumentException("Pension term cannot be negative");
        }
        return calculatePensionMonthlyInterestAmount(principal, monthlyInterestPercentage)
                .multiply(BigDecimal.valueOf(months));
    }

    public int fequencyToMonths(String frequency, int tenure) {
        // tenure to months conversion is not straightforward, as tenure is in days. We
        // need to determine how many months are represented by the given frequency. For
        // example, if the frequency is "monthly", then each period represents 1 month.
        // If it's "quarterly", then each period represents 3 months, and so on.
        int months = Math.floorDiv(tenure, 30); // approximate conversion of tenure in days to months, assuming 30 days
                                                // per month. This is a simplification and may not be accurate for all
                                                // cases.
        if (frequency == null || frequency.isBlank()) {
            throw new IllegalArgumentException("Frequency is required");
        }
        String key = frequency.trim().toLowerCase(Locale.ROOT).replaceAll("[-_\\s]+", " ");
        return switch (key) {
            case "monthly" -> months;
            case "quarterly" -> months / 3;
            case "half yearly", "halfyearly" -> months / 2;
            case "yearly", "annually" -> months / 12;
            default -> throw new IllegalArgumentException("Unknown frequency: " + frequency);
        };
    }

    public int resolvePeriodDays(LocalDateTime enrollmentDay, String payoutFrequency, int tenure) {
        if (payoutFrequency == null || payoutFrequency.isBlank()) {
            throw new IllegalArgumentException("Payout frequency is required");
        }
        if (enrollmentDay == null) {
            throw new IllegalArgumentException("Enrollment day is required");
        }

        // Normalize: trim, lowercase, treat hyphens/underscores/multiple spaces as a
        // single space
        String key = payoutFrequency.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[-_\\s]+", " ");

        return switch (key) {
            case "21 days", "21 day", "21days" -> 21;
            case "monthly" -> (int) ChronoUnit.DAYS.between(
                    enrollmentDay.toLocalDate(), enrollmentDay.toLocalDate().plusMonths(1));
            case "quarterly" -> (int) ChronoUnit.DAYS.between(
                    enrollmentDay.toLocalDate(), enrollmentDay.toLocalDate().plusMonths(3));
            case "half yearly", "halfyearly" -> (int) ChronoUnit.DAYS.between(
                    enrollmentDay.toLocalDate(), enrollmentDay.toLocalDate().plusMonths(6));
            case "yearly", "annually" -> (int) ChronoUnit.DAYS.between(
                    enrollmentDay.toLocalDate(), enrollmentDay.toLocalDate().plusYears(1));
            case "tenure complete", "tenurecomplete" -> {
                if (tenure <= 0) {
                    throw new IllegalArgumentException("Tenure must be positive for tenure-complete payout");
                }
                yield tenure;
            }
            default -> throw new IllegalArgumentException("Unknown payout frequency: " + payoutFrequency);
        };
    }

    public LocalDate calculateNextPayoutDate(LocalDateTime enrollmentDate, String payoutFrequency, int tenure) {
        int periodDays = resolvePeriodDays(enrollmentDate, payoutFrequency, tenure);
        // convert to local date
        LocalDate enrollmentLocalDate = enrollmentDate.toLocalDate();
        return enrollmentLocalDate.plusDays(periodDays);
    }

    public UserRequest toUserRequest(UserScheme us) {
        Scheme s = us.getScheme();
        User u = us.getUser();
        return new UserRequest(us.getUserSchemeId(), us.getPaidAmount(), us.getEnrollmentDate(),
                us.getIsApproved(),
                us.getRequestDate(), us.getBondImageURL(), us.getBondNumber(), s.getSchemeName(), u.getName(),
                u.getEmail(), u.getPhone(), s.getPlanType(),
                us.getContractTotalInterestPercentage() == null
                        ? s.getProfitPercentage()
                        : us.getContractTotalInterestPercentage(),
                s.getTenureMonths(),
                s.getMinimumAmount());
    }

    public LocalDate getCurrentDate() {
        return LocalDate.now(ZoneId.of("Asia/Kolkata"));
    }

    public LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
    }

    public String generateResetLink(String userId) {
        return baseUrl + "/reset/" + userId + "_user";
    }

    public String loginUrl() {
        return baseUrl + "/auth";
    }

    public String generateResetLinkForRemitter(String remitterId) {
        return baseUrl + "/reset/" + remitterId + "_rem";
    }

    public Payee toPayee(Transaction request) {
        BankDetails bd = request.getBankDetails();
        return new Payee(
                request.getId(),
                request.getUser().getName(),
                request.getAmount().toPlainString(),
                request.getUpdatedAt().format(DATE_FORMATTER),
                request.getProofUrl() != null && !request.getProofUrl().isBlank() ? request.getProofUrl()
                        : null,
                request.getSettlementDate() != null
                        ? request.getSettlementDate().format(DATE_FORMATTER)
                        : "Not Yet Settled",
                bd != null ? bd.getAccountHolderName() : null,
                bd != null ? bd.getBankName() : null,
                bd != null ? bd.getAccountNumber() : null,
                bd != null ? bd.getIfscCode() : null,
                request.getCreatedAt().format(DATE_FORMATTER),
                request.getPaymentMode(),
                request.getTransactionReference());
    }

    public Recipient toRecipient(List<Transaction> userTransactions) {
        Transaction latest = userTransactions.get(0); // newest, per the pre-sorted query
        User user = latest.getUser();

        List<Recipient.Transfer> transfers = userTransactions.stream()
                .map(t -> new Recipient.Transfer(
                        t.getId(),
                        t.getAmount(),
                        t.getCreatedAt(),
                        t.getBankDetails().getBankName(),
                        t.getBankDetails().getAccountNumber(),
                        t.getBankDetails().getIfscCode(),
                        t.getBankDetails().getAccountHolderName()))
                .toList();

        return new Recipient(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                transfers);
    }

    public String generateToken(String userId, String email, String role) {
        return jwtService.generateToken(userId, email, role);
    }

    public String adminName() {
        Object adminName = redisService.getValue("malik");
        if (adminName == null || adminName.toString().isBlank()) {
            return null;
        }
        return adminName.toString();
    }

    public String adminId() {
        Object id = redisService.getValue("malikID");
        if (id == null || id.toString().isBlank()) {
            return "Admin";
        }
        return id.toString();
    }

    public BigDecimal countProfit(List<UserSchemeProfitLedger> profitLedger) {
        return profitLedger.stream()
                .map(UserSchemeProfitLedger::getProfitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal countReedem(List<UserSchemeReedemLedger> reedemLedgers) {
        return reedemLedgers.stream()
                .filter(reedemLedger -> reedemLedger.getStatus() == UserSchemeReedemLedger.ReedeemStatus.COMPLETED)
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal countPensionInterestRedeemed(UserScheme bond) {
        BigDecimal ledgerPaid = bond.getProfitLedger().stream()
                .filter(UserSchemeProfitLedger::isPaid)
                .map(UserSchemeProfitLedger::getProfitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestRedemptions = bond.getReedemLedger().stream()
                .filter(ledger -> ledger.getRedeemType() == RedeemType.INTEREST_REDEEM
                        && ledger.getStatus() != ReedeemStatus.REJECTED)
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ledgerPaid.max(interestRedemptions);
    }

    public BigDecimal countCompletedPensionInterestRedeemed(UserScheme bond) {
        BigDecimal ledgerPaid = bond.getProfitLedger().stream()
                .filter(UserSchemeProfitLedger::isPaid)
                .map(UserSchemeProfitLedger::getProfitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal completedRedemptions = bond.getReedemLedger().stream()
                .filter(ledger -> ledger.getStatus() == ReedeemStatus.COMPLETED
                        && ledger.getRedeemType() == RedeemType.INTEREST_REDEEM)
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ledgerPaid.max(completedRedemptions);
    }

    public boolean isPensionPrincipalRedemptionType(RedeemType redeemType) {
        return PENSION_PRINCIPAL_REDEMPTION_TYPES.contains(redeemType);
    }

    private BigDecimal countCompletedPensionPrincipalRedeemed(UserScheme bond) {
        return bond.getReedemLedger().stream()
                .filter(ledger -> ledger.getStatus() == ReedeemStatus.COMPLETED
                        && PENSION_PRINCIPAL_REDEMPTION_TYPES.contains(ledger.getRedeemType()))
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, BigDecimal> countTotalProfitAndRedeemAndFinalAmount(UserScheme us) {

        Map<String, BigDecimal> profit = new HashMap<>();

        BigDecimal totalProfit = us.getProfitLedger().stream()
                .map(UserSchemeProfitLedger::getProfitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal settledProfit = us.getProfitLedger().stream()
                .filter(UserSchemeProfitLedger::isPaid)
                .map(UserSchemeProfitLedger::getProfitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<UserSchemeReedemLedger> reedemLedgers = us.getReedemLedger();

        boolean isPension = "PENSION".equalsIgnoreCase(us.getScheme().getPlanType());
        BigDecimal totalReedem = isPension
                ? countPensionInterestRedeemed(us)
                : reedemLedgers.stream()
                        .filter(reedemLedger -> reedemLedger.getStatus() == ReedeemStatus.COMPLETED
                                || reedemLedger.getRedeemType() == RedeemType.INTEREST_REDEEM)
                        .map(UserSchemeReedemLedger::getRedeemAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add).add(settledProfit);

        BigDecimal schemeRedeem = isPension
                ? countCompletedPensionPrincipalRedeemed(us)
                : reedemLedgers.stream()
                        .filter(reedemLedger -> reedemLedger.getStatus() == ReedeemStatus.COMPLETED
                                && reedemLedger.getRedeemType() == RedeemType.FULL_REDEEM)
                        .map(UserSchemeReedemLedger::getRedeemAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        Set<ReedeemStatus> pendingSchemeRedeemStatus = EnumSet.of(ReedeemStatus.REQUESTED, ReedeemStatus.IN_PROGRESS);

        BigDecimal pendingSchemeRedeem = reedemLedgers.stream()
                .filter(reedemLedger -> (isPension
                        ? PENSION_PRINCIPAL_REDEMPTION_TYPES.contains(reedemLedger.getRedeemType())
                        : reedemLedger.getRedeemType() == RedeemType.FULL_REDEEM)
                        && pendingSchemeRedeemStatus.contains(reedemLedger.getStatus()))
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pendingSchemeInterestRedeem = reedemLedgers.stream()
                .filter(reedemLedger -> reedemLedger
                        .getRedeemType() == UserSchemeReedemLedger.RedeemType.INTEREST_REDEEM
                        && pendingSchemeRedeemStatus.contains(reedemLedger.getStatus()))
                .map(UserSchemeReedemLedger::getRedeemAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netProfit = us.getPaidAmount().add(totalProfit.subtract(totalReedem));

        profit.put("totalProfit", totalProfit);
        profit.put("totalReedem", totalReedem);
        profit.put("netProfit", netProfit);
        profit.put("schemeRedeem", schemeRedeem);
        profit.put("pendingSchemeInterestRedeem", pendingSchemeInterestRedeem);
        profit.put("pendingSchemeRedeem", pendingSchemeRedeem);
        return profit;
    }

    public boolean changeReedemStatus(UserScheme u, BigDecimal amount, ReedeemStatus status) {
        UserSchemeReedemLedger reedemLedger = reedemLedgerRepository
                .findFirstByUserSchemeAndRedeemAmountAndStatusInOrderByIdDesc(
                        u,
                        amount,
                        List.of(ReedeemStatus.REQUESTED, ReedeemStatus.IN_PROGRESS))
                .orElse(null);
        if (reedemLedger == null) {
            log.error("Error in reedem ledger : invalid reedemLedger. userSchemeId={}, amount={}",
                    u.getUserSchemeId(), amount);
            return false;
        }
        reedemLedger.setStatus(status);
        reedemLedgerRepository.save(reedemLedger);
        return true;
    }

    public Pageable pageable(String page) {
        return PageRequest.of(Math.max(parsePage(page), 1) - 1, DEFAULT_PAGE_SIZE);
    }

    private int parsePage(String page) {
        if (page == null || page.isBlank()) {
            return 1;
        }
        try {
            return Integer.parseInt(page);
        } catch (NumberFormatException ex) {
            return 1;
        }
    }

    public BigDecimal calculateMaturityAmount(UserScheme bond) {
        BigDecimal paidAmount = bond.getPaidAmount() != null ? bond.getPaidAmount() : BigDecimal.ZERO;
        if ("PENSION".equalsIgnoreCase(bond.getScheme().getPlanType())) {
            BigDecimal principalRedeemed = bond.getReedemLedger().stream()
                    .filter(entry -> entry.getStatus() == UserSchemeReedemLedger.ReedeemStatus.COMPLETED
                            && PENSION_PRINCIPAL_REDEMPTION_TYPES.contains(entry.getRedeemType()))
                    .map(UserSchemeReedemLedger::getRedeemAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return paidAmount.subtract(principalRedeemed).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        }

        if ("DAILY_DEPOSIT".equalsIgnoreCase(bond.getScheme().getPlanType())) {
            LocalDate startDate = bond.getPaidDate();
            LocalDate maturityDate = bond.getMaturityDate();
            List<DailyDeposit> deposits = bond.getDailyDepositLedger();
            if (startDate == null || maturityDate == null || !maturityDate.isAfter(startDate)
                    || deposits == null || deposits.isEmpty()) {
                return paidAmount.subtract(countReedem(bond.getReedemLedger()))
                        .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            }

            long tenureDays = ChronoUnit.DAYS.between(startDate, maturityDate);
            BigDecimal rate = BigDecimal.valueOf(bond.getScheme().getProfitPercentage())
                    .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
            BigDecimal maturityAmount = BigDecimal.ZERO;
            for (DailyDeposit deposit : deposits) {
                long earningDays = ChronoUnit.DAYS.between(deposit.getDepositDate(), maturityDate);
                BigDecimal depositAmount = deposit.getDepositAmount();
                BigDecimal interest = depositAmount.multiply(rate)
                        .multiply(BigDecimal.valueOf(earningDays))
                        .divide(BigDecimal.valueOf(tenureDays), 10, RoundingMode.HALF_UP);
                maturityAmount = maturityAmount.add(depositAmount).add(interest);
            }
            return maturityAmount.subtract(countReedem(bond.getReedemLedger()))
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        }

        Scheme scheme = bond.getScheme();
        boolean isMonthlyFd = "FD".equalsIgnoreCase(scheme.getPlanType())
                && "monthly".equalsIgnoreCase(scheme.getPayoutFrequency());
        if (isMonthlyFd) {
            double profitPercentage = bond.getContractTotalInterestPercentage() != null
                    ? bond.getContractTotalInterestPercentage()
                    : scheme.getProfitPercentage();
            int months = bond.getContractTenureDays() != null
                    ? bond.getContractTenureDays()
                    : scheme.getTenureMonths() != null
                            ? scheme.getTenureMonths()
                            : fequencyToMonths(scheme.getPayoutFrequency(), scheme.getTenure());
            BigDecimal interest = calculatePensionInterestAmount(paidAmount, profitPercentage, months);
            return paidAmount.add(interest).subtract(countReedem(bond.getReedemLedger()))
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        }

        double profitPercentage = bond.getScheme().getProfitPercentage();

        // Convert profit percentage to BigDecimal safely avoiding double precision
        // errors
        BigDecimal profitMultiplier = BigDecimal.valueOf(profitPercentage)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

        BigDecimal totalMaturity;

        if ("tenure-complete".equals(bond.getScheme().getPayoutFrequency())) {
            // Principal + (Principal * Profit%)
            BigDecimal interest = paidAmount.multiply(profitMultiplier);
            totalMaturity = paidAmount.add(interest);
        } else {
            // int periodDays = resolvePeriodDays(bond.getEnrollmentDate(),
            // bond.getScheme().getPayoutFrequency(),
            // bond.getScheme().getTenure());
            int times = fequencyToMonths(bond.getScheme().getPayoutFrequency(), bond.getScheme().getTenure()); // Integer
                                                                                                               // division
                                                                                                               // floors
                                                                                                               // automatically

            BigDecimal interestPerPeriod = paidAmount.multiply(profitMultiplier);
            totalMaturity = paidAmount.add(interestPerPeriod.multiply(BigDecimal.valueOf(times)));
        }

        return totalMaturity.subtract(countReedem(bond.getReedemLedger()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String getCustomerId(String id) {
        if (!isValidId(id)) {
            return null;
        }
        try {
            return CustomerIdCodec.toCustomerId(id);
        } catch (IllegalArgumentException e) {
            log.warn("Cannot derive customer ID from malformed timestamp-based user ID {}", id);
            return null;
        }
    }

    public String getUserId(String customerId) {
        return customerId != null && customerId.length() == 6 ? CustomerIdCodec.toUserId(customerId) : null;
    }

    public int dayDiff(LocalDate start, LocalDate end) {
        return (int) ChronoUnit.DAYS.between(start, end);
    }

    public boolean isValidSchemeData(ReceiveSchemeData data) {
        if (data == null) {
            log.error("Validation failed: ReceiveSchemeData object is null");
            return false;
        }

        String planType = data.planType();
        if (planType == null || !List.of("FD", "SIP", "PENSION", "DAILY_DEPOSIT").contains(planType)) {
            log.error("Validation failed: Invalid or unsupported plan type: '{}'", planType);
            return false;
        }
        if ("SIP".equals(planType)
                && !List.of("MONTHLY", "DAILY").contains(data.sipFrequency())) {
            log.error("Validation failed for SIP: unsupported installment frequency '{}'", data.sipFrequency());
            return false;
        }

        // PENSION Plan Validation
        if ("PENSION".equals(planType)) {
            if (data.tenure() == null || data.tenure() <= 0) {
                log.error("Validation failed for PENSION: tenure (months) is invalid (Value: {})", data.tenure());
                return false;
            }
            if (data.minimumAmount() == null) {
                log.error("Validation failed for PENSION: minimumAmount is null");
                return false;
            }
            if (data.maximumAmount() == null) {
                log.error("Validation failed for PENSION: maximumAmount is null");
                return false;
            }
            if (data.minimumAmount().compareTo(data.maximumAmount()) > 0) {
                log.error("Validation failed for PENSION: minimumAmount ({}) cannot be greater than maximumAmount ({})",
                        data.minimumAmount(), data.maximumAmount());
                return false;
            }
            if (data.profitPercentage() == null || !Double.isFinite(data.profitPercentage())
                    || data.profitPercentage() < 0) {
                log.error("Validation failed for PENSION: profitPercentage is invalid (Value: {})",
                        data.profitPercentage());
                return false;
            }
            return true;
        }

        // SIP Plan Validation
        if ("SIP".equals(planType)) {
            if (data.tenure() == null || data.tenure() <= 0
                    || (data.tenureMonths() != null && data.tenureMonths() <= 0)) {
                log.error("Validation failed for SIP: tenure (months) is invalid (Value: {})", data.tenure());
                return false;
            }
            if (data.minimumAmount() == null) {
                log.error("Validation failed for SIP: minimumAmount is null");
                return false;
            }
            if (data.maximumAmount() == null) {
                log.error("Validation failed for SIP: maximumAmount is null");
                return false;
            }
            if (data.minimumAmount().compareTo(data.maximumAmount()) > 0) {
                log.error("Validation failed for SIP: minimumAmount ({}) cannot be greater than maximumAmount ({})",
                        data.minimumAmount(), data.maximumAmount());
                return false;
            }
            if (data.sipAmount() != null
                    && (data.sipAmount().signum() <= 0
                            || data.sipAmount().compareTo(data.minimumAmount()) < 0
                            || data.sipAmount().compareTo(data.maximumAmount()) > 0)) {
                log.error("Validation failed for SIP: sipAmount is outside the scheme amount limits");
                return false;
            }
            return true;
        }

        // DAILY_DEPOSIT Plan Validation
        if ("DAILY_DEPOSIT".equals(planType)) {
            if (data.tenure() == null || data.tenure() <= 0
                    || data.tenureMonths() == null || data.tenureMonths() <= 0) {
                log.error("Validation failed for DAILY_DEPOSIT: tenure (months) is invalid (Value: {})", data.tenure());
                return false;
            }
            if (data.minimumAmount() == null) {
                log.error("Validation failed for DAILY_DEPOSIT: minimumAmount is null");
                return false;
            }
            if (data.maximumAmount() == null) {
                log.error("Validation failed for DAILY_DEPOSIT: maximumAmount is null");
                return false;
            }
            if (data.minimumAmount().compareTo(data.maximumAmount()) > 0) {
                log.error(
                        "Validation failed for DAILY_DEPOSIT: minimumAmount ({}) cannot be greater than maximumAmount ({})",
                        data.minimumAmount(), data.maximumAmount());
                return false;
            }
            if (data.minimumAmount().compareTo(DailyDeposit.MAX_PER_DAY) > 0) {
                log.error("Validation failed for DAILY_DEPOSIT: minimumAmount exceeds the daily limit");
                return false;
            }
            if (data.profitPercentage() == null || !Double.isFinite(data.profitPercentage())
                    || data.profitPercentage() < 0) {
                log.error("Validation failed for DAILY_DEPOSIT: profitPercentage is invalid (Value: {})",
                        data.profitPercentage());
                return false;
            }
            return true;
        }

        // FD Plan Validation (agar koi aur specific checks hain toh yahan add kar sakte
        // hain)
        return true;
    }

    public UserScheme settingNextPayoutDate(UserScheme userScheme) {
        if (userScheme == null || userScheme.getScheme() == null) {
            return userScheme;
        }

        Scheme scheme = userScheme.getScheme();
        String planType = scheme.getPlanType();

        boolean hasScheduledPayout = !"PENSION".equalsIgnoreCase(planType)
                && !"DAILY_DEPOSIT".equalsIgnoreCase(planType);

        LocalDate maturityDate = userScheme.getMaturityDate();
        List<UserSchemeProfitLedger> profitLedger = userScheme.getProfitLedger();

        if (hasScheduledPayout && maturityDate != null && profitLedger != null && !profitLedger.isEmpty()) {
            LocalDate lastPayoutDate = profitLedger.stream()
                    .map(UserSchemeProfitLedger::getProfitDate)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            if (lastPayoutDate == null) {
                log.info("No valid ledger entries found for userScheme id={}, keeping nextPayoutDate={}",
                        userScheme.getUserSchemeId(), userScheme.getNextPayoutDate());
            } else {
                LocalDate next = calculateNextPayoutDate(
                        lastPayoutDate.atStartOfDay(),
                        scheme.getPayoutFrequency(),
                        scheme.getTenure());

                // Cleaner readability using isAfter or isEqual
                if (!next.isBefore(maturityDate)) {
                    next = maturityDate;
                }

                userScheme.setNextPayoutDate(next);
                log.info("Next payout date for userScheme id={} set to {} (last ledger date {})",
                        userScheme.getUserSchemeId(), next, lastPayoutDate);
            }
        }

        return userScheme;
    }

    @Cacheable(value = "distinctSchemeCategories", key = "'distinctSchemeCategories'", unless = "#result == null || #result.isEmpty()")
    public List<String> getDistinctSchemeCategories() {
        return schemeRepository.findAllDistinctCategories();
    }

    public UserScheme settingUserSchemeStatus(UserScheme userScheme, LocalDate today, LocalDate maturityDate) {
        if (maturityDate.isAfter(today)) {
            // Maturity date abhi aayi nahi hai (aaj ke baad hai)
            userScheme.setStatus(UserSchemeStatus.ACTIVE);
        } else if (!today.isAfter(maturityDate.plusDays(30))) {
            // Aaj maturity date par hai ya maturity date ke 30 din ke andar hai
            userScheme.setStatus(UserSchemeStatus.MATURED);
        } else {
            // Maturity date ko 30 din se zyada ho chuke hain
            userScheme.setStatus(UserSchemeStatus.WITHDRAWN);
        }
        return userScheme;
    }

}
