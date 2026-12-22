package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;

final class FileToolFixtures {

    static final String WORKSPACE_ID = "workspace-1";
    static final String OWNER_ACCOUNT_ID = "account-owner";

    private FileToolFixtures() {
    }

    static MaterialRetrieveResponse retrieveResponse(String materialId, String name, MaterialType materialType, MaterialAccessType materialAccessType) {
        MaterialDto material = new MaterialDto();
        material.setMaterialId(materialId);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setOwnerId(OWNER_ACCOUNT_ID);
        material.setName(name);
        material.setMaterialType(materialType);
        material.setMaterialAccessType(materialAccessType);
        MaterialRetrieveResponse response = new MaterialRetrieveResponse();
        response.setMaterialDto(material);
        return response;
    }

    static MaterialRetrieveResponse retrieveResponse(String materialId, String parentMaterialId, MaterialAccessType materialAccessType) {
        MaterialRetrieveResponse response = retrieveResponse(materialId, "report.pdf", MaterialType.FILE, materialAccessType);
        response.getMaterialDto().setParentMaterialId(parentMaterialId);
        return response;
    }
}
