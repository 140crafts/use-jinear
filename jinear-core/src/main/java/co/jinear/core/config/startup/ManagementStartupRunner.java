package co.jinear.core.config.startup;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.service.account.ManagementAccountOperationService;
import co.jinear.core.service.session.SessionStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class ManagementStartupRunner implements ApplicationRunner {

    private final ManagementAccountOperationService managementAccountOperationService;
    private final SessionStateService sessionStateService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Set<String> accountIdsWithPossibleRoleChange = new HashSet<>(managementAccountOperationService.retrieveAdminAccountIds());
        managementAccountOperationService.syncAdminAccount();
        accountIdsWithPossibleRoleChange.addAll(managementAccountOperationService.retrieveAdminAccountIds());
        accountIdsWithPossibleRoleChange.forEach(sessionStateService::evictSessionStatesOfAccount);
    }
}
