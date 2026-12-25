package co.jinear.core.controller.management;

import co.jinear.core.manager.management.AdminAccountManager;
import co.jinear.core.model.request.management.AdminAccountCreateRequest;
import co.jinear.core.model.request.management.AdminAccountEmailUpdateRequest;
import co.jinear.core.model.request.management.AdminAccountPasswordUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import co.jinear.core.model.response.management.AdminAccountListingResponse;
import co.jinear.core.model.response.project.ProjectMembershipsResponse;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/admin/account")
public class AdminAccountController {

    private final AdminAccountManager adminAccountManager;

    @GetMapping("/list")
    @ResponseStatus(HttpStatus.OK)
    public AdminAccountListingResponse retrieveAllAccounts(@RequestParam(required = false, defaultValue = "0") Integer page) {
        return adminAccountManager.retrieveAllAccounts(page);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountRetrieveResponse createAccount(@Valid @RequestBody AdminAccountCreateRequest adminAccountCreateRequest) {
        return adminAccountManager.createAccount(adminAccountCreateRequest);
    }

    @PutMapping("/{accountId}/password")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updatePassword(@PathVariable String accountId,
                                       @Valid @RequestBody AdminAccountPasswordUpdateRequest adminAccountPasswordUpdateRequest) {
        return adminAccountManager.updatePassword(accountId, adminAccountPasswordUpdateRequest);
    }

    @PutMapping("/{accountId}/email")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateEmail(@PathVariable String accountId,
                                    @Valid @RequestBody AdminAccountEmailUpdateRequest adminAccountEmailUpdateRequest) {
        return adminAccountManager.updateEmail(accountId, adminAccountEmailUpdateRequest);
    }

    @GetMapping("/{accountId}/workspaces")
    @ResponseStatus(HttpStatus.OK)
    public AccountWorkspacesResponse retrieveWorkspaceMemberships(@PathVariable String accountId) {
        return adminAccountManager.retrieveWorkspaceMemberships(accountId);
    }

    @GetMapping("/{accountId}/projects")
    @ResponseStatus(HttpStatus.OK)
    public ProjectMembershipsResponse retrieveProjectMemberships(@PathVariable String accountId) {
        return adminAccountManager.retrieveProjectMemberships(accountId);
    }
}
