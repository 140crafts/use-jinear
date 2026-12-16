package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;

class MaterialLockServiceTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";

    @Mock
    private LockService lockService;

    private MaterialLockService materialLockService;

    @BeforeEach
    void setUp() {
        materialLockService = new MaterialLockService(lockService);
    }

    @Test
    void should_lock_material_for_access_update() {
        materialLockService.lockMaterialForAccessUpdate(MATERIAL_ID);

        verify(lockService).lock(MATERIAL_ID, LockSourceType.MATERIAL_ACCESS_UPDATE);
    }

    @Test
    void should_unlock_material_for_access_update() {
        materialLockService.unlockMaterialForAccessUpdate(MATERIAL_ID);

        verify(lockService).unlock(MATERIAL_ID, LockSourceType.MATERIAL_ACCESS_UPDATE);
    }
}
