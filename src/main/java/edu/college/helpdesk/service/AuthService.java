package edu.college.helpdesk.service;

import edu.college.helpdesk.dao.UserDao;
import edu.college.helpdesk.exception.DatabaseException;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Service managing user authentication, secure registration, and administrator initialization.
 * Utilizes salted BCrypt hashing with work factor 12.
 */
public class AuthService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UserDao userDao;

    public AuthService() {
        this(new UserDao());
    }

    public AuthService(UserDao userDao) {
        this.userDao = userDao != null ? userDao : new UserDao();
    }

    /**
     * Authenticates a user against the database and stores the session upon success.
     *
     * @param email user email address
     * @param rawPassword plaintext password
     * @return authenticated User entity
     * @throws SecurityException if credentials are invalid or account is disabled
     */
    public User authenticate(String email, String rawPassword) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
            throw new SecurityException("Email and password are required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        Optional<User> userOpt = userDao.findByEmail(normalizedEmail);

        if (userOpt.isEmpty()) {
            // Perform dummy check to mitigate timing side-channel attacks
            BCrypt.checkpw("dummyPassword123", "$2a$12$e8uk7sHnFz7u4iV/r9hVb.x5Wz5tQy3/h9I.1p9o6Z1k8n5d7l7m6");
            throw new SecurityException("Invalid email or password.");
        }

        User user = userOpt.get();

        if (!user.isActive()) {
            throw new SecurityException("This account has been deactivated. Please contact support.");
        }

        if (user.getPasswordHash() == null || !BCrypt.checkpw(rawPassword, user.getPasswordHash())) {
            throw new SecurityException("Invalid email or password.");
        }

        // Establish session
        SessionManager.setCurrentUser(user);
        return user;
    }

    /**
     * Public student registration.
     * Enforces that all public sign-ups are strictly assigned the STUDENT role.
     *
     * @param fullName student full name
     * @param email valid college email
     * @param rawPassword password (minimum 8 characters)
     * @return newly created student user
     */
    public User registerStudent(String fullName, String email, String rawPassword) {
        if (fullName == null || fullName.trim().length() < 2 || fullName.trim().length() > 100) {
            throw new IllegalArgumentException("Full name must be between 2 and 100 characters.");
        }

        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches() || email.trim().length() > 150) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }

        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long.");
        }

        if (rawPassword.length() > 72) {
            throw new IllegalArgumentException("Password exceeds maximum allowable length.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userDao.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("An account with this email address already exists.");
        }

        String salt = BCrypt.gensalt(12);
        String passwordHash = BCrypt.hashpw(rawPassword, salt);

        // Explicitly hardcode Role.STUDENT - public registration can NEVER create Admin or Support Staff
        User student = new User(fullName.trim(), normalizedEmail, passwordHash, Role.STUDENT);
        return userDao.create(student);
    }

    /**
     * Checks if at least one active administrator account is configured in the database.
     *
     * @return true if an admin exists
     */
    public boolean hasAdminUser() {
        return userDao.hasAdminUser();
    }

    /**
     * Provisions a new administrator account.
     * Strictly requires strong password complexity.
     *
     * @param fullName administrator full name
     * @param email admin email
     * @param rawPassword strong password meeting complexity rules
     * @return newly created admin user
     */
    public User provisionAdmin(String fullName, String email, String rawPassword) {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Administrator full name must be at least 2 characters.");
        }

        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Please enter a valid administrator email address.");
        }

        validateAdminPasswordComplexity(rawPassword);

        String normalizedEmail = email.trim().toLowerCase();
        if (userDao.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("An account with this email address already exists.");
        }

        String salt = BCrypt.gensalt(12);
        String passwordHash = BCrypt.hashpw(rawPassword, salt);

        User admin = new User(fullName.trim(), normalizedEmail, passwordHash, Role.ADMIN);
        return userDao.create(admin);
    }

    /**
     * Enforces enterprise password complexity for administrative accounts:
     * - Minimum 8 characters
     * - At least one uppercase letter
     * - At least one lowercase letter
     * - At least one numeric digit
     * - At least one special symbol
     */
    public static void validateAdminPasswordComplexity(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Admin password must be at least 8 characters in length.");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Admin password must not exceed 72 characters.");
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char ch : password.toCharArray()) {
            if (Character.isUpperCase(ch)) hasUpper = true;
            else if (Character.isLowerCase(ch)) hasLower = true;
            else if (Character.isDigit(ch)) hasDigit = true;
            else hasSpecial = true;
        }

        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new IllegalArgumentException(
                    "Admin password must contain at least one uppercase letter, one lowercase letter, " +
                    "one number, and one special character."
            );
        }
    }
}

