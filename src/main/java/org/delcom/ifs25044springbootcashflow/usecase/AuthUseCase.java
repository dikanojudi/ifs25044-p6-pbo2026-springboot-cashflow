package org.delcom.ifs25044springbootcashflow.usecase;

import org.delcom.ifs25044springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25044springbootcashflow.domain.entity.Role;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;

/** Registrasi, login, dan seed admin. Tidak mengenal UI. */
public class AuthUseCase {

    private final IUserRepository userRepository;

    public AuthUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User register(String username, String password, String fullName) throws ValidationException {
        String uname = requireText(username, "Username").toLowerCase();
        String name = requireText(fullName, "Nama lengkap");
        if (uname.length() < 3) {
            throw new ValidationException("Username minimal 3 karakter");
        }
        if (password == null || password.length() < 4) {
            throw new ValidationException("Password minimal 4 karakter");
        }
        if (userRepository.findByUsername(uname).isPresent()) {
            throw new ValidationException("Username sudah digunakan");
        }
        return userRepository.add(new User(null, uname, PasswordHasher.hash(password), name, Role.USER, null));
    }

    public User login(String username, String password) throws ValidationException {
        String uname = requireText(username, "Username").toLowerCase();
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password wajib diisi");
        }
        return userRepository.findByUsername(uname)
                .filter(u -> PasswordHasher.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new ValidationException("Username atau password salah"));
    }

    /** Membuat admin dari ROOT_* bila belum ada; bila sudah ada dikembalikan apa adanya. */
    public User ensureRootAdmin(String username, String password) {
        String uname = username.trim().toLowerCase();
        return userRepository.findByUsername(uname).orElseGet(() ->
                userRepository.add(new User(null, uname, PasswordHasher.hash(password),
                        "Administrator", Role.ADMIN, null)));
    }

    static String requireText(String value, String field) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " wajib diisi");
        }
        return value.trim();
    }
}
