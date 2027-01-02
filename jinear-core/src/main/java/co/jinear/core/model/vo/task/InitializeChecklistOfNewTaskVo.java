package co.jinear.core.model.vo.task;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class InitializeChecklistOfNewTaskVo {

    private String title;
    private List<String> itemLabels;
}
