package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.LoginUserResDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.exceptions.InvalidCredentialsException;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.models.UserSession;
import com.example.userauthservice.repos.RoleRepo;
import com.example.userauthservice.repos.UserRepo;
import com.example.userauthservice.repos.UserSessionRepo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.antlr.v4.runtime.misc.Pair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.util.*;

@Service
public class AuthService implements IAuthService{

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final UserSessionRepo userSessionRepo;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final SecretKey secretKey;
    private final SessionProperties sessionProperties;

    public AuthService(UserRepo userRepo, PasswordEncoder passwordEncoder,
                       RoleRepo roleRepo, UserMapper userMapper, SecretKey secretKey,
                       UserSessionRepo userSessionRepo, SessionProperties sessionProperties){
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.roleRepo = roleRepo;
        this.userMapper = userMapper;
        this.secretKey = secretKey;
        this.userSessionRepo = userSessionRepo;
        this.sessionProperties = sessionProperties;
    }

    @Transactional
    public User registerUser(RegisterUserReqDto reqDto){
        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());
        if(userDb.isPresent()) throw new EmailAlreadyInUseException("Email Already In Use!");

        User user = userMapper.RegisterUserReqDtoToUser(reqDto);
        user.setPassword(passwordEncoder.encode(reqDto.getPassword()));

        Set<Role> roleList = new HashSet<>();
        Optional<Role> role = roleRepo.findByValue("ROLE_USER");
        if(role.isEmpty()){
            Role newRole = new Role();
            newRole.setValue("ROLE_USER");
            roleList.add(roleRepo.save(newRole));
        } else {
            roleList.add(role.get());
        }

        user.setRoleList(roleList);
        return userRepo.save(user);
    }

    private String createSession(User user){
        //Token Generation
        long currentTime = System.currentTimeMillis();
        long expiryTime = currentTime + sessionProperties.getSessionDurationMs();

        Map<String,Object> claims = new HashMap<>();
        claims.put("user_id", user.getId());
        claims.put("generated_by","scaler");
        List<String> roles = new ArrayList<>();
        for (Role role : user.getRoleList()) {
            roles.add(role.getValue());
        }
        claims.put("access",roles);

        String token = Jwts.builder()
                .claims(claims)
                .issuedAt(new Date(currentTime))
                .expiration(new Date(expiryTime))
                .signWith(secretKey)
                .compact();

        UserSession userSession = new UserSession();
        userSession.setExpiry(expiryTime);
        userSession.setToken(token);
        userSession.setUser(user);
        userSessionRepo.save(userSession);

        return token;
    }

    @Override
    public Pair<User, String> loginUser(LoginUserReqDto reqDto) {
        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());

        if(userDb.isEmpty())
            throw new InvalidCredentialsException("Invalid email or password");

        if(!passwordEncoder.matches(reqDto.getPassword(), userDb.get().getPassword()))
            throw new InvalidCredentialsException("Invalid email or password");

        String token = createSession(userDb.get());

        return new Pair<>(userDb.get(), token);
    }

    private Optional<UserSession> findActiveSession(String token) {

        if(token == null || token.isBlank()) return Optional.empty();

        Claims claims;

        // 1. Verify signature and JWT expiry
        try {
            claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }

        // 2. Ensure expiration claim exists
        if (claims.getExpiration() == null) {
            return Optional.empty();
        }

        // 3. Retrieve session
        Optional<UserSession> optionalSession =
                userSessionRepo.findByToken(token);

        if (optionalSession.isEmpty()) {
            return Optional.empty();
        }

        UserSession session = optionalSession.get();

        // 4. Validate session status (logged out / invalidated)
        if (session.getStatus() == Status.INACTIVE) {
            return Optional.empty();
        }

        // 5. Validate session expiry
        if (session.getExpiry() <= System.currentTimeMillis()) {
            session.setStatus(Status.INACTIVE);
            userSessionRepo.save(session);
            return Optional.empty();
        }

        // 6. Validate user identity
        if (!session.getUser().getId().toString()
                .equals(String.valueOf(claims.get("user_id")))) {
            return Optional.empty();
        }

        return Optional.of(session);
    }

    @Override
    public Boolean validateToken(String token) {
        return findActiveSession(token).isPresent();
    }

    public User getAuthenticatedUser(String token) {
        Optional<UserSession> session = findActiveSession(token);
        if(session.isPresent()){
            return session.get().getUser();
        } else {
            throw new UnauthorizedException("Invalid or expired session");
        }
    }

    @Override
    public void logout(String token) {
        if(token == null || token.isBlank()) return;
        Optional<UserSession> session = userSessionRepo.findByToken(token);
        if(session.isEmpty()) return;
        session.get().setStatus(Status.INACTIVE);
        userSessionRepo.save(session.get());
    }


}
