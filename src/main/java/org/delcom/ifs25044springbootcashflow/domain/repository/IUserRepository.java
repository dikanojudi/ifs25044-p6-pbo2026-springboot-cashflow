package org.delcom.ifs25044springbootcashflow.domain.repository;

import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    User update(User user);
}
