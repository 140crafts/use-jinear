package co.jinear.core.manager.robot;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.robot.RobotDto;
import co.jinear.core.model.dto.robot.RobotSecretDto;
import co.jinear.core.model.enumtype.robot.RobotType;
import co.jinear.core.model.request.robot.RobotInitializeRequest;
import co.jinear.core.model.response.robot.RobotSecretResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.robot.RobotOperationService;
import co.jinear.core.service.robot.RobotRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RobotManagementManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ROBOT_ID = "robot-1";
    private static final String ROBOT_NAME = "Deploy bot";

    @Mock
    private RobotOperationService robotOperationService;
    @Mock
    private RobotRetrieveService robotRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private SessionInfoService sessionInfoService;

    private RobotManagementManager robotManagementManager;

    @BeforeEach
    void setUp() {
        robotManagementManager = new RobotManagementManager(
                robotOperationService,
                robotRetrieveService,
                workspaceValidator,
                sessionInfoService
        );
    }

    @Test
    void should_initialize_a_robot_after_the_admin_check() {
        RobotInitializeRequest request = buildInitializeRequest();
        RobotSecretDto robotSecretDto = new RobotSecretDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(robotOperationService.initializeRobot(ROBOT_NAME, WORKSPACE_ID, RobotType.MESSAGE)).thenReturn(robotSecretDto);

        RobotSecretResponse response = robotManagementManager.initializeRobot(request);

        assertThat(response.getRobotSecretDto()).isSameAs(robotSecretDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, robotOperationService);
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(robotOperationService).initializeRobot(ROBOT_NAME, WORKSPACE_ID, RobotType.MESSAGE);
    }

    @Test
    void should_not_initialize_a_robot_without_admin_access() {
        RobotInitializeRequest request = buildInitializeRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> robotManagementManager.initializeRobot(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(robotOperationService);
    }

    @Test
    void should_regenerate_a_robot_token_after_the_admin_check() {
        RobotDto robotDto = buildRobot();
        RobotSecretDto robotSecretDto = new RobotSecretDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(robotRetrieveService.retrieve(ROBOT_ID)).thenReturn(robotDto);
        when(robotOperationService.resetToken(ROBOT_ID)).thenReturn(robotSecretDto);

        RobotSecretResponse response = robotManagementManager.regenerateToken(ROBOT_ID);

        assertThat(response.getRobotSecretDto()).isSameAs(robotSecretDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, robotOperationService);
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(robotOperationService).resetToken(ROBOT_ID);
    }

    @Test
    void should_not_regenerate_a_robot_token_without_admin_access() {
        RobotDto robotDto = buildRobot();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(robotRetrieveService.retrieve(ROBOT_ID)).thenReturn(robotDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> robotManagementManager.regenerateToken(ROBOT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(robotOperationService);
    }

    private RobotInitializeRequest buildInitializeRequest() {
        RobotInitializeRequest request = new RobotInitializeRequest();
        request.setName(ROBOT_NAME);
        request.setWorkspaceId(WORKSPACE_ID);
        request.setRobotType(RobotType.MESSAGE);
        return request;
    }

    private RobotDto buildRobot() {
        RobotDto robotDto = new RobotDto();
        robotDto.setRobotId(ROBOT_ID);
        robotDto.setWorkspaceId(WORKSPACE_ID);
        return robotDto;
    }
}
