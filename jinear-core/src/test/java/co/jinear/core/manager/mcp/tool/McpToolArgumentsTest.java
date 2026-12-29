package co.jinear.core.manager.mcp.tool;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.input.McpCreateTaskInput;
import co.jinear.core.model.mcp.input.McpGetTaskInput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class McpToolArgumentsTest extends BaseTest {

    private static final String TASK_JSON_PREFIX = "{\"workspaceId\":\"w\",\"projectId\":\"t\",\"title\":\"x\",";

    @Test
    void should_bind_a_date_with_an_offset_as_the_same_instant() {
        McpToolArguments arguments = McpToolFixtures.arguments(TASK_JSON_PREFIX + "\"dueDate\":\"2026-08-29T14:00:00+02:00\"}");

        McpCreateTaskInput input = arguments.bind(McpCreateTaskInput.class);

        assertThat(input.getDueDate().withZoneSameInstant(ZoneOffset.UTC).getHour()).isEqualTo(12);
    }

    @Test
    void should_bind_a_bare_date_as_utc_midnight() {
        McpToolArguments arguments = McpToolFixtures.arguments(TASK_JSON_PREFIX + "\"startDate\":\"2026-08-29\"}");

        McpCreateTaskInput input = arguments.bind(McpCreateTaskInput.class);

        ZonedDateTime expected = ZonedDateTime.of(2026, 8, 29, 0, 0, 0, 0, ZoneOffset.UTC);
        assertThat(input.getStartDate()).isEqualTo(expected);
    }

    @Test
    void should_bind_a_blank_date_as_null() {
        McpToolArguments arguments = McpToolFixtures.arguments(TASK_JSON_PREFIX + "\"startDate\":\" \"}");

        McpCreateTaskInput input = arguments.bind(McpCreateTaskInput.class);

        assertThat(input.getStartDate()).isNull();
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_date_cannot_be_read() {
        McpToolArguments arguments = McpToolFixtures.arguments(TASK_JSON_PREFIX + "\"dueDate\":\"next friday\"}");

        assertThatThrownBy(() -> arguments.bind(McpCreateTaskInput.class))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("invalid_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.zoned-date-format");
                    assertThat(exception.getArguments()).containsExactly("dueDate", "next friday");
                });
    }

    @Test
    void should_report_the_field_hint_when_a_required_argument_is_missing() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"workspaceUsername\":\"w\",\"projectTag\":\"ENG\"}");

        assertThatThrownBy(() -> arguments.bind(McpGetTaskInput.class))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("missing_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskNumber");
                    assertThat((String) exception.getArguments()[2]).contains("In the reference ENG-42 it is 42.");
                });
    }

    @Test
    void should_report_an_empty_hint_when_the_field_declares_none() {
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> arguments.bind(McpStubInputs.TitleOnly.class))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                    assertThat(exception.getArguments()[2]).isEqualTo("");
                });
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_value_has_the_wrong_type() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"workspaceUsername\":\"w\",\"projectTag\":\"ENG\",\"taskNumber\":\"forty two\"}");

        assertThatThrownBy(() -> arguments.bind(McpGetTaskInput.class))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("invalid_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.unreadable");
                });
    }

    @Test
    void should_ignore_unknown_properties_when_binding() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"title\":\"Ship it\",\"unknown\":1}");

        McpStubInputs.TitleOnly input = arguments.bind(McpStubInputs.TitleOnly.class);

        assertThat(input.getTitle()).isEqualTo("Ship it");
    }

    @Test
    void should_bind_an_empty_input_when_no_arguments_are_sent() {
        McpToolArguments arguments = McpToolArguments.of(null, McpToolFixtures.JSON_MAPPER, McpToolFixtures.VALIDATOR);

        McpStubInputs.NoArguments input = arguments.bind(McpStubInputs.NoArguments.class);

        assertThat(input).isNotNull();
        assertThat(arguments.has("title")).isFalse();
        assertThat(arguments.page()).isZero();
    }

    @Test
    void should_return_the_string_when_it_is_present() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"name\":\"Ali\"}");

        String required = arguments.requiredString("name");
        String fallback = arguments.optionalString("missing", "fallback");

        assertThat(required).isEqualTo("Ali");
        assertThat(fallback).isEqualTo("fallback");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":null}", "{\"name\":\"  \"}"})
    void should_throw_mcp_tool_exception_when_a_required_string_is_missing(String json) {
        McpToolArguments arguments = McpToolFixtures.arguments(json);

        assertThatThrownBy(() -> arguments.requiredString("name"))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("missing_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.string-required");
                    assertThat(exception.getArguments()).containsExactly("name");
                });
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_string_is_a_number() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"name\":42}");

        assertThatThrownBy(() -> arguments.optionalString("name", null))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.string-type");
                    assertThat(exception.getArguments()).containsExactly("name", "number");
                });
    }

    @Test
    void should_return_the_integer_or_the_fallback() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"count\":3,\"empty\":null}");

        Integer count = arguments.optionalInteger("count", 1);
        Integer empty = arguments.optionalInteger("empty", 1);
        int required = arguments.requiredInteger("count", "hint");

        assertThat(count).isEqualTo(3);
        assertThat(empty).isEqualTo(1);
        assertThat(required).isEqualTo(3);
    }

    @Test
    void should_throw_mcp_tool_exception_when_an_integer_is_not_integral() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"count\":1.5}");

        assertThatThrownBy(() -> arguments.optionalInteger("count", null))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.integer-type");
                    assertThat(exception.getArguments()).containsExactly("count");
                });
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_required_integer_is_missing() {
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> arguments.requiredInteger("count", "Pass a number."))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.integer-required");
                    assertThat(exception.getArguments()).containsExactly("count", "Pass a number.");
                });
    }

    @Test
    void should_read_enum_values_in_any_case() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"type\":\"file\",\"types\":[\"FOLDER\",\"File\"]}");

        MaterialType required = arguments.requiredEnum("type", MaterialType.class, "hint");
        MaterialType missing = arguments.optionalEnum("missing", MaterialType.class, "hint");
        List<MaterialType> list = arguments.optionalEnumList("types", MaterialType.class, "hint");

        assertThat(required).isEqualTo(MaterialType.FILE);
        assertThat(missing).isNull();
        assertThat(list).containsExactly(MaterialType.FOLDER, MaterialType.FILE);
    }

    @Test
    void should_throw_mcp_tool_exception_when_an_enum_value_is_unknown() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"type\":\"image\"}");

        assertThatThrownBy(() -> arguments.optionalEnum("type", MaterialType.class, "FILE or FOLDER"))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("invalid_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.enum-value");
                    assertThat(exception.getArguments()).containsExactly("type", "FILE or FOLDER", "image");
                });
    }

    @Test
    void should_return_the_boolean_or_the_fallback() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"done\":true}");

        Boolean missing = arguments.optionalBoolean("missing", Boolean.FALSE);
        boolean done = arguments.requiredBoolean("done");

        assertThat(missing).isFalse();
        assertThat(done).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_boolean_is_a_string() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"done\":\"yes\"}");

        assertThatThrownBy(() -> arguments.optionalBoolean("done", null))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.boolean-type");
                    assertThat(exception.getArguments()).containsExactly("done");
                });
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_required_boolean_is_missing() {
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> arguments.requiredBoolean("done"))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("missing_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.boolean-required");
                });
    }

    @Test
    void should_return_the_string_list_or_an_empty_list() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"ids\":[\"a\",\"b\"],\"empty\":null}");

        List<String> ids = arguments.optionalStringList("ids");
        List<String> empty = arguments.optionalStringList("empty");
        List<String> missing = arguments.optionalStringList("missing");

        assertThat(ids).containsExactly("a", "b");
        assertThat(empty).isEmpty();
        assertThat(missing).isEmpty();
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_string_list_is_not_an_array() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"ids\":\"a\"}");

        assertThatThrownBy(() -> arguments.optionalStringList("ids"))
                .isInstanceOfSatisfying(McpToolException.class, exception ->
                        assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.string-list-type"));
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_string_list_item_is_not_a_string() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"ids\":[\"a\",1]}");

        assertThatThrownBy(() -> arguments.optionalStringList("ids"))
                .isInstanceOfSatisfying(McpToolException.class, exception ->
                        assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.string-list-item"));
    }

    @Test
    void should_read_an_instant_and_a_bare_date_in_utc() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"at\":\"2026-08-29T14:00:00Z\",\"on\":\"2026-08-29\",\"blank\":\"\"}");

        Date at = arguments.requiredDate("at");
        ZonedDateTime on = arguments.optionalZonedDateTime("on");
        ZonedDateTime requiredAt = arguments.requiredZonedDateTime("at");
        Date blank = arguments.optionalDate("blank");

        assertThat(at).isEqualTo(Date.from(Instant.parse("2026-08-29T14:00:00Z")));
        assertThat(on).isEqualTo(ZonedDateTime.of(2026, 8, 29, 0, 0, 0, 0, ZoneOffset.UTC));
        assertThat(requiredAt.getHour()).isEqualTo(14);
        assertThat(blank).isNull();
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_date_has_another_format() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"at\":\"29.08.2026\"}");

        assertThatThrownBy(() -> arguments.optionalDate("at"))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.date-format");
                    assertThat(exception.getArguments()).containsExactly("at", "29.08.2026");
                });
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_required_date_is_missing() {
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> arguments.requiredDate("at"))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("missing_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.date-required");
                });
    }

    @Test
    void should_tell_if_each_item_of_a_list_has_the_given_fields() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"complete":[{"from":"1","to":""},{"from":"2","to":"3"}],
                 "missing":[{"from":"1","to":"2"},{"from":"2"}],
                 "null":[{"from":"1","to":null}]}
                """);

        assertThat(arguments.hasInEachItem("complete", "from", "to")).isTrue();
        assertThat(arguments.hasInEachItem("missing", "from", "to")).isFalse();
        assertThat(arguments.hasInEachItem("null", "from", "to")).isFalse();
        assertThat(arguments.hasInEachItem("absent", "from", "to")).isFalse();
    }

    @Test
    void should_treat_an_explicit_null_as_absent() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"title\":null,\"name\":\"\"}");

        assertThat(arguments.has("title")).isFalse();
        assertThat(arguments.has("missing")).isFalse();
        assertThat(arguments.has("name")).isTrue();
    }

    @Test
    void should_default_to_the_first_page_and_twenty_items() {
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        int page = arguments.page();
        int pageSize = arguments.pageSize(50);

        assertThat(page).isZero();
        assertThat(pageSize).isEqualTo(20);
    }

    @Test
    void should_throw_mcp_tool_exception_when_the_page_is_negative() {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"page\":-1}");

        assertThatThrownBy(arguments::page)
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo("invalid_argument");
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.page");
                });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 51})
    void should_throw_mcp_tool_exception_when_the_page_size_is_out_of_range(int pageSize) {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"pageSize\":" + pageSize + "}");

        assertThatThrownBy(() -> arguments.pageSize(50))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.page-size");
                    assertThat(exception.getArguments()).containsExactly("50");
                });
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 50})
    void should_accept_a_page_size_on_the_bounds(int pageSize) {
        McpToolArguments arguments = McpToolFixtures.arguments("{\"pageSize\":" + pageSize + "}");

        int accepted = arguments.pageSize(50);

        assertThat(accepted).isEqualTo(pageSize);
    }
}
