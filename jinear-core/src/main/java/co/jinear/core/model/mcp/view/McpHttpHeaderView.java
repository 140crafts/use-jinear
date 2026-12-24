package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpHttpHeaderView {

    @McpField("Header name.")
    private String name;

    @McpField("Header value.")
    private String value;

    public static McpHttpHeaderView of(String name, String value) {
        McpHttpHeaderView view = new McpHttpHeaderView();
        view.setName(name);
        view.setValue(value);
        return view;
    }
}
