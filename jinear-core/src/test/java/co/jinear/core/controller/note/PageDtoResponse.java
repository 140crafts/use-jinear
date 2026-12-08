package co.jinear.core.controller.note;

import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PageDtoResponse<T> extends BaseResponse {

    @JsonProperty("data")
    private PageData<T> pageData;

    @Getter
    @Setter
    public static class PageData<T> {
        private int totalPages;
        private long totalElements;
        private int number;
        private int size;
        private int numberOfElements;
        private List<T> content;
        private boolean hasContent;
        private boolean isFirst;
        private boolean isLast;
        private boolean hasNext;
        private boolean hasPrevious;
    }
}
