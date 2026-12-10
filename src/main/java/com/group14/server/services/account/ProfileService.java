package com.group14.server.services.account;

import com.group14.server.dao.UserDao;
import com.group14.server.models.AccountIdentity;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.postgresql.util.PSQLException;

/** Profile transactions recheck session proof under the same account lock as the update. */
public final class ProfileService {
    private static final Pattern EMAIL=Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+",Pattern.UNICODE_CHARACTER_CLASS);
    private final JdbcDatabase database;
    private final Clock clock;
    private final UserDao users=new UserDao();
    public ProfileService(JdbcDatabase database) { this(database,Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"))); }
    public ProfileService(JdbcDatabase database,Clock clock) {
        this.database=Objects.requireNonNull(database); this.clock=Objects.requireNonNull(clock);
    }
    public AccountIdentity get(int actor,long authVersion) throws SQLException {
        return database.inTransaction(c -> valid(users.lockProfile(c,actor,false).orElse(null),authVersion));
    }
    public AccountIdentity update(int actor,long authVersion,ProfileUpdateRequest request) throws SQLException {
        var value=normalize(request);
        try {
            return database.inTransaction(c -> {
                valid(users.lockProfile(c,actor,true).orElse(null),authVersion);
                return users.updateProfile(c,actor,value.fullName(),value.email(),value.address(),value.dob(),value.gender());
            });
        } catch(SQLException e) {
            if(e instanceof PSQLException pg && "23505".equals(e.getSQLState())
                    && pg.getServerErrorMessage()!=null && "uq_a_email_ci".equals(pg.getServerErrorMessage().getConstraint())) {
                throw new ProfileException(ProfileException.Code.CONFLICT,"Email đã được sử dụng.",Map.of("email","Vui lòng chọn email khác."));
            }
            throw e;
        }
    }
    private static AccountIdentity valid(UserDao.ProfileSnapshot profile,long version) {
        if(profile==null || profile.deleted() || !"ACTIVE".equals(profile.identity().status()) || version!=profile.authVersion()) {
            throw new ProfileException(ProfileException.Code.SESSION_REVOKED,"Phiên đăng nhập đã kết thúc.",Map.of());
        }
        return profile.identity();
    }
    private ProfileUpdateRequest normalize(ProfileUpdateRequest request) {
        if(request==null) throw new ProfileException(ProfileException.Code.VALIDATION_ERROR,"Thiếu thông tin hồ sơ.",Map.of("request","Vui lòng nhập thông tin."));
        Map<String,String> errors=new LinkedHashMap<>();
        String name=text(request.fullName(),"fullName",100,true,errors);
        String email=text(request.email(),"email",100,true,errors);
        String address=text(request.address(),"address",255,false,errors);
        if(!EMAIL.matcher(email).matches()) errors.put("email","Vui lòng nhập email hợp lệ.");
        String gender=request.gender()==null || request.gender().isBlank()?"OTHER":request.gender().strip().toUpperCase(Locale.ROOT);
        if(!Set.of("MALE","FEMALE","OTHER").contains(gender)) errors.put("gender","Giới tính không hợp lệ.");
        if(request.dob()!=null && request.dob().isAfter(LocalDate.now(clock))) errors.put("dob","Ngày sinh không được ở tương lai.");
        if(!errors.isEmpty()) throw new ProfileException(ProfileException.Code.VALIDATION_ERROR,"Vui lòng kiểm tra thông tin hồ sơ.",errors);
        return new ProfileUpdateRequest(name,email,address,request.dob(),gender);
    }
    private static String text(String input,String field,int maximum,boolean required,Map<String,String> errors) {
        String value=input==null?"":input.strip();
        if(required && value.isBlank()) errors.put(field,"Thông tin này không được để trống.");
        if(value.codePointCount(0,value.length())>maximum || value.codePoints().anyMatch(c -> c==0 || c>=0xD800 && c<=0xDFFF)) {
            errors.put(field,"Thông tin vượt giới hạn hoặc chứa ký tự không hợp lệ.");
        }
        return !required && value.isBlank()?null:value;
    }
}
