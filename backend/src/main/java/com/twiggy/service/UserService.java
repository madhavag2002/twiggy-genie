package com.twiggy.service;

import com.twiggy.dto.LoginRequest;
import com.twiggy.dto.ProfileInput;
import com.twiggy.dto.SignupRequest;
import com.twiggy.entity.Diet;
import com.twiggy.entity.User;
import com.twiggy.exception.ApiException;
import com.twiggy.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private static final int DEFAULT_BUDGET = 500;

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String dummyHash;

    public UserService(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
        this.dummyHash = passwords.encode("not-a-real-password");
    }

    public User signUp(SignupRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalid("password is too long");   // BCrypt's limit
        }
        User user = new User(cleanEmail(request.email()), passwords.encode(request.password()));
        applyProfile(user, request.profile(), true);
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "An account with this email already exists");
        }
    }

    public User logIn(LoginRequest request) {
        User user = users.findByEmail(cleanEmail(request.email())).orElse(null);
        // Always check a hash, so the response time does not reveal which emails exist.
        String hash = user == null ? dummyHash : user.getPasswordHash();
        if (!passwords.matches(request.password(), hash) || user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Wrong email or password");
        }
        return user;
    }

    /** Every call creates a fresh user, as the hackathon contract requires. */
    public User createEvalUser(ProfileInput profile) {
        User user = new User(null, null);
        applyProfile(user, profile, false);
        return users.save(user);
    }

    /** Replaces the whole profile. */
    public User updateProfile(User user, ProfileInput profile) {
        applyProfile(user, profile, true);
        return users.save(user);
    }

    private static void applyProfile(User user, ProfileInput in, boolean addressRequired) {
        Cities.City city = Cities.find(in.city());

        String address = in.address() == null ? "" : in.address().trim();
        if (address.length() > 255) {
            throw ApiException.invalid("address must be 255 characters or fewer");
        }
        if (address.isEmpty()) {
            if (addressRequired) {
                throw ApiException.invalid("address is required");
            }
            address = "City centre, " + city.name();
        }

        boolean located = in.lat() != null && in.lng() != null;
        double lat = located ? in.lat() : city.lat();
        double lng = located ? in.lng() : city.lng();
        if (Math.abs(lat - city.lat()) > 0.7 || Math.abs(lng - city.lng()) > 0.7) {
            throw ApiException.invalid("The location is not in " + city.name());
        }

        int budget = in.budget() == null ? DEFAULT_BUDGET : in.budget();
        if (budget < 1) {
            throw ApiException.invalid("budget must be a positive number of rupees");
        }

        user.setProfile(Diet.parse(in.diet()), Allergens.normalise(in.allergens()), city.name(), address,
                lat, lng, budget);
    }

    private static String cleanEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
