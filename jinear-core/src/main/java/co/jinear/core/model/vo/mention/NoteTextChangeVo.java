package co.jinear.core.model.vo.mention;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class NoteTextChangeVo {

    private String noteId;
    @Nullable
    @ToString.Exclude
    private String htmlBefore;
    @ToString.Exclude
    private String htmlAfter;
    private String changedByAccountId;
    @Nullable
    private String changedBySessionId;
}
