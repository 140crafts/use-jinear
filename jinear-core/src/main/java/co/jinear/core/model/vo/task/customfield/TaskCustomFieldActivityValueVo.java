package co.jinear.core.model.vo.task.customfield;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
public class TaskCustomFieldActivityValueVo {

    private final String optionIdOrAccountId;
    private final String label;
}
