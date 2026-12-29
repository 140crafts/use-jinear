package co.jinear.core.model.vo.task.quickfilter;

import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskQuickFilterCustomFieldFilterVo extends TaskCustomFieldFilterVo {

    private Boolean accountsIncludeCurrentAccount;
}
