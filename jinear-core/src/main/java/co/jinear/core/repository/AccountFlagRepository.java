package co.jinear.core.repository;

import co.jinear.core.model.entity.account.AccountFlag;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountFlagRepository extends JpaRepository<AccountFlag, String> {

    Optional<AccountFlag> findByAccountIdAndFlagType(String accountId, AccountFlagType flagType);
}
