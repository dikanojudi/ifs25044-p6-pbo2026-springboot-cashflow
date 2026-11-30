package org.delcom.ifs25044springbootcashflow.usecase;

import org.delcom.ifs25044springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import java.util.List;

public class UserUseCase {

    private final IUserRepository userRepository;

    public UserUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> listUsers() {
        return userRepository.findAll();
    }

    public User getUser(Integer id) throws EntityNotFoundException {
        return userRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Pengguna", id));
    }

    /** newPassword kosong/null = password tidak diubah. */
    public User updateProfile(int userId, String fullName, String newPassword)
            throws ValidationException, EntityNotFoundException {
        String name = AuthUseCase.requireText(fullName, "Nama lengkap");
        User user = getUser(userId);
        user.setFullName(name);
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < 4) {
                throw new ValidationException("Password minimal 4 karakter");
            }
            user.setPasswordHash(PasswordHasher.hash(newPassword));
        }
        return userRepository.update(user);
    }

    public User updatePhoto(int userId, String photoPath) throws EntityNotFoundException {
        User user = getUser(userId);
        user.setPhotoPath(photoPath);
        return userRepository.update(user);
    }
}
